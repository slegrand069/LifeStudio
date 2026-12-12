package com.studiostefan.lifestudio.feature.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.studiostefan.lifestudio.BuildConfig
import com.studiostefan.lifestudio.core.data.AppDatabase
import com.studiostefan.lifestudio.core.data.SettingsStore
import com.studiostefan.lifestudio.feature.notes.NoteImageStorage
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString

internal data class PreparedBackup(
    val directory: File, val manifest: BackupManifest, val data: BackupData, val preferences: BackupPreferences,
    val imageFiles: Map<String, File>
) : AutoCloseable {
    override fun close() { directory.deleteRecursively() }
}
internal data class BackupArtifact(val file: File, val manifest: BackupManifest, val bytes: Long, val createdAt: String)

/** Process-wide exclusion shared by manual/automatic backups and destructive restore operations. */
internal object BackupOperationGate { val mutex=Mutex() }

/** Versioned ZIP interchange; never writes the Room SQLite file into an archive. */
internal class BackupArchiveEngine(
    private val context: Context,
    private val database: AppDatabase,
    private val settings: SettingsStore,
    private val imageStorage: NoteImageStorage
) {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false; explicitNulls = true }

    suspend fun create(type: String, onProgress: (String) -> Unit = {}): BackupArtifact = withContext(Dispatchers.IO) {
        require(type in setOf("MANUAL", "AUTOMATIC", "SAFETY"))
        operationMutex.withLock {
            val createdAt = Instant.now().toString()
            val tmp = File(context.cacheDir, "lifebackup-${UUID.randomUUID()}.zip.part")
            val work = File(context.cacheDir, "lifebackup-${UUID.randomUUID()}")
            work.mkdirs()
            try {
                onProgress("Préparation des données")
                val data = BackupData.fromRoom(database.exportSnapshot())
                validateData(data)
                val preferences = BackupPreferences(settings.exportPortable())
                val payload = File(work, "data.json").apply { writeText(json.encodeToString(data), Charsets.UTF_8) }
                val prefs = File(work, "preferences.json").apply { writeText(json.encodeToString(preferences), Charsets.UTF_8) }
                val files = linkedMapOf<String, String>("data.json" to sha256(payload), "preferences.json" to sha256(prefs))
                val images = data.noteImages.associateBy { it.relativePath }
                val references = data.dailyNotes.flatMap { imageReferences(it.markdown) }.toSet()
                require(references.all { it in images }) { "Une note fait référence à une image absente du référentiel personnel." }
                onProgress("Copie des images")
                val copied = mutableListOf<Pair<String, File>>()
                data.noteImages.forEachIndexed { index, image ->
                    val relative = archivePath(image.relativePath)
                    val entity = data.toRoom().images.first { it.id == image.id }
                    val source = imageStorage.resolve(image.relativePath, listOf(entity))
                        ?: throw IllegalStateException("Image inaccessible : ${image.relativePath}")
                    val target = File(work, relative).canonicalFile
                    require(target.parentFile == File(work, "images").canonicalFile)
                    target.parentFile?.mkdirs()
                    source.inputStream().use { input -> target.outputStream().use(input::copyTo) }
                    require(target.length() == image.byteSize) { "La taille d’une image a changé durant la sauvegarde." }
                    files[relative] = sha256(target)
                    copied += relative to target
                    if (index % 8 == 0) onProgress("Copie des images (${index + 1}/${data.noteImages.size})")
                }
                val manifest = BackupManifest(
                    applicationId = BuildConfig.APPLICATION_ID,
                    appVersion = BuildConfig.VERSION_NAME.removeSuffix("-debug"),
                    roomSchemaVersion = 9,
                    createdAt = createdAt,
                    backupType = type,
                    files = files,
                    counts = data.counts()
                )
                onProgress("Écriture de l’archive")
                ZipOutputStream(BufferedOutputStream(FileOutputStream(tmp))).use { zip ->
                    add(zip, "manifest.json", json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
                    add(zip, "data.json", payload.readBytes())
                    add(zip, "preferences.json", prefs.readBytes())
                    copied.forEach { (name, file) -> zip.putNextEntry(ZipEntry(name)); file.inputStream().buffered().use { it.copyTo(zip) }; zip.closeEntry() }
                }
                val prepared = validate(tmp)
                prepared.close()
                BackupArtifact(tmp, manifest, tmp.length(), createdAt)
            } catch (failure: Throwable) {
                tmp.delete()
                throw failure
            } finally { work.deleteRecursively() }
        }
    }

    suspend fun validateFile(file: File): PreparedBackup = withContext(Dispatchers.IO) { operationMutex.withLock { validate(file) } }
    suspend fun <T> exclusive(block: suspend () -> T): T = operationMutex.withLock { block() }

    suspend fun validateUri(uri: Uri): PreparedBackup = withContext(Dispatchers.IO) {
        val local = File(context.cacheDir, "lifebackup-${UUID.randomUUID()}.zip")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: error("Archive inaccessible.")
            input.use { stream -> local.outputStream().use { out -> val buffer=ByteArray(64*1024);var total=0L;while(true){val n=stream.read(buffer);if(n<0)break;total+=n;require(total<=MAX_ARCHIVE_BYTES){"Archive ZIP trop volumineuse."};out.write(buffer,0,n)} } }
            validateFile(local)
        } finally { local.delete() }
    }

    private fun validate(file: File): PreparedBackup {
        val unpack = File(context.cacheDir, "lifebackup-check-${UUID.randomUUID()}").apply { mkdirs() }
        try {
            val actual = linkedMapOf<String, File>()
            var total = 0L
            var entries = 0
            ZipInputStream(BufferedInputStream(FileInputStream(file))).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entries++
                    require(entries <= MAX_ENTRIES && !entry.isDirectory) { "Archive incomplète ou trop complexe." }
                    val name = entry.name
                    require(safeArchivePath(name)) { "Chemin ZIP invalide." }
                    require(name in setOf("manifest.json", "data.json", "preferences.json") || name.startsWith("images/")) { "Fichier inattendu dans l’archive." }
                    require(name !in actual) { "Entrée ZIP dupliquée." }
                    val out = File(unpack, name).canonicalFile
                    require(out.path.startsWith(unpack.canonicalPath + File.separator))
                    out.parentFile?.mkdirs()
                    var written = 0L
                    out.outputStream().use { sink ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            val n = zip.read(buffer)
                            if (n < 0) break
                            written += n; total += n
                            require(written <= MAX_ENTRY_BYTES && total <= MAX_TOTAL_BYTES) { "Archive trop volumineuse." }
                            sink.write(buffer, 0, n)
                        }
                    }
                    actual[name] = out
                    zip.closeEntry()
                }
            }
            val manifestFile = actual["manifest.json"] ?: error("Manifeste absent.")
            val dataFile = actual["data.json"] ?: error("Données absentes.")
            val prefsFile = actual["preferences.json"] ?: error("Préférences absentes.")
            val manifest = json.decodeFromString<BackupManifest>(manifestFile.readText())
            require(manifest.applicationId == BuildConfig.APPLICATION_ID) { "Cette archive ne provient pas de LifeStudio." }
            require(manifest.formatVersion == "1.0" && manifest.roomSchemaVersion <= 9) { "Version de sauvegarde incompatible." }
            require(manifest.backupType in setOf("MANUAL", "AUTOMATIC", "SAFETY"))
            require(manifest.files.keys == actual.keys - "manifest.json") { "Archive incomplète ou contenant des fichiers non déclarés." }
            manifest.files.forEach { (path, hash) ->
                require(safeArchivePath(path) && hash.matches(Regex("[0-9a-f]{64}")))
                require(sha256(actual.getValue(path)) == hash) { "Empreinte invalide pour $path." }
            }
            val data = json.decodeFromString<BackupData>(dataFile.readText())
            val preferences = json.decodeFromString<BackupPreferences>(prefsFile.readText())
            validateData(data)
            require(manifest.counts == data.counts()) { "Les compteurs du manifeste sont incohérents." }
            val expectedImagePaths = data.noteImages.map { archivePath(it.relativePath) }.toSet()
            require(actual.keys.filter { it.startsWith("images/") }.toSet() == expectedImagePaths) { "Métadonnées d’images incomplètes ou superflues." }
            data.noteImages.forEach { image ->
                require(image.width > 0 && image.height > 0 && image.byteSize >= 0)
                require(actual.getValue(archivePath(image.relativePath)).length() == image.byteSize) { "Taille d’image incohérente." }
            }
            return PreparedBackup(unpack, manifest, data, preferences, expectedImagePaths.associateWith(actual::getValue))
        } catch (failure: Throwable) {
            unpack.deleteRecursively()
            throw IllegalArgumentException(failure.message ?: "Archive illisible.", failure)
        }
    }

    private fun validateData(data: BackupData) {
        fun <T> unique(name: String, rows: List<T>, key: (T) -> String) { require(rows.map(key).toSet().size == rows.size) { "Identifiants dupliqués dans $name." } }
        unique("familles",data.families){it.id}; unique("catégories",data.categories){it.id}; unique("valeurs",data.categoryValues){it.id}
        unique("événements",data.events){it.id}; unique("séries",data.recurrenceRules){it.seriesId}; unique("notes",data.dailyNotes){it.date}
        unique("bilans",data.dailyReviews){it.date}; unique("images",data.noteImages){it.id}; unique("configurations",data.reviewConfiguration){it.id}
        require(data.categories.map{"${it.familyId}\u0000${it.normalizedName}"}.distinct().size==data.categories.size) { "Nom de catégorie dupliqué dans une famille." }
        require(data.noteImages.map{it.relativePath}.distinct().size==data.noteImages.size) { "Chemin d’image dupliqué." }
        require(data.occurrenceExceptions.map{"${it.seriesId}\u0000${it.ordinal}"}.distinct().size==data.occurrenceExceptions.size) { "Exception de récurrence dupliquée." }
        require(data.reviewConfiguration.map{it.categoryId}.distinct().size==data.reviewConfiguration.size) { "Catégorie de bilan configurée plusieurs fois." }
        val families=data.families.map{it.id}.toSet(); val cats=data.categories.associateBy{it.id}; val vals=data.categoryValues.map{it.id}.toSet(); val events=data.events.map{it.id}.toSet(); val rules=data.recurrenceRules.map{it.seriesId}.toSet()
        require(data.categories.all{it.familyId in families}) { "Famille de catégorie absente." }
        require(data.categoryValues.all{cats[it.categoryId]!=null}) { "Catégorie de valeur absente." }
        require(data.events.all{it.valueId in vals && it.durationMinutes?.let{m->m>=0}!=false}) { "Événement incomplet ou valeur inconnue." }
        require(data.recurrenceRules.all{it.seriesId in events && it.interval>0 && it.firstOrdinal>=0 && it.frequency in setOf("DAILY","WEEKDAYS","WEEKLY","MONTHLY","YEARLY") && (it.frequency!="WEEKDAYS"||it.interval==1) && runCatching{java.time.LocalDate.parse(it.anchorDate);it.untilDate?.let(java.time.LocalDate::parse)}.isSuccess}) { "Règle de récurrence incohérente." }
        require(data.occurrenceExceptions.all{it.seriesId in rules && it.ordinal>=0}) { "Exception de récurrence orpheline." }
        require(data.recentCategories.all{it.categoryId in cats}) { "Catégorie récente absente." }
        require(data.reviewConfiguration.all{it.categoryId in cats && it.section in setOf("QUESTION","ACTIVITY")}) { "Configuration de bilan incohérente." }
        require(data.events.filter{it.reviewDate!=null}.all{review->data.dailyReviews.any{it.date==review.reviewDate}}) { "Événement de bilan sans bilan associé." }
        require(data.events.all{it.taskState==null||it.taskState in setOf("TODO","DONE","CANCELLED")}) { "État de tâche invalide." }
        require(data.events.all{runCatching{it.startTime?.let(java.time.LocalTime::parse);it.endTime?.let(java.time.LocalTime::parse)}.isSuccess}) { "Horaire d’événement invalide." }
        require(data.noteImages.all{safeImageReference(it.relativePath)}) { "Chemin d’image invalide." }
        val imagePaths=data.noteImages.map{it.relativePath}.toSet()
        require(data.dailyNotes.flatMap{imageReferences(it.markdown)}.all{it in imagePaths}) { "Référence d’image Markdown sans fichier associé." }
        require(data.events.all { runCatching { java.time.LocalDate.parse(it.startDate); java.time.LocalDate.parse(it.endDate) }.isSuccess && it.startDate<=it.endDate }) { "Dates d’événement incohérentes." }
        require(data.dailyNotes.all{runCatching{java.time.LocalDate.parse(it.date)}.isSuccess} && data.dailyReviews.all{runCatching{java.time.LocalDate.parse(it.date)}.isSuccess}) { "Date quotidienne invalide." }
        val locations=data.automaticLocations.associateBy{it.id}
        require(locations.size==data.automaticLocations.size&&data.automaticLocations.map{it.effectiveFromDate}.distinct().size==data.automaticLocations.size) { "Historique de localisation dupliqué." }
        require(data.automaticLocations.all{it.latitude in -90.0..90.0&&it.longitude in -180.0..180.0&&runCatching{java.time.LocalDate.parse(it.effectiveFromDate);java.time.ZoneId.of(it.timezone)}.isSuccess}) { "Localisation automatique incohérente." }
        require(data.consolidatedWeather.all{it.locationId in locations&&it.date<=java.time.LocalDate.now().toString()&&runCatching{java.time.LocalDate.parse(it.date)}.isSuccess}) { "Historique météo incohérent." }
    }

    private fun imageReferences(markdown:String):List<String> = Regex("!\\[[^]]*]\\(([^)]+)\\)").findAll(markdown).map{it.groupValues[1]}.filter{it.startsWith("images/")}.toList()
    private fun safeImageReference(path:String)=path.matches(Regex("images/[A-Za-z0-9._-]+")) && !path.contains("..")
    private fun archivePath(path:String):String { require(safeImageReference(path)); return path }
    private fun safeArchivePath(path:String):Boolean = path.isNotBlank() && !path.startsWith('/') && !path.startsWith('\\') && !path.contains('\\') && !path.contains(':') && path.split('/').none{it.isBlank()||it=="."||it==".."} && !path.contains('\u0000')
    private fun sha256(file:File):String { val digest=MessageDigest.getInstance("SHA-256"); file.inputStream().buffered().use{input->val buf=ByteArray(64*1024);while(true){val n=input.read(buf);if(n<0)break;digest.update(buf,0,n)}};return digest.digest().joinToString(""){"%02x".format(it)} }
    private fun add(zip:ZipOutputStream,name:String,bytes:ByteArray){zip.putNextEntry(ZipEntry(name));zip.write(bytes);zip.closeEntry()}

    companion object {
        private val operationMutex=Mutex()
        private const val MAX_ENTRIES=20_000
        private const val MAX_ENTRY_BYTES=200L*1024*1024
        private const val MAX_TOTAL_BYTES=1024L*1024*1024
        private const val MAX_ARCHIVE_BYTES=1024L*1024*1024
    }
}

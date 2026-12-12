package com.studiostefan.lifestudio.feature.backup

import android.content.Context
import android.net.Uri
import com.studiostefan.lifestudio.core.data.AppDatabase
import com.studiostefan.lifestudio.core.data.SettingsStore
import com.studiostefan.lifestudio.feature.notes.NoteImageStorage
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock

private data class RestoreJournal(val mode:String,val phase:String,val safetyFile:String)

/** Coordinates the cross-store replace. A durable safety archive allows startup recovery after process death. */
internal class BackupRestoreCoordinator(
    private val context: Context,
    private val database: AppDatabase,
    private val settings: SettingsStore,
    private val storage: NoteImageStorage,
    private val engine: BackupArchiveEngine
) {
    private val privateBackups get() = File(context.filesDir, "personal/backups")
    private val undoFile get() = File(privateBackups, "last-restore-safety.zip")
    private val journalFile get() = File(privateBackups, "restore.journal")
    private val commitFile get() = File(privateBackups, "restore.commit")
    private val nextUndo get() = File(privateBackups, ".undo-next.zip")
    private val previousUndo get() = File(privateBackups, ".undo-previous.zip")

    suspend fun inspect(uri: Uri) = engine.validateUri(uri)
    fun canUndo() = undoFile.isFile && undoFile.length() > 0
    fun undoTimestamp(): Long? = undoFile.takeIf(File::isFile)?.lastModified()

    suspend fun restore(prepared: PreparedBackup, onProgress: (String) -> Unit = {}) = BackupOperationGate.mutex.withLock {
        check(!journalFile.exists()) { "Une restauration interrompue doit être finalisée avant toute nouvelle opération." }
        val safety=engine.create("SAFETY",onProgress)
        val safetyFile=File(privateBackups,".safety-${UUID.randomUUID()}.zip")
        try {
            safety.file.copyTo(safetyFile,overwrite=false)
            engine.validateFile(safetyFile).close()
            engine.exclusive { apply(prepared,safetyFile,"RESTORE",writeJournal=true,onProgress=onProgress) }
        } finally { safety.file.delete(); if(!journalFile.exists()) safetyFile.delete() }
    }

    suspend fun undo(onProgress: (String) -> Unit = {}) = BackupOperationGate.mutex.withLock {
        check(!journalFile.exists()) { "Une restauration interrompue doit être finalisée avant toute nouvelle opération." }
        check(canUndo()) { "Aucune annulation de restauration n’est disponible." }
        val prepared=engine.validateFile(undoFile)
        try {
            val rollback=engine.create("SAFETY",onProgress)
            val safetyFile=File(privateBackups,".safety-${UUID.randomUUID()}.zip")
            try {
                rollback.file.copyTo(safetyFile,overwrite=false)
                engine.validateFile(safetyFile).close()
                engine.exclusive { apply(prepared,safetyFile,"UNDO",writeJournal=true,onProgress=onProgress) }
            } finally { rollback.file.delete(); if(!journalFile.exists()) safetyFile.delete() }
        } finally { prepared.close() }
    }

    /** Called synchronously before the first screen is shown; PENDING rolls back, COMMITTED finishes housekeeping. */
    suspend fun recoverInterrupted(): Boolean = BackupOperationGate.mutex.withLock { withContext(Dispatchers.IO) {
        if(!journalFile.isFile)return@withContext false
        val journal=readJournal()
        val safetyFile=File(privateBackups,journal.safetyFile).canonicalFile
        require(safetyFile.parentFile==privateBackups.canonicalFile && safetyFile.isFile) { "La sauvegarde de sécurité de restauration est absente." }
        val effective=if(commitFile.isFile)journal.copy(phase="COMMITTED")else journal
        if(effective.phase=="COMMITTED"){
            engine.exclusive { finishCommit(effective,safetyFile) }
        }else{
            val prepared=engine.validateFile(safetyFile)
            try { engine.exclusive {
                require(effective.phase=="PENDING") { "Journal de restauration invalide." }
                apply(prepared,null,effective.mode,writeJournal=false,recovery=true,onProgress={})
                journalFile.delete();commitFile.delete();safetyFile.delete()
                cleanupSwapFolders()
            } } finally { prepared.close() }
        }
        true
    } }

    private suspend fun apply(
        prepared:PreparedBackup,
        safetyFile:File?,
        mode:String,
        writeJournal:Boolean,
        recovery:Boolean=false,
        onProgress:(String)->Unit
    )=withContext(Dispatchers.IO){
        val oldData=if(recovery)null else database.exportSnapshot()
        val oldPreferences=if(recovery)null else settings.exportPortable()
        val oldConfiguration=settings.backupConfiguration.first()
        val root=storage.storageDirectory()
        val parent=root.parentFile?:error("Espace privé d’images indisponible.")
        parent.mkdirs();privateBackups.mkdirs()
        val staging=File(parent,".restore-new-${UUID.randomUUID()}")
        val previous=File(parent,".restore-old-${UUID.randomUUID()}")
        var dbChanged=false;var prefsChanged=false;var installed=false;var committed=false
        try {
            onProgress("Préparation des données")
            require(prepared.data.noteImages.all{prepared.imageFiles.containsKey("images/${File(it.relativePath).name}")})
            staging.mkdirs()
            prepared.data.noteImages.forEachIndexed{index,image->
                val source=prepared.imageFiles.getValue("images/${File(image.relativePath).name}")
                val target=File(staging,File(image.relativePath).name).canonicalFile
                require(target.parentFile==staging.canonicalFile)
                source.inputStream().use{input->target.outputStream().use(input::copyTo)}
                require(target.length()==image.byteSize)
                if(index%10==0)onProgress("Préparation des images (${index+1}/${prepared.data.noteImages.size})")
            }
            if(writeJournal){
                val safety=requireNotNull(safetyFile)
                require(safety.isFile&&safety.length()>0)
                writeJournal(RestoreJournal(mode,"PENDING",safety.name))
            }
            onProgress("Restauration des données")
            if(root.exists()&&!root.renameTo(previous))error("Impossible de protéger temporairement les images actuelles.")
            if(!staging.renameTo(root)){if(previous.exists())previous.renameTo(root);error("Impossible d’installer les images restaurées.")}
            installed=true
            database.replaceWith(prepared.data.toRoom());dbChanged=true
            settings.restorePortable(prepared.preferences.values);prefsChanged=true
            val restored=settings.backupConfiguration.first()
            settings.setBackupConfiguration(restored.copy(
                manualTreeUri=oldConfiguration.manualTreeUri,
                automaticTreeUri=oldConfiguration.automaticTreeUri,
                automaticEnabled=restored.automaticEnabled&&!oldConfiguration.automaticTreeUri.isNullOrBlank(),
                lastFingerprint=null
            ))
            onProgress("Finalisation")
            if(writeJournal){
                markCommitted()
                committed=true
                finishCommit(RestoreJournal(mode,"COMMITTED",requireNotNull(safetyFile).name),safetyFile)
            } else if(recovery) {
                previous.deleteRecursively();cleanupSwapFolders()
            }
            previous.deleteRecursively()
        } catch(failure:Throwable){
            if(committed){
                // Data is complete; leave the journal for deterministic startup finalization.
                throw IllegalStateException("Les données ont été restaurées, mais la finalisation sera reprise au prochain démarrage.",failure)
            }
            if(recovery){
                throw IllegalStateException("La récupération de la restauration est encore nécessaire ; le journal et la sauvegarde de sécurité sont conservés.",failure)
            }
            onProgress("Rétablissement des données initiales")
            val dbRollback=runCatching{if(dbChanged)database.replaceWith(requireNotNull(oldData))}
            val prefsRollback=runCatching{if(prefsChanged)settings.restorePortable(requireNotNull(oldPreferences));settings.setBackupConfiguration(oldConfiguration)}
            val fileRollback=runCatching{if(installed&&root.exists())root.deleteRecursively();if(previous.exists()&&!previous.renameTo(root))error("Impossible de rétablir les images initiales.")}
            staging.deleteRecursively()
            if(dbRollback.isSuccess&&prefsRollback.isSuccess&&fileRollback.isSuccess){journalFile.delete();safetyFile?.delete()}
            throw IllegalStateException(if(dbRollback.isSuccess&&prefsRollback.isSuccess&&fileRollback.isSuccess) "La restauration a échoué ; LifeStudio a rétabli les données précédentes." else "La restauration nécessite une récupération au prochain démarrage. La sauvegarde de sécurité est conservée.",failure)
        }finally{
            if(!installed)staging.deleteRecursively()
            if(previous.exists()&&root.exists()&&!journalFile.exists())previous.deleteRecursively()
        }
    }

    private fun finishCommit(journal:RestoreJournal,safety:File){
        when(journal.mode){
            "RESTORE"->{
                if(!nextUndo.isFile||nextUndo.length()!=safety.length())safety.copyTo(nextUndo,overwrite=true)
                if(undoFile.exists()&&!previousUndo.exists())undoFile.copyTo(previousUndo,overwrite=false)
                if(undoFile.exists()&&!undoFile.delete())error("Impossible de remplacer l’ancienne sauvegarde de sécurité.")
                if(!nextUndo.renameTo(undoFile))nextUndo.copyTo(undoFile,overwrite=true)
            }
            "UNDO"->{if(undoFile.exists()&&!undoFile.delete())error("Impossible de consommer la sauvegarde de sécurité.")}
            else->error("Portée de restauration inconnue.")
        }
        journalFile.delete();commitFile.delete()
        safety.delete();nextUndo.delete();previousUndo.delete()
        cleanupSwapFolders()
    }

    private fun writeJournal(value:RestoreJournal){
        require(!journalFile.exists()&&!commitFile.exists()) { "Une restauration précédente doit d’abord être finalisée." }
        val tmp=File(privateBackups,".restore-journal.tmp")
        FileOutputStream(tmp).use{out->out.write("${value.phase}\n${value.mode}\n${value.safetyFile}".toByteArray(Charsets.UTF_8));out.fd.sync()}
        if(!tmp.renameTo(journalFile))error("Impossible de sécuriser le journal de restauration.")
    }
    private fun markCommitted(){val tmp=File(privateBackups,".restore-commit.tmp");FileOutputStream(tmp).use{out->out.write(byteArrayOf(1));out.fd.sync()};if(!tmp.renameTo(commitFile))error("Impossible de marquer la finalisation de la restauration.")}
    private fun readJournal():RestoreJournal{
        val parts=journalFile.readLines(Charsets.UTF_8)
        require(parts.size==3&&parts[0] in setOf("PENDING","COMMITTED")&&parts[1] in setOf("RESTORE","UNDO")&&parts[2].matches(Regex("\\.safety-[A-Za-z0-9-]+\\.zip")))
        return RestoreJournal(parts[1],parts[0],parts[2])
    }
    private fun cleanupSwapFolders(){
        val parent=storage.storageDirectory().parentFile?:return
        parent.listFiles()?.filter{it.name.startsWith(".restore-new-")||it.name.startsWith(".restore-old-")}?.forEach{it.deleteRecursively()}
    }
}

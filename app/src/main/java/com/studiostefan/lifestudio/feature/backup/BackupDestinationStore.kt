package com.studiostefan.lifestudio.feature.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.util.Locale

internal class BackupDestinationStore(private val context: Context, private val engine: BackupArchiveEngine) {
    suspend fun probe(tree: Uri) {
        val root = DocumentFile.fromTreeUri(context, tree) ?: error("Dossier non accessible.")
        require(root.canWrite()) { "Le fournisseur n’autorise pas l’écriture dans ce dossier." }
        val probe = root.createFile("application/octet-stream", ".lifestudio_probe_${System.nanoTime()}")
            ?: error("Le fournisseur ne peut pas créer de fichier.")
        try {
            context.contentResolver.openOutputStream(probe.uri, "wt")?.use { it.write(byteArrayOf(0x4c,0x53,0x31)) }
                ?: error("Le fournisseur ne peut pas écrire dans ce dossier.")
            val check = context.contentResolver.openInputStream(probe.uri)?.use { it.readBytes() }
                ?: error("Le fournisseur ne peut pas relire son fichier.")
            require(check.contentEquals(byteArrayOf(0x4c,0x53,0x31))) { "La vérification de lecture du fournisseur a échoué." }
            require(probe.delete()) { "Le fournisseur ne permet pas de supprimer les fichiers temporaires de vérification." }
            require(root.listFiles().isNotEmpty() || root.exists()) { "Le fournisseur ne peut pas énumérer le dossier." }
        } finally { if (probe.exists()) probe.delete() }
    }

    suspend fun write(tree: Uri, archive: File, preferredName: String): DocumentFile {
        val root = DocumentFile.fromTreeUri(context, tree) ?: error("Destination inaccessible.")
        require(root.canWrite()) { "Destination non accessible en écriture." }
        val name = uniqueName(root, safeZipName(preferredName))
        val target = root.createFile("application/zip", name) ?: error("Impossible de créer l’archive dans la destination.")
        try {
            context.contentResolver.openOutputStream(target.uri, "w")?.use { output -> archive.inputStream().buffered().use { it.copyTo(output) }; output.flush() }
                ?: error("Impossible d’écrire dans la destination.")
            engine.validateUri(target.uri).close()
            return target
        } catch (failure: Throwable) {
            target.delete()
            throw failure
        }
    }

    suspend fun retain(tree: Uri, keep: Int) {
        val root = DocumentFile.fromTreeUri(context, tree) ?: return
        val managed = mutableListOf<Pair<DocumentFile, String>>()
        root.listFiles().filter { it.isFile && it.name?.startsWith("LifeStudio_AUTO_") == true && it.name?.endsWith(".zip") == true }.forEach { file ->
            runCatching { engine.validateUri(file.uri).use { prepared -> if(prepared.manifest.backupType=="AUTOMATIC") managed += file to prepared.manifest.createdAt } }
        }
        managed.sortedByDescending { it.second }.drop(keep).forEach { (file, _) -> file.delete() }
    }

    private fun safeZipName(input: String): String {
        val base = input.substringAfterLast('/').substringAfterLast('\\').replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_').take(100)
        val clean = base.ifBlank { "LifeStudio_${System.currentTimeMillis()}" }.removeSuffix(".zip")
        return "$clean.zip"
    }
    private fun uniqueName(root: DocumentFile, desired: String): String {
        if (root.findFile(desired) == null) return desired
        val stem = desired.removeSuffix(".zip")
        for (index in 2..999) { val candidate = "${stem}_$index.zip"; if (root.findFile(candidate) == null) return candidate }
        return "${stem}_${System.nanoTime().toString(16)}.zip"
    }
}

package com.studiostefan.lifestudio.feature.backup

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.studiostefan.lifestudio.LifeStudioApplication
import com.studiostefan.lifestudio.core.data.BackupConfiguration
import com.studiostefan.lifestudio.core.data.SettingsStore
import com.studiostefan.lifestudio.feature.notes.NoteImageStorage
import java.time.Duration
import java.time.LocalDateTime
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock

internal object AutomaticBackupScheduler {
    private const val UNIQUE = "lifestudio-personal-auto-backup"
    fun refresh(context: Context, config: BackupConfiguration) {
        val work = WorkManager.getInstance(context)
        work.cancelUniqueWork(UNIQUE)
        enqueue(context,config,ExistingWorkPolicy.REPLACE)
    }
    fun scheduleAfterCurrent(context:Context,config:BackupConfiguration) {
        enqueue(context,config,ExistingWorkPolicy.APPEND_OR_REPLACE)
    }
    private fun enqueue(context:Context,config:BackupConfiguration,policy:ExistingWorkPolicy) {
        val work = WorkManager.getInstance(context)
        val tree = config.automaticTreeUri ?: return
        if (!config.automaticEnabled || tree.isBlank()) return
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(config.hour, config.minute)
        if (config.frequency == "WEEKLY") {
            val dayDelta = (config.weekday - target.dayOfWeek.value + 7) % 7
            target = target.plusDays(dayDelta.toLong())
            if (!target.isAfter(now)) target = target.plusWeeks(1)
        } else if (!target.isAfter(now)) target = target.plusDays(1)
        val delay = Duration.between(now, target).toMillis().coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<AutomaticBackupWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).setRequiresStorageNotLow(true).build())
            .build()
        work.enqueueUniqueWork(UNIQUE, policy, request)
    }
}

class AutomaticBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as LifeStudioApplication
        val settings = app.settings
        var artifact: BackupArtifact? = null
        return BackupOperationGate.mutex.withLock { try {
            var config = settings.backupConfiguration.first()
            if (!config.automaticEnabled) return Result.success()
            val tree = config.automaticTreeUri?.let(Uri::parse) ?: error("Destination automatique à reconfigurer.")
            val engine = BackupArchiveEngine(applicationContext, app.liveDb, settings, NoteImageStorage(applicationContext, false))
            val destination = BackupDestinationStore(applicationContext, engine)
            destination.probe(tree)
            artifact = engine.create("AUTOMATIC")
            val fingerprintInput = artifact.manifest.files.entries.sortedBy { it.key }.joinToString("|") { "${it.key}:${it.value}" }
            val fingerprint = MessageDigest.getInstance("SHA-256").digest(fingerprintInput.toByteArray()).joinToString("") { "%02x".format(it) }
            if (fingerprint == config.lastFingerprint) {
                artifact.file.delete(); artifact = null
                AutomaticBackupScheduler.scheduleAfterCurrent(applicationContext, config)
                return Result.success()
            }
            val name = "LifeStudio_AUTO_${artifact.createdAt.replace(Regex("[^0-9]"), "").take(14)}.zip"
            destination.write(tree, artifact.file, name)
            destination.retain(tree, config.retention)
            config = config.copy(lastAttemptAt=artifact.createdAt,lastSuccessAt = artifact.createdAt, lastSuccessType = "AUTOMATIC", lastArchiveBytes = artifact.bytes, lastFailure = null, lastFingerprint = fingerprint)
            settings.setBackupConfiguration(config)
            artifact.file.delete(); artifact = null
            AutomaticBackupScheduler.scheduleAfterCurrent(applicationContext, config)
            Result.success()
        } catch (failure: Throwable) {
            artifact?.file?.delete()
            val config = runCatching { settings.backupConfiguration.first() }.getOrNull()
            if (config != null) settings.setBackupConfiguration(config.copy(lastAttemptAt=java.time.Instant.now().toString(),lastFailure = failure.message?.take(180) ?: "Échec de sauvegarde"))
            notifyFailure(applicationContext, failure.message ?: "Vérifiez la destination et son autorisation Android.")
            if (config != null) AutomaticBackupScheduler.scheduleAfterCurrent(applicationContext, config)
            Result.failure()
        } }
    }

    private fun notifyFailure(context: Context, detail: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel("backup_failure", "Échecs de sauvegarde", NotificationManager.IMPORTANCE_DEFAULT))
        val notification = NotificationCompat.Builder(context, "backup_failure")
            .setSmallIcon(com.studiostefan.lifestudio.R.drawable.ic_calendar_figma)
            .setContentTitle("Échec de la sauvegarde automatique")
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setAutoCancel(true).build()
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) NotificationManagerCompat.from(context).notify(7081, notification)
    }
}

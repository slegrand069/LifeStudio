package com.studiostefan.lifestudio.core.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.studiostefan.lifestudio.MainActivity
import com.studiostefan.lifestudio.LifeStudioApplication
import com.studiostefan.lifestudio.R
import com.studiostefan.lifestudio.domain.calendar.DailyReminderSchedule
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

object DailyReviewReminderScheduler {
    private const val REQUEST_CODE = 3517

    fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_CODE, Intent(context, DailyReviewReminderReceiver::class.java).setAction("com.studiostefan.lifestudio.DAILY_REVIEW_REMINDER"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    suspend fun scheduleNext(context: Context, settings: DailyReminderSettings) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = alarmIntent(context)
        val next = DailyReminderSchedule.nextTrigger(settings, LocalDateTime.now())
        if (next == null) {
            manager.cancel(pending)
            return
        }
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.canScheduleExactAlarms()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            // Keep reminders functional when special exact-alarm access is unavailable;
            // Android may delay this fallback, especially under Doze or manufacturer restrictions.
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    suspend fun refresh(context: Context) {
        val settings = SettingsStore(context).dailyReminder.first()
        scheduleNext(context, settings)
    }

    fun showNotification(context: Context) {
        val channelId = "daily_review"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) manager.createNotificationChannel(NotificationChannel(channelId, "Bilan quotidien", NotificationManager.IMPORTANCE_DEFAULT))
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_DAILY_REVIEW, true)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val content = PendingIntent.getActivity(context, 3518, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_calendar_figma)
            .setContentTitle("Bilan quotidien")
            .setContentText("Prends quelques instants pour renseigner le bilan du jour.")
            .setContentIntent(content)
            .setAutoCancel(true)
            .build()
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) NotificationManagerCompat.from(context).notify(3517, notification)
    }
}

class DailyReviewReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as LifeStudioApplication
                val settings = app.settings.dailyReminder.first()
                val action = intent?.action
                if (action != "com.studiostefan.lifestudio.DAILY_REVIEW_REMINDER") {
                    DailyReviewReminderScheduler.scheduleNext(context, settings)
                } else if (DailyReminderSchedule.shouldNotify(settings, java.time.LocalDate.now())) {
                    DailyReviewReminderScheduler.showNotification(context)
                    DailyReviewReminderScheduler.scheduleNext(context, settings)
                } else DailyReviewReminderScheduler.scheduleNext(context, settings)
            } finally { pending.finish() }
        }
    }
}

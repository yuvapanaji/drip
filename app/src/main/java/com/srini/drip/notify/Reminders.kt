package com.srini.drip.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.srini.drip.DripApp
import com.srini.drip.MainActivity
import com.srini.drip.R
import com.srini.drip.engine.DailyTargets
import com.srini.drip.engine.Streaks
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** The optional daily reminder: one friendly nudge around 6 pm, only if today's Daily isn't done yet. */
object Reminders {
    private const val CHANNEL = "daily"
    private const val WORK = "daily-reminder"
    private const val NOTIFICATION_ID = 7
    private val AT: LocalTime = LocalTime.of(18, 0)

    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(AT)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMinutes()
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    internal fun post(context: Context, title: String, body: String) {
        if (!canNotify(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "A friendly nudge when today's Daily is waiting"
                },
            )
        }
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setColor(0xFF2A4FD6.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        val allowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed) runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, n) }
    }

    /** Playful messages; streak-aware when there's a streak to keep alive. */
    fun message(today: LocalDate, streak: Int): Pair<String, String> {
        val count = DailyTargets.COUNT
        val sets = DailyTargets.forDate(today).map { it.palette.displayName }.distinct().drop(1).take(2)
        val setLine = if (sets.size == 2) "${sets[0]} and ${sets[1]} paints are in today's mix." else "Fresh paints are in today's mix."
        if (streak >= 2) {
            return "Keep your $streak-day streak alive!" to "$count new colors are waiting. Can you make the glass vanish?"
        }
        return when ((today.toEpochDay() % 4).toInt()) {
            0 -> "Fresh paint!" to "Today's Daily $count is ready. $setLine"
            1 -> "Your glass is empty" to "$count new colors want mixing. It only takes a minute."
            2 -> "Dot misses you" to "A splash of color a day keeps the grey away."
            else -> "Color time!" to "$setLine Come make them vanish."
        }
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = (applicationContext as? DripApp)?.container ?: return Result.success()
        if (!app.settings.settings.first().reminders) return Result.success()
        val today = LocalDate.now()
        val records = app.daily.observeAll().first()
        if (records.any { it.date == today.toString() && it.completed }) return Result.success() // already played: no nagging
        val finished = records.filter { it.completed }.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        val streak = Streaks.compute(finished, today).current
        val (title, body) = Reminders.message(today, streak)
        Reminders.post(applicationContext, title, body)
        return Result.success()
    }
}

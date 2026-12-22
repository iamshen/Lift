package app.lift

import android.app.*
import android.content.*
import java.time.ZonedDateTime

fun Context.storage() = getSharedPreferences("lift", Context.MODE_PRIVATE)

fun Context.schedule(minutes: Int) {
    val alarms = getSystemService(AlarmManager::class.java)
    val event = PendingIntent.getBroadcast(this, 0, Intent(this, Reminder::class.java)
        .setAction("app.lift.DAILY"), PendingIntent.FLAG_IMMUTABLE)
    alarms.cancel(event)
    if (minutes < 0) return
    val now = ZonedDateTime.now()
    val target = now.withHour(minutes / 60).withMinute(minutes % 60).withSecond(0).withNano(0)
    val next = if (target > now) target else target.plusDays(1)
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), event)
}

class Reminder : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val time = context.storage().getInt("time", -1)
        if (time < 0) return
        context.schedule(time)
        val nm = context.getSystemService(NotificationManager::class.java)
        if (intent.action != "app.lift.DAILY" || !nm.areNotificationsEnabled()) return
        nm.createNotificationChannel(NotificationChannel("daily","每日提醒",NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)
        nm.notify(1, Notification.Builder(context,"daily").setSmallIcon(R.drawable.art_bell)
            .setContentTitle("留一分钟给自己").setContentIntent(open).setAutoCancel(true).build())
    }
}

package com.lucasrech.thebill.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.lucasrech.thebill.R
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.data.repository.SqliteCardRepository
import com.lucasrech.thebill.data.repository.SqliteExpenseRepository
import com.lucasrech.thebill.data.repository.SqliteInvoiceRepository
import com.lucasrech.thebill.data.repository.SqlitePurchaseRepository
import com.lucasrech.thebill.data.repository.SqliteSaleRepository
import com.lucasrech.thebill.data.repository.SqliteSettingsRepository
import com.lucasrech.thebill.domain.backup.AlertPlan
import com.lucasrech.thebill.domain.model.Alert
import com.lucasrech.thebill.domain.usecase.Alerts
import com.lucasrech.thebill.domain.usecase.CashFlow
import com.lucasrech.thebill.domain.usecase.Invoices
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Conferência diária dos alertas, por volta das 9h (alarme aproximado, sem permissão especial). */
object AlertScheduler {
    internal const val ACTION_CHECK = "com.lucasrech.thebill.CHECK_ALERTS"
    private const val CHANNEL = "alertas"
    private const val ENABLED = "enabled"
    private const val NOTIFIED = "notified"
    private const val LAST_RUN = "last_run_day"
    private const val SUMMARY_ID = 1
    private const val MAX_SEPARATE = 3

    private fun preferences(context: Context) = context.getSharedPreferences("alertas", Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = preferences(context).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(ENABLED, enabled).apply()
        schedule(context)
    }

    /** Depois de restaurar um backup, os alertas valem de novo. */
    fun clearNotified(context: Context) {
        preferences(context).edit().remove(NOTIFIED).remove(LAST_RUN).apply()
    }

    /** Desliga os avisos, tira os que estão na barra e esquece o que já foi avisado. */
    fun reset(context: Context) {
        setEnabled(context, false)
        context.getSystemService(NotificationManager::class.java).cancelAll()
        preferences(context).edit().clear().apply()
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** false se o usuário bloqueou os avisos nas configurações do celular. */
    fun canNotify(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return hasPermission(context) && manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Agenda a próxima conferência, ou cancela se os avisos estão desligados. Chamar ao abrir o app. */
    fun schedule(context: Context) {
        schedule(context, skipToday = false)
    }

    private fun schedule(context: Context, skipToday: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val operation = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, AlertReceiver::class.java).setAction(ACTION_CHECK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!isEnabled(context)) {
            alarms.cancel(operation)
            return
        }
        createChannel(context)
        val lastRun = if (skipToday) {
            LocalDate.now()
        } else {
            preferences(context).getLong(LAST_RUN, Long.MIN_VALUE)
                .takeIf { it != Long.MIN_VALUE }?.let(LocalDate::ofEpochDay)
        }
        val at = AlertPlan.nextRun(LocalDateTime.now(), lastRun).atZone(ZoneId.systemDefault())
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), operation)
    }

    internal fun check(context: Context) {
        if (!isEnabled(context)) return
        // Com os avisos bloqueados o dia não conta: ao liberar e abrir o app, confere na hora.
        var blocked = false
        try {
            createChannel(context)
            if (canNotify(context)) {
                val alerts = evaluate(context, LocalDate.now())
                val preferences = preferences(context)
                val notified = preferences.getStringSet(NOTIFIED, null).orEmpty()
                show(context, AlertPlan.pending(alerts, notified))
                preferences.edit().putStringSet(NOTIFIED, AlertPlan.remember(alerts)).apply()
            } else {
                blocked = true
            }
        } catch (e: Exception) {
            Log.e("TheBill", "Falha ao conferir alertas", e)
        } finally {
            if (!blocked) preferences(context).edit().putLong(LAST_RUN, LocalDate.now().toEpochDay()).apply()
            schedule(context, skipToday = true)
        }
    }

    private fun evaluate(context: Context, today: LocalDate): List<Alert> {
        val database = Database.get(context)
        val payments = SqliteInvoiceRepository(database).payments()
        val purchases = SqlitePurchaseRepository(database).purchases()
        val invoices = Invoices.build(purchases, payments)
        val settings = SqliteSettingsRepository(database).settings()
        val expenses = SqliteExpenseRepository(database)
        val forecast = CashFlow.forecast(
            today, settings, invoices, payments, SqliteSaleRepository(database).sales(),
            expenses.expenses(), expenses.payments(), purchases,
        )
        return Alerts.evaluate(
            today, settings.alertDays, SqliteCardRepository(database).cards(), invoices, forecast,
        )
    }

    private fun createChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Alertas", NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    /** Muitos de uma vez (ex.: faturas antigas em aberto) viram um resumo só. */
    private fun show(context: Context, alerts: List<Alert>) {
        if (alerts.isEmpty()) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (alerts.size <= MAX_SEPARATE) {
            alerts.forEach {
                val notification = builder(context)
                    .setContentTitle(it.title)
                    .setContentText(it.message)
                    .setStyle(Notification.BigTextStyle().bigText(it.message))
                    .build()
                manager.notify(it.key, 0, notification)
            }
        } else {
            val lines = Notification.InboxStyle()
            alerts.take(6).forEach { lines.addLine("${it.title}: ${it.message}") }
            val notification = builder(context)
                .setContentTitle("${alerts.size} alertas")
                .setContentText(alerts.first().title)
                .setStyle(lines)
                .build()
            manager.notify(SUMMARY_ID, notification)
        }
    }

    private fun builder(context: Context): Notification.Builder {
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(context.getColor(R.color.ic_launcher_background))
            .setAutoCancel(true)
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            builder.setContentIntent(PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE))
        }
        return builder
    }
}

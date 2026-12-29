package com.lucasrech.thebill.ui.settings

import android.Manifest
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lucasrech.thebill.backup.BackupException
import com.lucasrech.thebill.backup.BackupManager
import com.lucasrech.thebill.backup.BackupSummary
import com.lucasrech.thebill.domain.backup.BackupFormat
import com.lucasrech.thebill.notifications.AlertScheduler
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.ConfirmDialog
import com.lucasrech.thebill.ui.common.DangerTextButton
import com.lucasrech.thebill.ui.common.ErrorText
import com.lucasrech.thebill.ui.common.FormColumn
import com.lucasrech.thebill.ui.common.QuantityStepper
import com.lucasrech.thebill.ui.common.SecondaryButton
import com.lucasrech.thebill.ui.common.SectionCard
import com.lucasrech.thebill.ui.common.StatusLabel
import com.lucasrech.thebill.ui.common.Tone
import com.lucasrech.thebill.ui.common.brazilian
import com.lucasrech.thebill.ui.nav.AppGraph
import com.lucasrech.thebill.ui.nav.Navigator
import com.lucasrech.thebill.ui.nav.Screen
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val MAX_ALERT_DAYS = 30

@Composable
fun SettingsRoute(screen: Screen.Settings, app: AppGraph, nav: Navigator, backup: BackupManager) {
    val context = LocalContext.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var failed by rememberSaveable { mutableStateOf(false) }

    fun report(text: String, error: Boolean = false) {
        message = text
        failed = error
    }

    FormColumn("Ajustes", onBack = { nav.back() }) {
        message?.let {
            if (failed) ErrorText(it)
            else Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        BackupSection(nav, backup, ::report)
        AlertSection(app, nav, ::report)
        SecondaryButton("Meus cartões") { nav.go(Screen.Cards) }
        EraseSection(nav, backup, ::report)
        val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        Text("Versão ${version.orEmpty()}", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun EraseSection(nav: Navigator, backup: BackupManager, report: (String, Boolean) -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }

    SectionCard {
        SectionTitle("Começar do zero")
        Text("Apaga tudo o que está no app. Os arquivos de backup que você salvou continuam.")
        DangerTextButton("Apagar todos os dados") { confirming = true }
    }

    if (confirming) {
        ConfirmDialog(
            title = "Apagar todos os dados?",
            message = "Cartões, compras, produtos, vendas, despesas, pagamentos e ajustes serão apagados. " +
                "Não dá para desfazer. Se quiser guardar uma cópia, cancele e salve um backup antes.",
            confirmLabel = "Apagar tudo",
            destructive = true,
            onConfirm = {
                confirming = false
                try {
                    backup.eraseAll()
                    nav.dataChanged()
                    nav.go(Screen.Home)
                } catch (e: Exception) {
                    report("Não foi possível apagar. Feche o app e tente de novo.", true)
                }
            },
            onDismiss = { confirming = false },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun BackupSection(nav: Navigator, backup: BackupManager, report: (String, Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var lastDay by remember { mutableStateOf(backup.lastBackup()) }
    var confirmation by rememberSaveable { mutableStateOf<String?>(null) }

    fun failure(e: Exception, fallback: String) {
        if (e is CancellationException) throw e
        report((e as? BackupException)?.message ?: fallback, true)
    }

    val save = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                backup.export(uri)
                lastDay = backup.lastBackup()
                report("Backup salvo.", false)
            } catch (e: Exception) {
                failure(e, "O backup não foi salvo. Tente outra pasta.")
            } finally {
                busy = false
            }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                confirmation = describe(backup.prepareRestore(uri))
            } catch (e: Exception) {
                failure(e, "Não foi possível ler o arquivo. Nada foi alterado.")
            } finally {
                busy = false
            }
        }
    }

    SectionCard {
        SectionTitle("Backup")
        val last = lastDay
        if (last == null) StatusLabel("Você nunca fez backup", Tone.WARNING)
        else Text("Último backup: ${last.brazilian()}")
        Text("Guarde o arquivo fora do celular, por exemplo no Google Drive.")
        if (busy) Text("Aguarde...", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        BigButton("Salvar backup") {
            if (!busy) save.launch(BackupFormat.fileName(LocalDate.now()))
        }
        SecondaryButton("Restaurar backup") {
            if (!busy) open.launch(arrayOf("*/*"))
        }
    }

    confirmation?.let { text ->
        ConfirmDialog(
            message = text,
            title = "Restaurar este backup?",
            confirmLabel = "Substituir",
            destructive = true,
            onConfirm = {
                confirmation = null
                try {
                    backup.restore()
                    AlertScheduler.clearNotified(context)
                    AlertScheduler.schedule(context)
                    report("Backup restaurado.", false)
                } catch (e: Exception) {
                    failure(e, "Não foi possível restaurar. Seus dados continuam como antes.")
                }
                nav.dataChanged()
            },
            onDismiss = {
                confirmation = null
                backup.discardRestore()
            },
        )
    }
}

private fun describe(summary: BackupSummary): String =
    "O arquivo tem:\n" +
        "Cartões: ${summary.cards}\n" +
        "Compras: ${summary.purchases}\n" +
        "Produtos: ${summary.products}\n" +
        "Vendas: ${summary.sales}\n\n" +
        "Todos os dados atuais do app serão substituídos."

@Composable
private fun AlertSection(app: AppGraph, nav: Navigator, report: (String, Boolean) -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(AlertScheduler.isEnabled(context)) }
    var explaining by rememberSaveable { mutableStateOf(false) }
    var resumes by remember { mutableIntStateOf(0) }
    var days by rememberSaveable(nav.dataVersion) { mutableStateOf(app.settings.settings().alertDays.toString()) }

    // Ao voltar das configurações do celular, confere de novo se os avisos estão liberados.
    DisposableEffect(context) {
        val lifecycle = (context as? ComponentActivity)?.lifecycle
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) resumes++ }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    val blocked = remember(resumes, enabled) { enabled && !AlertScheduler.canNotify(context) }

    fun turn(on: Boolean) {
        AlertScheduler.setEnabled(context, on)
        enabled = on
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Sem permissão, fica ligado para mostrar o caminho até as configurações.
        turn(true)
        if (!granted) report("Os avisos estão bloqueados. Libere nas configurações do celular.", true)
    }

    fun setDays(value: Int) {
        val valid = value.coerceIn(0, MAX_ALERT_DAYS)
        app.settings.save(app.settings.settings().copy(alertDays = valid))
        days = valid.toString()
        nav.dataChanged()
    }

    SectionCard {
        SectionTitle("Alertas")
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(
                value = enabled,
                role = Role.Switch,
                onValueChange = { on ->
                    if (on && !AlertScheduler.hasPermission(context)) explaining = true else turn(on)
                },
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Avisar no celular", Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = null)
        }
        Text("Fatura perto de vencer ou atrasada e mês com saldo negativo, por volta das 9h.")
        if (blocked) {
            StatusLabel("Avisos bloqueados no celular", Tone.WARNING)
            SecondaryButton("Abrir configurações do celular") {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
        Text("Avisar quantos dias antes do vencimento")
        QuantityStepper(
            value = days,
            onValueChange = { text ->
                val digits = text.filter(Char::isDigit).take(2)
                val number = digits.toIntOrNull()
                if (number == null) days = digits else setDays(number)
            },
            onDecrease = { setDays((days.toIntOrNull() ?: 0) - 1) },
            onIncrease = { setDays((days.toIntOrNull() ?: 0) + 1) },
            label = "Dias antes",
            canDecrease = (days.toIntOrNull() ?: 0) > 0,
        )
    }

    if (explaining) {
        ConfirmDialog(
            message = "O celular vai perguntar se o Balcão pode enviar notificações. Toque em permitir.",
            title = "Ligar avisos",
            confirmLabel = "Continuar",
            onConfirm = {
                explaining = false
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onDismiss = { explaining = false },
        )
    }
}

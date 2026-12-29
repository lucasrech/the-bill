package com.lucasrech.thebill.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.R
import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.ui.theme.extraColors

/** Situação: define cor e ícone. Sempre acompanhada de texto. */
enum class Tone { OK, WARNING, DANGER, NEUTRAL }

/** Acima de 1,3x, linhas "texto | valor" viram coluna. */
@Composable
fun isLargeFont(): Boolean = LocalDensity.current.fontScale > 1.3f

@DrawableRes
private fun Tone.icon(): Int? = when (this) {
    Tone.OK -> R.drawable.ic_check
    Tone.WARNING -> R.drawable.ic_warning
    Tone.DANGER -> R.drawable.ic_error
    Tone.NEUTRAL -> null
}

/** Fundo e texto de selos e avisos. */
@Composable
private fun Tone.containerColors(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val extra = MaterialTheme.extraColors
    return when (this) {
        Tone.OK -> extra.successContainer to extra.onSuccessContainer
        Tone.WARNING -> extra.warningContainer to extra.onWarningContainer
        Tone.DANGER -> scheme.errorContainer to scheme.onErrorContainer
        Tone.NEUTRAL -> scheme.secondaryContainer to scheme.onSecondaryContainer
    }
}

/** Título da tela, com seta "Voltar" nas telas internas e ação opcional à direita. */
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    /** Falso quando algo acima já respeita a barra de status. */
    statusBarPadding: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth()
            .then(if (statusBarPadding) Modifier.statusBarsPadding() else Modifier)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) AppIconButton(R.drawable.ic_back, "Voltar", onBack)
        Text(
            title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        action?.invoke()
    }
}

/** Botão só com ícone. [description] diz a ação e o objeto, ex.: "Próximo mês". */
@Composable
fun AppIconButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp), enabled = enabled) {
        Icon(painterResource(icon), contentDescription = description)
    }
}

/** Barra fixa com a ação principal dos formulários, acima do teclado. */
@Composable
fun BottomActionBar(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

/** Rótulo da barra inferior, limitado a 1,3x para não cortar. */
@Composable
fun NavLabel(text: String) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f)),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

/** Cartão plano com borda, para agrupar conteúdo. */
@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/**
 * Linha de lista. [spoken] substitui a leitura do TalkBack (datas por extenso, "3 vezes").
 * [badge] mostra um selo com ícone e texto.
 */
@Composable
fun ItemCard(
    title: String,
    subtitle: String,
    trailing: String? = null,
    badge: String? = null,
    badgeTone: Tone = Tone.NEUTRAL,
    spoken: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val large = isLargeFont()
    val body: @Composable ColumnScope.() -> Unit = {
        val reading = if (spoken == null) Modifier else Modifier.clearAndSetSemantics { contentDescription = spoken }
        Row(
            modifier = reading.fillMaxWidth().heightIn(min = 56.dp).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (large && trailing != null) Text(trailing, style = MaterialTheme.typography.titleMedium)
                if (badge != null) StatusLabel(badge, badgeTone)
            }
            if (!large && trailing != null) {
                Text(trailing, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.End)
            }
        }
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = colors, border = border, content = body)
    } else {
        Card(
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            colors = colors,
            border = border,
            content = body,
        )
    }
}

/** Selo de situação: ícone e texto. */
@Composable
fun StatusLabel(text: String, tone: Tone) {
    val (container, content) = tone.containerColors()
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(50)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tone.icon()?.let { Icon(painterResource(it), contentDescription = null, Modifier.size(16.dp)) }
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Aviso em destaque; o bloco inteiro é tocável quando há [onClick]. */
@Composable
fun AlertBanner(
    text: String,
    tone: Tone = Tone.WARNING,
    onDismiss: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val (container, content) = tone.containerColors()
    val shape = RoundedCornerShape(16.dp)
    val click = if (onClick == null) Modifier.semantics(mergeDescendants = true) {}
    else Modifier.clickable(role = Role.Button, onClick = onClick)
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape).then(click),
        color = container,
        contentColor = content,
        shape = shape,
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            tone.icon()?.let { Icon(painterResource(it), contentDescription = null) }
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (onDismiss != null) {
                AppIconButton(R.drawable.ic_close, "Ocultar aviso", onDismiss)
            } else if (onClick != null) {
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
            }
        }
    }
}

/** Valor principal com rótulo. Valor negativo tem "-" e é falado "negativo". */
@Composable
fun AmountSummary(label: String, cents: Long, tone: Tone = Tone.NEUTRAL) {
    val color = when (tone) {
        Tone.OK -> MaterialTheme.extraColors.success
        Tone.WARNING -> MaterialTheme.extraColors.warning
        Tone.DANGER -> MaterialTheme.colorScheme.error
        Tone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
    }
    val value = Money.format(cents)
    val situation = when (tone) {
        Tone.WARNING -> ", atenção"
        Tone.DANGER -> ", alerta"
        else -> ""
    }
    val spoken = "$label: ${if (cents < 0) "negativo " + value.removePrefix("-") else value}$situation"
    SectionCard {
        Column(Modifier.clearAndSetSemantics { contentDescription = spoken }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tone.icon()?.let { Icon(painterResource(it), null, Modifier.size(20.dp), tint = color) }
                Text(label, style = MaterialTheme.typography.titleMedium)
            }
            Text(value, style = MaterialTheme.typography.displaySmall, color = color)
        }
    }
}

/** Lista sem conteúdo: frase e, se houver o que fazer, um botão. */
@Composable
fun EmptyState(message: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null) BigButton(actionLabel, onAction)
    }
}

/** Mensagem de erro do formulário: ícone e texto, anunciada pelo TalkBack. */
@Composable
fun ErrorText(message: String) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(R.drawable.ic_error), null, tint = MaterialTheme.colorScheme.error)
        Text(message, color = MaterialTheme.colorScheme.error)
    }
}

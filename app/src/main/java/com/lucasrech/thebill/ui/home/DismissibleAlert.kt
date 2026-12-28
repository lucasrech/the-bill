package com.lucasrech.thebill.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.lucasrech.thebill.ui.common.AlertBanner
import com.lucasrech.thebill.ui.common.Tone

/** Aviso que sai pelo botão X ou deslizando para o lado. */
@Composable
internal fun DismissibleAlert(text: String, tone: Tone, onDismiss: () -> Unit, onClick: () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    LaunchedEffect(state.currentValue) {
        if (state.currentValue != SwipeToDismissBoxValue.Settled) onDismiss()
    }
    SwipeToDismissBox(state = state, backgroundContent = { Box(Modifier) }) {
        AlertBanner(text, tone, onDismiss = onDismiss, onClick = onClick)
    }
}

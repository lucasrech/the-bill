package com.lucasrech.thebill.ui.cards

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.lucasrech.thebill.R
import com.lucasrech.thebill.ui.common.BigButton
import com.lucasrech.thebill.ui.common.BottomActionBar
import com.lucasrech.thebill.ui.common.isLargeFont

/** Base das telas. A barra superior (FormColumn/ScreenList) cuida da barra de status. */
@Composable
internal fun RouteScaffold(
    bottomBar: @Composable () -> Unit = {},
    floatingButton: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = bottomBar,
        floatingActionButton = floatingButton,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).navigationBarsPadding()) {
            content()
        }
    }
}

/** Lista com a ação "novo": botão flutuante, ou barra fixa com fonte grande. [addLabel] nulo esconde. */
@Composable
internal fun ListScaffold(addLabel: String?, onAdd: () -> Unit, content: @Composable () -> Unit) {
    val large = isLargeFont()
    RouteScaffold(
        bottomBar = {
            if (addLabel != null && large) BottomActionBar { BigButton(addLabel, onAdd) }
        },
        floatingButton = {
            if (addLabel != null && !large) {
                ExtendedFloatingActionButton(onClick = onAdd, modifier = Modifier.navigationBarsPadding()) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(addLabel)
                }
            }
        },
        content = content,
    )
}

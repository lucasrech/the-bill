package com.lucasrech.thebill.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.lucasrech.thebill.R

/** Logotipo "balcão": as letras na cor da marca e o til na cor da madeira. */
@Composable
fun BrandLogo(modifier: Modifier = Modifier) {
    Box(modifier) {
        Icon(
            painterResource(R.drawable.ic_logo_name),
            contentDescription = "Balcão",
            tint = MaterialTheme.colorScheme.primary,
        )
        Icon(
            painterResource(R.drawable.ic_logo_tilde),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
        )
    }
}

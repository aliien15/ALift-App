package com.me.aliftapp.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun CardDivider(horizontalPadding: Dp = 0.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = horizontalPadding),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

package com.me.aliftapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

data class OverflowMenuItem(
    val label: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
    val isSelected: Boolean = false,
)

@Composable
fun OverflowMenu(
    items: List<OverflowMenuItem>,
    modifier: Modifier = Modifier,
    trigger: @Composable (onClick: () -> Unit) -> Unit = { onClick ->
        IconButton(onClick = onClick) {
            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Show more options")
        }
    },
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        trigger { expanded = true }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            for (item in items) {
                val contentColor =
                    when {
                        item.isDestructive -> MaterialTheme.colorScheme.error
                        item.isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                DropdownMenuItem(
                    text = { Text(item.label) },
                    enabled = item.enabled,
                    leadingIcon =
                        if (item.icon != null) {
                            { Icon(imageVector = item.icon, contentDescription = null) }
                        } else {
                            null
                        },
                    trailingIcon =
                        if (item.isSelected) {
                            { Icon(imageVector = Icons.Default.Check, contentDescription = null) }
                        } else {
                            null
                        },
                    colors =
                        MenuDefaults.itemColors(
                            textColor = contentColor,
                            leadingIconColor = contentColor,
                            trailingIconColor = contentColor,
                        ),
                    onClick = {
                        expanded = false
                        item.onClick()
                    },
                )
            }
        }
    }
}

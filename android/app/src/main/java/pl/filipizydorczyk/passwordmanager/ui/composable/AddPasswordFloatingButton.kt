package pl.filipizydorczyk.passwordmanager.ui.composable

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun AddPasswordFloatingButton(
    onClick: () -> Unit
) {
    FloatingActionButton(
        onClick = { onClick() },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = "Add password")
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewAddPasswordFloatingButton() {
    AddPasswordFloatingButton(
        onClick = { /* No-op for preview */ }
    )
}
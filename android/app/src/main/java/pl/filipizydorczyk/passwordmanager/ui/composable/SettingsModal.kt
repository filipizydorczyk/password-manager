package pl.filipizydorczyk.passwordmanager.ui.composable


import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsModal(
    isOpen: Boolean,
    vault: String?,
    onDismiss: () -> Unit,
    onKeyAdd: (uri: Uri?) -> Unit,
    onKeyCreate: () -> Unit,
    onVaultAdd: (uri: Uri?) -> Unit,
    isKeyUploaded: Boolean
) {
    val keyLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri -> onKeyAdd(uri) }
    val vaultLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocumentTree()) { uri -> onVaultAdd(uri) }

    if (isOpen) {
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = if (isKeyUploaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isKeyUploaded) "Key file is uploaded" else "No key file uploaded",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = if (vault != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if(vault != null) "Vault:...${vault.takeLast(20)}" else "No vault selected",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MainButton(
                        text = "Upload a key",
                        variant = MainButtonVariant.SECONDARY,
                        icon = Icons.Outlined.Key,
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                        onClick = { keyLauncher.launch("*/*") }
                    )
                    MainButton(
                        text = "Create a new key",
                        variant = MainButtonVariant.SECONDARY,
                        icon = Icons.Outlined.Key,
                        shape = RoundedCornerShape(4.dp),
                        onClick = { onKeyCreate() }
                    )
                    MainButton(
                        text = "Select a vault",
                        variant = MainButtonVariant.SECONDARY,
                        icon = Icons.Outlined.Folder,
                        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                        onClick = { vaultLauncher.launch(null) }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewSettingsModalOpenWithEverythingUploaded() {
    SettingsModal(
        isOpen = true,
        onDismiss = {},
        onKeyAdd = {},
        onKeyCreate = {},
        onVaultAdd = {},
        vault = "/test/vault",
        isKeyUploaded = true
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewSettingsModalOpenWithKeyUploaded() {
    SettingsModal(
        isOpen = true,
        onDismiss = {},
        onKeyAdd = {},
        onKeyCreate = {},
        onVaultAdd = {},
        vault = null,
        isKeyUploaded = true
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewSettingsModalOpenWithoutKeyUploaded() {
    SettingsModal(
        isOpen = true,
        onDismiss = {},
        onKeyAdd = {},
        onKeyCreate = {},
        onVaultAdd = {},
        vault = null,
        isKeyUploaded = false
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewSettingsModalClosed() {
    SettingsModal(
        isOpen = false,
        onDismiss = {},
        onKeyAdd = {},
        onKeyCreate = {},
        onVaultAdd = {},
        vault = null,
        isKeyUploaded = false
    )
}
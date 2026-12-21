package pl.filipizydorczyk.passwordmanager.ui.composable

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import pl.filipizydorczyk.passwordmanager.R
import pl.filipizydorczyk.passwordmanager.ShareViewModel

fun handleCopy(context: Context, text: String) {
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("label", text)
    clipboardManager.setPrimaryClip(clip)
    Toast.makeText(context, "Text copied to clipboard", Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordModal(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    label: String?,
    password: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    isLoading: Boolean = false,
    shareViewModel: ShareViewModel
) {
    val context = LocalContext.current
    var qrPassword by remember { mutableStateOf<String?>(null) }

    QrCodeModal(password = qrPassword, viewModel = shareViewModel, onDismiss = { qrPassword = null })

    if (isOpen) {
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(enabled = !isLoading && password != null, onClick = { qrPassword = password }) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share as QR code",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(enabled = label != null && password != null, onClick = { onEdit() }) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDelete() }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if(label != null && (isLoading || password != null)) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Password",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(text = label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        if (isLoading || password == null) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                        } else {
                            Text(
                                text = password,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    MainButton(text = "Copy", variant = MainButtonVariant.PRIMARY, icon = Icons.Outlined.ContentCopy, onClick = { if (password != null) handleCopy(context, password) })
                    MainButton(text = "Cancel", variant = MainButtonVariant.TEXT, icon = Icons.Outlined.Close, onClick = { onCancel() })
                }
                else {
                    Text(
                        text = "Corrupted password file",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewPasswordModalOpen() {
    PasswordModal(
        isOpen = true,
        onDismiss = {},
        label = "Example Password",
        password = "mySecretPassword",
        onEdit = {},
        onDelete = {},
        onCancel = {},
        shareViewModel = ShareViewModel(LocalContext.current.applicationContext)
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewPasswordModalClosed() {
    PasswordModal(
        isOpen = false,
        onDismiss = {},
        label = "Password",
        password = "mySecretPassword",
        onEdit = {},
        onDelete = {},
        onCancel = {},
        shareViewModel = ShareViewModel(LocalContext.current.applicationContext)
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewPasswordModalMissingDataClosed() {
    PasswordModal(
        isOpen = true,
        onDismiss = {},
        label = null,
        password = null,
        onEdit = {},
        onDelete = {},
        onCancel = {},
        shareViewModel = ShareViewModel(LocalContext.current.applicationContext)
    )
}

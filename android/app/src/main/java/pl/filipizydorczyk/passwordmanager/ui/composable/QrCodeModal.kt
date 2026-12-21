package pl.filipizydorczyk.passwordmanager.ui.composable

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.filipizydorczyk.passwordmanager.ShareState
import pl.filipizydorczyk.passwordmanager.ShareViewModel

private const val QR_BITMAP_SIZE = 512
private val QR_DISPLAY_SIZE = 240.dp

private fun generateQrBitmap(text: String, size: Int = QR_BITMAP_SIZE): Bitmap {
    val hints = mapOf(EncodeHintType.MARGIN to 1)
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    val pixels = IntArray(size * size) { i ->
        if (matrix[i % size, i / size]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrCodeModal(
    password: String?,
    viewModel: ShareViewModel,
    onDismiss: () -> Unit
) {
    if (password == null) return

    val state by viewModel.state.collectAsState()
    val shareUrl by viewModel.shareUrl.collectAsState()

    DisposableEffect(password) {
        viewModel.start(password)
        onDispose { viewModel.stop() }
    }
    LaunchedEffect(state) {
        if (state == ShareState.Delivered) onDismiss()
    }

    val url = if (state == ShareState.Ready) shareUrl else null
    val hasFailed = state == ShareState.Error || (state == ShareState.Ready && shareUrl == null)
    val context = LocalContext.current
    var qrBitmap by remember(url) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(url) {
        if (url != null) qrBitmap = withContext(Dispatchers.Default) { generateQrBitmap(url) }
    }

    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Share password", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "Scan with a device on the same Wi-Fi",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(shape = MaterialTheme.shapes.medium, color = Color.White) {
                Box(
                    modifier = Modifier.padding(12.dp).size(QR_DISPLAY_SIZE),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = qrBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Password QR code",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (!hasFailed) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = when {
                                    hasFailed -> MaterialTheme.colorScheme.error
                                    url != null -> Color(0xFF2E9E4F)
                                    else -> MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = when {
                            hasFailed -> "Couldn't start the server"
                            url != null -> url
                            else -> "Starting server.."
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = if (url != null) FontFamily.Monospace else FontFamily.Default,
                        color = if (hasFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(enabled = url != null, onClick = { if (url != null) handleCopy(context, url) }) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy link",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            MainButton(text = "Cancel", variant = MainButtonVariant.TEXT, icon = Icons.Outlined.Close, onClick = {
                viewModel.stop()
                onDismiss()
            })
        }
    }
}

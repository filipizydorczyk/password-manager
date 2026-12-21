package pl.filipizydorczyk.passwordmanager.ui.composable

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import java.security.SecureRandom

fun generatePassword(length: Int): String {
    val characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    val random = SecureRandom()
    val password = (1..length).map { characters[random.nextInt(characters.length)] }.joinToString("")
    return password
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewPasswordModal(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onCancel: () -> Unit
) {
    var name = remember { mutableStateOf("") }
    var password = remember { mutableStateOf("") }
    val surface = MaterialTheme.colorScheme.surface
    val inputColor = if (surface.luminance() > 0.5f) lerp(surface, Color.White, 0.8f) else lerp(surface, MaterialTheme.colorScheme.onSurface, 0.12f)

    LaunchedEffect(isOpen) {
        name.value = ""
        password.value = ""
    }

    if (isOpen) {
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            modifier = Modifier.fillMaxWidth(),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(text = "New password", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TextField(
                    value = name.value,
                    onValueChange = { name.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                    singleLine = true,
                    leadingIcon = { Icon(imageVector = Icons.Outlined.Label, contentDescription = null) },
                    label = { Text(text = "Name") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = inputColor,
                        unfocusedContainerColor = inputColor,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
                TextField(
                    value = password.value,
                    onValueChange = { password.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                    singleLine = true,
                    leadingIcon = { Icon(imageVector = Icons.Outlined.Lock, contentDescription = null) },
                    label = { Text(text = "Password") },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = inputColor,
                        unfocusedContainerColor = inputColor,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MainButton(text = "Generate new password", variant = MainButtonVariant.SECONDARY, icon = Icons.Outlined.Refresh, shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp), onClick = { password.value = generatePassword(14) })
                    MainButton(text = "Save", variant = MainButtonVariant.PRIMARY, icon = Icons.Outlined.Save, shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp), onClick = { onSave(name.value, password.value) })
                }
                MainButton(text = "Cancel", variant = MainButtonVariant.TEXT, icon = Icons.Outlined.Close, onClick = { onCancel() })
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewNewPasswordModalOpen() {
    NewPasswordModal(
        isOpen = true,
        onDismiss = {},
        onSave = { name, password ->
            // Handle save action in preview (no-op)
        },
        onCancel = {}
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewNewPasswordModalClosed() {
    NewPasswordModal(
        isOpen = false,
        onDismiss = {},
        onSave = { name, password ->
            // Handle save action in preview (no-op)
        },
        onCancel = {}
    )
}
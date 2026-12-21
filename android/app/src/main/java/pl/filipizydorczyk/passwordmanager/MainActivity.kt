package pl.filipizydorczyk.passwordmanager

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import pl.filipizydorczyk.passwordmanager.ui.composable.AddPasswordFloatingButton
import pl.filipizydorczyk.passwordmanager.ui.composable.AlertDialogAction
import pl.filipizydorczyk.passwordmanager.ui.composable.EditPasswordModal
import pl.filipizydorczyk.passwordmanager.ui.composable.NewPasswordModal
import pl.filipizydorczyk.passwordmanager.ui.composable.PasswordManagerAppBar
import pl.filipizydorczyk.passwordmanager.ui.composable.PasswordModal
import pl.filipizydorczyk.passwordmanager.ui.composable.SearchInput
import pl.filipizydorczyk.passwordmanager.ui.composable.SettingsModal
import pl.filipizydorczyk.passwordmanager.ui.composable.StringList
import pl.filipizydorczyk.passwordmanager.ui.theme.PasswordManagerTheme


class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val dataViewModel = DataViewModel(applicationContext)
        val shareViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ShareViewModel(applicationContext) as T
        })[ShareViewModel::class.java]

        setContent {
            PasswordManagerTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MainView(dataViewModel, shareViewModel)
                }
            }
        }
    }
}

@Composable
fun MainView(viewModel: DataViewModel, shareViewModel: ShareViewModel) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val vault by viewModel.vault.collectAsState(initial = null)
    val isKeyUploaded by viewModel.isKeyUploaded.collectAsState(initial = false)
    val passFiles by viewModel.passFiles.collectAsState(initial = arrayListOf())
    val isRefreshing by viewModel.isRefreshing.collectAsState()

    val query = remember { mutableStateOf("") }

    val openSettings = remember { mutableStateOf(false) }
    val selectedPass = remember { mutableStateOf<String?>(null) }
    val openNewPass = remember { mutableStateOf(false) }
    val editPass = remember { mutableStateOf<String?>(null) }
    val openAlertDialog = remember { mutableStateOf(false) }
    val openNewKeyDialog = remember { mutableStateOf(false) }

    val currentPass = remember { mutableStateOf<String?>(null) }
    val isPassLoading = remember { mutableStateOf(false) }
    val reloadCounter = remember { mutableStateOf(0) }

    LaunchedEffect(selectedPass.value, reloadCounter.value) {
        currentPass.value = null
        if (selectedPass.value != null) {
            isPassLoading.value = true
            currentPass.value = viewModel.getPassword(selectedPass.value)
            isPassLoading.value = false
        }
    }

    fun handleVaultChange(value: Uri?) {
        value?.let { safeUri ->
            context.contentResolver.takePersistableUriPermission(safeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            viewModel.updateVaultValue(safeUri.toString());
            Toast.makeText(context, "Set vault to $value", Toast.LENGTH_SHORT).show()
        }
    }

    fun handleKeyChange(uri: Uri?) {
        if(uri != null) {
            viewModel.uploadKeyFile(uri);
            Toast.makeText(context, "File uploaded", Toast.LENGTH_SHORT).show()
        }
        else {
            Toast.makeText(context, "Couldn't read selected file", Toast.LENGTH_SHORT).show()
        }
    }

    fun createKey() {
        if (viewModel.generateKey()) {
            Toast.makeText(context, "New key created", Toast.LENGTH_SHORT).show()
        }
    }

    fun handlePassEdit(name: String?, newPass: String) {
        val editedPassName = selectedPass.value
        if(name != null) {
            viewModel.updatePassword(name, newPass)
            editPass.value = null
            selectedPass.value = editedPassName
            reloadCounter.value++
        }
    }

    LaunchedEffect(openSettings.value, selectedPass.value, openNewPass.value, editPass.value, openAlertDialog.value) {
        focusManager.clearFocus()
    }


    Scaffold(
        topBar = { PasswordManagerAppBar(isRefreshing = isRefreshing, onSettingsClick = { openSettings.value = true }) },
        floatingActionButton = { AddPasswordFloatingButton( onClick = { openNewPass.value = true } ) }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SearchInput(value = query.value, onValueChange = { query.value = it })
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                StringList(
                    list = if (query.value.isEmpty()) {
                        passFiles.sortedBy { it }
                    } else {
                        passFiles.filter { it.contains(query.value, ignoreCase = true) }.sortedBy { it }
                    },
                    onClick = { name ->
                        viewModel.requestAuth(context as FragmentActivity) {
                            isPassLoading.value = true; currentPass.value = null; selectedPass.value = name
                        }
                    } )
            }
        }

        SettingsModal(
            isOpen = openSettings.value,
            onDismiss = { openSettings.value = false },
            onKeyAdd = { uri -> handleKeyChange(uri) },
            onKeyCreate = { if (isKeyUploaded) openNewKeyDialog.value = true else createKey() },
            onVaultAdd = { uri -> handleVaultChange(uri) },
            vault = vault,
            isKeyUploaded = isKeyUploaded
        )
        NewPasswordModal(
            isOpen = openNewPass.value,
            onDismiss = { openNewPass.value = false },
            onSave = { name, password ->
                if (vault.isNullOrEmpty() || !isKeyUploaded) {
                    Toast.makeText(context, "Finish configuration first: set a vault and a key in settings", Toast.LENGTH_LONG).show()
                } else {
                    viewModel.addPassword(name, password); openNewPass.value = false
                }
            },
            onCancel = { openNewPass.value = false }
        )
        PasswordModal(
            isOpen = selectedPass.value != null,
            onDismiss = { selectedPass.value = null },
            label = selectedPass.value,
            password = currentPass.value,
            isLoading = isPassLoading.value,
            onEdit = { editPass.value = currentPass.value },
            onDelete = { openAlertDialog.value = true },
            onCancel = { selectedPass.value = null },
            shareViewModel = shareViewModel
        )
        EditPasswordModal(
            isOpen = editPass.value != null,
            onDismiss = { editPass.value = null },
            initialValue = editPass.value,
            onSave = { newPass ->
                if (vault.isNullOrEmpty() || !isKeyUploaded) {
                    Toast.makeText(context, "Finish configuration first: set a vault and a key in settings", Toast.LENGTH_LONG).show()
                } else {
                    handlePassEdit(selectedPass.value, newPass)
                }
            },
            onCancel = {editPass.value = null}
        )
        AlertDialogAction(
            open = openAlertDialog.value,
            onDismissRequest = { openAlertDialog.value = false },
            onConfirmation = { viewModel.removePassword(selectedPass.value!!); selectedPass.value = null; openAlertDialog.value = false },
            dialogTitle = "Are you sure?",
            dialogText = "This action will remove the file with no possibility to roll back",
            icon = Icons.Default.Delete
        )
        AlertDialogAction(
            open = openNewKeyDialog.value,
            onDismissRequest = { openNewKeyDialog.value = false },
            onConfirmation = { createKey(); openNewKeyDialog.value = false },
            dialogTitle = "Replace existing key?",
            dialogText = "This will erase the current key and create a new one. You will no longer be able to access passwords encrypted with the old key.",
            icon = Icons.Default.Warning
        )

    }
}
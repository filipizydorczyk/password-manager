package pl.filipizydorczyk.passwordmanager

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.FragmentActivity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.FileReader
import java.io.FileWriter
import java.io.IOException
import java.io.OutputStream

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private const val AUTH_VALIDITY_MS = 30 * 60 * 1000L

class DataViewModel(private val context: Context) : ViewModel() {
    private val vaultKey = stringPreferencesKey("vault")

    private val _vaultValue = MutableStateFlow<String?>("")
    private val _isKeyUploaded = MutableStateFlow(false)
    private val _passFiles = MutableStateFlow<ArrayList<String>>(arrayListOf())
    private val _isRefreshing = MutableStateFlow(false)
    private var refreshJob: Job? = null

    val isRefreshing: StateFlow<Boolean> = _isRefreshing
    val vault: StateFlow<String?> = _vaultValue
    val isKeyUploaded: StateFlow<Boolean> = _isKeyUploaded
    val passFiles: StateFlow<ArrayList<String>> = _passFiles

    // Epoch millis when the last successful authentication expires; null until the user authenticates
    private val _authExpiresAt = MutableStateFlow<Long?>(null)
    val authExpiresAt: StateFlow<Long?> = _authExpiresAt

    // Devices without PIN/biometric never require (or expire) authentication
    private fun isAuthRequired(): Boolean {
        if (!isAuthAvailable(context)) return false
        val expiresAt = _authExpiresAt.value ?: return true
        return System.currentTimeMillis() >= expiresAt
    }

    fun requestAuth(activity: FragmentActivity, onSuccess: () -> Unit) {
        if (!isAuthRequired()) {
            onSuccess()
            return
        }
        authenticate(activity) {
            _authExpiresAt.value = System.currentTimeMillis() + AUTH_VALIDITY_MS
            onSuccess()
        }
    }

    init {
        viewModelScope.launch {
            val key = getPasswordKey();

            _isKeyUploaded.value = key != null;
            context.dataStore.data
                .map { preferences -> preferences[vaultKey] }
                .collect { value ->
                    _vaultValue.value = value
                    if(value != null) {
                        refreshPassFiles()
                    }
                }

        }
    }

    fun updateVaultValue(value: String) {
        viewModelScope.launch {
            context.dataStore.updateData { preferences ->
                preferences.toMutablePreferences().apply {
                    this[vaultKey] = value
                }
            }
        }
    }

    fun uploadKeyFile(uri: Uri) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes == null) {
            Toast.makeText(context, "Could not read key file", Toast.LENGTH_LONG).show()
            return
        }
        saveKeyBytes(bytes)
    }

    // AES-256 requires exactly 32 bytes
    fun saveKeyBytes(bytes: ByteArray): Boolean {
        if (bytes.size != 32) {
            Toast.makeText(context, "Invalid key: expected 32 bytes, got ${bytes.size}", Toast.LENGTH_LONG).show()
            return false
        }
        File(context.dataDir, "key").writeBytes(bytes)
        _isKeyUploaded.value = getPasswordKey() != null
        return true
    }

    fun generateKey(): Boolean {
        val bytes = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }
        return saveKeyBytes(bytes)
    }

    fun addPassword(name: String, password: String) {
        val treeUri = Uri.parse(_vaultValue.value)
        val documentFile = DocumentFile.fromTreeUri(context, treeUri)

        val keyByteArray = getPasswordKey()
        if(keyByteArray == null) {
            Toast.makeText(context, "Key file is not configured", Toast.LENGTH_LONG).show()
            return
        }

        val data = encryptString(password, keyByteArray)
        if(data == null) {
            Toast.makeText(context, "Password encrypt step failed", Toast.LENGTH_LONG).show()
            return
        }
        val jsonObject = data.toJson();

        if (documentFile != null && documentFile.canWrite()) {
            val newFile = documentFile.createFile("application/json", "$name.json")

            if (newFile != null) {
                val outputStream: OutputStream = context.contentResolver.openOutputStream(newFile.uri)!!
                outputStream.write(jsonObject.toByteArray())
                outputStream.close()
            } else {
                Toast.makeText(context, "Password with this name can not be created.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "You can't save password in this directory.", Toast.LENGTH_LONG).show()
        }

        refreshPassFiles()
    }

    fun updatePassword(name: String, password: String) {
        val treeUri = Uri.parse(_vaultValue.value)
        val documentFile = DocumentFile.fromTreeUri(context, treeUri)

        val keyByteArray = getPasswordKey()
        if(keyByteArray == null) {
            Toast.makeText(context, "Key file is not configured", Toast.LENGTH_LONG).show()
            return
        }

        val data = encryptString(password, keyByteArray)
        if(data == null) {
            Toast.makeText(context, "Password encrypt step failed", Toast.LENGTH_LONG).show()
            return
        }
        val jsonObject = data.toJson();

        if (documentFile != null && documentFile.canWrite()) {
            val existingFile = documentFile.findFile(name)
            if (existingFile != null) {
                val outputStream: OutputStream = context.contentResolver.openOutputStream(existingFile.uri)!!
                outputStream.write(jsonObject.toByteArray())
                outputStream.close()
            } else {
                Toast.makeText(context, "Password with this name does not exist.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "You can't save password in this directory.", Toast.LENGTH_LONG).show()
        }

        refreshPassFiles()
    }

    suspend fun getPassword(name: String?): String? {
        if(name == null) {
            return null;
        }

        if(vault.value == null) {
            return null;
        }

        val keyByteArray = getPasswordKey()
        if(keyByteArray == null) {
            Toast.makeText(context, "Key file is not configured", Toast.LENGTH_LONG).show()
            return null;
        }

        return withContext(Dispatchers.IO) { readPassword(name, keyByteArray) }
    }

    private fun readPassword(name: String, keyByteArray: ByteArray): String? {
        val baseUri = Uri.parse(vault.value)
        val documentFile = DocumentFile.fromTreeUri(context, baseUri)
        val file = documentFile?.findFile(name) ?: return null

        return try {
            val uri = file.uri
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(uri)

            val gson = Gson()
            val data = gson.fromJson(inputStream?.reader(), PasswordDataModel::class.java)
            inputStream?.close()



            decryptString(data.encryptedData, keyByteArray, data.iv);
        } catch (e: Exception) {
            e.printStackTrace();
            null;
        }
    }

    fun removePassword(name: String) {
        val treeUri = Uri.parse(_vaultValue.value)
        val documentFile = DocumentFile.fromTreeUri(context, treeUri)

        if (documentFile != null && documentFile.canWrite()) {
            val fileToRemove = documentFile.findFile(name)

            if (fileToRemove != null && documentFile.canWrite()) {
                fileToRemove.delete()
            } else {
                Toast.makeText(context, "Password with this name can not be deleted.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "You can't delete password in this directory.", Toast.LENGTH_LONG).show()
        }

        refreshPassFiles()
    }

    private fun getPasswordKey(): ByteArray? {
        val file = File(context.dataDir, "key")
        if (file.exists()) {
            return file.readBytes();
        }

        return null;
    }

    private fun readFilesInDirectory(uriString: String): ArrayList<String> {
        val contentResolver = context.contentResolver
        val uri = Uri.parse(uriString)
        val documentId = DocumentsContract.getTreeDocumentId(uri) ?: return arrayListOf()

        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(uri, documentId)
        val files = arrayListOf<String>()

        contentResolver.query(childrenUri, null, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val fileName = cursor.getString(cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME))
                if (!fileName.startsWith(".")) {
                    files.add(fileName)
                }
            }
        }

        return files
    }

    private fun refreshPassFiles() {
        val vaultUri = _vaultValue.value ?: return

        refreshJob?.cancel()
        val job = viewModelScope.launch {
            _isRefreshing.value = true
            try {
                _passFiles.value = withContext(Dispatchers.IO) { readFilesInDirectory(vaultUri) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Toast.makeText(context, "Security exception: ${e.message}", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "An error occurred: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
        refreshJob = job
        job.invokeOnCompletion {
            // A newer refresh replaces this job, so only the latest one clears the flag
            if (refreshJob === job) _isRefreshing.value = false
        }
    }
}
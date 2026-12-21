package pl.filipizydorczyk.passwordmanager

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.net.Inet4Address

sealed interface ShareState {
    object Idle : ShareState
    object Starting : ShareState
    object Ready : ShareState
    object Delivered : ShareState
    object Error : ShareState
}

class ShareViewModel(context: Context) : ViewModel() {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _state = MutableStateFlow<ShareState>(ShareState.Idle)
    private val _localDeviceIp = MutableStateFlow<String?>(null)
    private val _port = MutableStateFlow<Int?>(null)

    val state: StateFlow<ShareState> = _state
    val localDeviceIp: StateFlow<String?> = _localDeviceIp
    val isServerStarting: StateFlow<Boolean> = _state
        .map { it == ShareState.Starting }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val shareUrl: StateFlow<String?> = combine(_localDeviceIp, _port) { ip, port ->
        if (ip != null && port != null) "http://$ip:$port${ShareServer.SHARE_PATH}" else null
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private var server: ShareServer? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            _localDeviceIp.value = ipFrom(linkProperties)
        }

        override fun onLost(network: Network) {
            _localDeviceIp.value = null
        }
    }

    init {
        runCatching {
            val cm = connectivityManager ?: return@runCatching
            _localDeviceIp.value = cm.activeNetwork?.let { cm.getLinkProperties(it) }?.let(::ipFrom)
            cm.registerDefaultNetworkCallback(networkCallback)
        }
    }

    private fun ipFrom(properties: LinkProperties): String? =
        properties.linkAddresses
            .map { it.address }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress

    fun start(password: String) {
        stopServer()
        _state.value = ShareState.Starting
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val newServer = ShareServer(password) { onDelivered() }
                newServer.start()
                server = newServer
                _port.value = newServer.port
                _state.value = if (_localDeviceIp.value != null) ShareState.Ready else ShareState.Error
                if (_state.value == ShareState.Error) stopServer()
            } catch (e: Exception) {
                stopServer()
                _state.value = ShareState.Error
            }
        }
    }

    fun stop() {
        stopServer()
        _state.value = ShareState.Idle
    }

    private fun onDelivered() {
        _state.value = ShareState.Delivered
        viewModelScope.launch(Dispatchers.IO) {
            // let the response finish before closing connections
            delay(500)
            stopServer()
        }
    }

    @Synchronized
    private fun stopServer() {
        server?.stop()
        server = null
        _port.value = null
    }

    override fun onCleared() {
        stopServer()
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
    }
}

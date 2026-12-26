package org.amnezia.vpn

import android.app.Activity
import android.content.Context
import org.amnezia.vpn.protocol.ProtocolState

const val ACTION_CONNECT = "org.amnezia.vpn.action.connect"
const val ACTION_DISCONNECT = "org.amnezia.vpn.action.disconnect"
const val EXTRA_PROTOCOL = "PROTOCOL"

object VpnStateStore {
    suspend fun getVpnState(): VpnState = error("compile only")
}

class VpnState(val protocolState: ProtocolState, val serverName: String?, val vpnProto: VpnProto?)

enum class VpnProto(val processName: String, val serviceClass: Class<*>) {
    AWG("", Any::class.java)
}

class AmneziaVpnService {
    companion object {
        fun isRunning(context: Context, processName: String): Boolean = error("compile only")
    }
}

class VpnRequestActivity : Activity()

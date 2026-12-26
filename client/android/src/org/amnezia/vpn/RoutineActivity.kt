package org.amnezia.vpn

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.amnezia.vpn.protocol.ProtocolState
import org.amnezia.vpn.protocol.ProtocolState.CONNECTED
import org.amnezia.vpn.protocol.ProtocolState.DISCONNECTED
import org.amnezia.vpn.protocol.ProtocolState.DISCONNECTING
import org.amnezia.vpn.protocol.ProtocolState.UNKNOWN

internal fun routineCommand(action: String?, state: ProtocolState): String? = when (action) {
    "org.amnezia.vpn.routine.ON" -> if (state == DISCONNECTED || state == UNKNOWN) ACTION_CONNECT else null
    "org.amnezia.vpn.routine.OFF" -> if (state == DISCONNECTED || state == DISCONNECTING) null else ACTION_DISCONNECT
    "org.amnezia.vpn.routine.TOGGLE" -> when (state) {
        CONNECTED -> ACTION_DISCONNECT
        DISCONNECTED, UNKNOWN -> ACTION_CONNECT
        else -> null
    }
    else -> null
}

class RoutineActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val state = runBlocking { withTimeoutOrNull(1500) { VpnStateStore.getVpnState() } } ?: return
            val proto = state.vpnProto ?: return
            val running = AmneziaVpnService.isRunning(this, proto.processName)
            when (routineCommand(intent.action, if (running) state.protocolState else DISCONNECTED)) {
                ACTION_DISCONNECT -> sendBroadcast(Intent(ACTION_DISCONNECT).setPackage(packageName))
                ACTION_CONNECT -> if (state.serverName != null) {
                    if (VpnService.prepare(this) == null) {
                        startForegroundService(Intent(this, proto.serviceClass))
                    } else {
                        startActivity(Intent(this, VpnRequestActivity::class.java).putExtra(EXTRA_PROTOCOL, proto))
                    }
                }
            }
        } catch (e: IllegalStateException) {
            android.util.Log.w("RoutineActivity", "VPN service start restricted", e)
        } catch (e: SecurityException) {
            android.util.Log.w("RoutineActivity", "VPN permission denied", e)
        } finally {
            finish()
        }
    }
}

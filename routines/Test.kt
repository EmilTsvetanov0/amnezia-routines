package org.amnezia.vpn

import org.amnezia.vpn.protocol.ProtocolState
import org.amnezia.vpn.protocol.ProtocolState.*

fun main() {
    val commands = mapOf(
        DISCONNECTED to listOf(ACTION_CONNECT, null, ACTION_CONNECT),
        CONNECTED to listOf(null, ACTION_DISCONNECT, ACTION_DISCONNECT),
        CONNECTING to listOf(null, ACTION_DISCONNECT, null),
        RECONNECTING to listOf(null, ACTION_DISCONNECT, null),
        DISCONNECTING to listOf(null, null, null),
        UNKNOWN to listOf(ACTION_CONNECT, ACTION_DISCONNECT, ACTION_CONNECT)
    )
    for (state in ProtocolState.entries) {
        val result = listOf("ON", "OFF", "TOGGLE").map { routineCommand("org.amnezia.vpn.routine.$it", state) }
        check(result == commands[state]) { "Unexpected commands for $state" }
        check(routineCommand(null, state) == null)
    }
}

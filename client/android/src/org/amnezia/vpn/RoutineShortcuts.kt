package org.amnezia.vpn

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.util.Log
import androidx.startup.Initializer

class RoutineShortcuts : Initializer<Unit> {
    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()

    override fun create(context: Context) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        try {
            val pinned = manager.pinnedShortcuts.filter { it.isImmutable }.map { it.id }
            val current = manager.dynamicShortcuts.associateBy { it.id }
            val shortcuts = listOf("ON", "OFF", "TOGGLE").mapIndexed { rank, command ->
                val key = "vpn_${command.lowercase()}"
                val id = if (key in pinned) "routine_$key" else key
                val label = context.resources.getIdentifier(key, "string", context.packageName)
                val intent = Intent(context, RoutineActivity::class.java)
                    .setAction("org.amnezia.vpn.routine.$command")
                    .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                ShortcutInfo.Builder(context, id)
                    .setShortLabel(context.getString(label))
                    .setIcon(Icon.createWithResource(context, context.applicationInfo.icon))
                    .setIntent(intent)
                    .setRank(rank)
                    .build()
            }
            if (shortcuts.any { current[it.id]?.shortLabel != it.shortLabel }) {
                manager.addDynamicShortcuts(shortcuts)
            }
        } catch (e: RuntimeException) {
            Log.w("RoutineShortcuts", "Could not publish VPN shortcuts", e)
        }
    }
}

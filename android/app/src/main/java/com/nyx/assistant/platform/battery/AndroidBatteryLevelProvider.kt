package com.nyx.assistant.platform.battery

import android.content.Context
import android.os.BatteryManager
import com.nyx.assistant.command.BatteryLevelProvider

/** Android adapter for the read-only battery percentage exposed by BatteryManager. */
class AndroidBatteryLevelProvider(
    context: Context
) : BatteryLevelProvider {
    private val batteryManager = context.applicationContext
        .getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    override fun currentBatteryPercentage(): Int? =
        batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
}

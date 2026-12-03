package com.prism.companion.bluetooth

/** Process-local bridge shared by the Android notification listener and the companion ViewModel. */
object BleCommandBridge {
    @Volatile
    var manager: BleManager? = null
}

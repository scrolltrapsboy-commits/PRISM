package com.prism.companion.bluetooth

import java.util.ArrayDeque

/**
 * Serializes GATT operations: Android allows only one outstanding operation per connection.
 * Each op returns true if it was started (a callback will call [complete]) and false if it
 * failed to start (the queue moves on). Must be used from a single thread (main).
 */
class GattQueue {
    private val ops = ArrayDeque<() -> Boolean>()
    private var busy = false

    val pending: Int get() = ops.size + if (busy) 1 else 0

    fun enqueue(op: () -> Boolean) {
        ops.add(op)
        drain()
    }

    fun complete() {
        busy = false
        drain()
    }

    fun clear() {
        ops.clear()
        busy = false
    }

    private fun drain() {
        while (!busy) {
            val op = ops.poll() ?: return
            busy = true
            val started = try { op() } catch (_: Throwable) { false }
            if (!started) busy = false
        }
    }
}

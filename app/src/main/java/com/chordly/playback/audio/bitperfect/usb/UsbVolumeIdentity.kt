/*
 * Copyright (C) 2026 Chordly Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.chordly.playback.audio.bitperfect.usb

/**
 * A DAC's stable persisted-volume identity. Only a non-blank serial number is
 * accepted: model/vendor fallbacks could apply one DAC's level to another.
 */
internal object UsbVolumeIdentity {

    /** Prefix of a persisted DAC level in its preference file. */
    const val VOLUME_KEY_PREFIX = "db:"

    fun stableKey(serialNumber: String?): String? =
        serialNumber?.trim()?.takeIf { it.isNotEmpty() }?.let { "serial:$it" }

    /**
     * Copies DAC levels from the preference file used before the rename into
     * the current one. Only `db:` entries holding a Float migrate, a value
     * already written under the new key wins, and the copied count is returned
     * so the caller can remove the legacy file.
     */
    fun migrate(
        legacy: Map<String, *>,
        currentKeys: Set<String>,
        write: (String, Float) -> Unit,
    ): Int {
        var copied = 0
        for ((key, value) in legacy) {
            if (!key.startsWith(VOLUME_KEY_PREFIX) || value !is Float) continue
            if (key in currentKeys) continue
            write(key, value)
            copied++
        }
        return copied
    }
}

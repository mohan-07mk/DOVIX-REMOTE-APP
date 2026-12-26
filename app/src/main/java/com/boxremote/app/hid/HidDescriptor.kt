package com.boxremote.app.hid

/**
 * Composite USB/Bluetooth HID report descriptor and keycode mappings.
 *
 * Report IDs:
 *  - [REPORT_ID_KEYBOARD] (1): 8-byte boot-compatible keyboard report
 *  - [REPORT_ID_MOUSE] (2): 4-byte relative mouse report (buttons, dx, dy, wheel)
 *  - [REPORT_ID_CONSUMER] (3): 2-byte little-endian Consumer Control usage code
 */
object HidDescriptor {
    const val REPORT_ID_KEYBOARD = 1
    const val REPORT_ID_MOUSE = 2
    const val REPORT_ID_CONSUMER = 3

    // Keyboard modifier bits
    const val MOD_NONE: Byte = 0x00
    const val MOD_LEFT_SHIFT: Byte = 0x02

    // Keyboard HID usage codes (Usage Page 0x07)
    const val KEY_ENTER: Byte = 0x28
    const val KEY_BACKSPACE: Byte = 0x2A
    const val KEY_TAB: Byte = 0x2B
    const val KEY_SPACE: Byte = 0x2C
    const val KEY_RIGHT: Byte = 0x4F
    const val KEY_LEFT: Byte = 0x50
    const val KEY_DOWN: Byte = 0x51
    const val KEY_UP: Byte = 0x52

    // Mouse button bitmask
    const val MOUSE_BUTTON_NONE: Byte = 0x00
    const val MOUSE_BUTTON_LEFT: Byte = 0x01
    const val MOUSE_BUTTON_RIGHT: Byte = 0x02

    // Consumer Control HID usage codes (Usage Page 0x0C)
    const val CONSUMER_POWER = 0x0030
    const val CONSUMER_MENU = 0x0040
    const val CONSUMER_CHANNEL_UP = 0x009C
    const val CONSUMER_CHANNEL_DOWN = 0x009D
    const val CONSUMER_MUTE = 0x00E2
    const val CONSUMER_VOLUME_UP = 0x00E9
    const val CONSUMER_VOLUME_DOWN = 0x00EA
    const val CONSUMER_HOME = 0x0223
    const val CONSUMER_BACK = 0x0224

    val COMPOSITE_DESCRIPTOR: ByteArray = byteArrayOf(
        // ============================================================
        // Report ID 1: Keyboard (8 bytes input: modifier, reserved, 6 keys)
        // ============================================================
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x06.toByte(), // Usage (Keyboard)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), REPORT_ID_KEYBOARD.toByte(), // Report ID (1)
        0x05.toByte(), 0x07.toByte(), //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0xE0.toByte(), //   Usage Minimum (Left Control)
        0x29.toByte(), 0xE7.toByte(), //   Usage Maximum (Right GUI)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(), //   Report Size (1)
        0x95.toByte(), 0x08.toByte(), //   Report Count (8)
        0x81.toByte(), 0x02.toByte(), //   Input (Data, Variable, Absolute) - Modifiers
        0x95.toByte(), 0x01.toByte(), //   Report Count (1)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8)
        0x81.toByte(), 0x01.toByte(), //   Input (Constant) - Reserved byte
        0x95.toByte(), 0x05.toByte(), //   Report Count (5)
        0x75.toByte(), 0x01.toByte(), //   Report Size (1)
        0x05.toByte(), 0x08.toByte(), //   Usage Page (LEDs)
        0x19.toByte(), 0x01.toByte(), //   Usage Minimum (Num Lock)
        0x29.toByte(), 0x05.toByte(), //   Usage Maximum (Kana)
        0x91.toByte(), 0x02.toByte(), //   Output (Data, Variable, Absolute) - LEDs
        0x95.toByte(), 0x01.toByte(), //   Report Count (1)
        0x75.toByte(), 0x03.toByte(), //   Report Size (3)
        0x91.toByte(), 0x01.toByte(), //   Output (Constant) - LED padding
        0x95.toByte(), 0x06.toByte(), //   Report Count (6)
        0x75.toByte(), 0x08.toByte(), //   Report Size (8)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x25.toByte(), 0x73.toByte(), //   Logical Maximum (115)
        0x05.toByte(), 0x07.toByte(), //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0x00.toByte(), //   Usage Minimum (0)
        0x29.toByte(), 0x73.toByte(), //   Usage Maximum (115)
        0x81.toByte(), 0x00.toByte(), //   Input (Data, Array) - Keycodes
        0xC0.toByte(),                // End Collection

        // ============================================================
        // Report ID 2: Mouse (4 bytes input: buttons, dx, dy, wheel)
        // ============================================================
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x02.toByte(), // Usage (Mouse)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), REPORT_ID_MOUSE.toByte(), // Report ID (2)
        0x09.toByte(), 0x01.toByte(), //   Usage (Pointer)
        0xA1.toByte(), 0x00.toByte(), //   Collection (Physical)
        0x05.toByte(), 0x09.toByte(), //     Usage Page (Buttons)
        0x19.toByte(), 0x01.toByte(), //     Usage Minimum (Button 1 - Left)
        0x29.toByte(), 0x03.toByte(), //     Usage Maximum (Button 3 - Middle)
        0x15.toByte(), 0x00.toByte(), //     Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), //     Logical Maximum (1)
        0x95.toByte(), 0x03.toByte(), //     Report Count (3)
        0x75.toByte(), 0x01.toByte(), //     Report Size (1)
        0x81.toByte(), 0x02.toByte(), //     Input (Data, Variable, Absolute) - Buttons
        0x95.toByte(), 0x01.toByte(), //     Report Count (1)
        0x75.toByte(), 0x05.toByte(), //     Report Size (5)
        0x81.toByte(), 0x01.toByte(), //     Input (Constant) - Button padding
        0x05.toByte(), 0x01.toByte(), //     Usage Page (Generic Desktop)
        0x09.toByte(), 0x30.toByte(), //     Usage (X)
        0x09.toByte(), 0x31.toByte(), //     Usage (Y)
        0x09.toByte(), 0x38.toByte(), //     Usage (Wheel)
        0x15.toByte(), 0x81.toByte(), //     Logical Minimum (-127)
        0x25.toByte(), 0x7F.toByte(), //     Logical Maximum (127)
        0x75.toByte(), 0x08.toByte(), //     Report Size (8)
        0x95.toByte(), 0x03.toByte(), //     Report Count (3)
        0x81.toByte(), 0x06.toByte(), //     Input (Data, Variable, Relative) - X, Y, Wheel
        0xC0.toByte(),                //   End Collection (Physical)
        0xC0.toByte(),                // End Collection (Application)

        // ============================================================
        // Report ID 3: Consumer Control (2 bytes input: 16-bit LE usage)
        // ============================================================
        0x05.toByte(), 0x0C.toByte(), // Usage Page (Consumer)
        0x09.toByte(), 0x01.toByte(), // Usage (Consumer Control)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), REPORT_ID_CONSUMER.toByte(), // Report ID (3)
        0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x02.toByte(), // Logical Maximum (0x02FF)
        0x19.toByte(), 0x00.toByte(), //   Usage Minimum (0)
        0x2A.toByte(), 0xFF.toByte(), 0x02.toByte(), // Usage Maximum (0x02FF)
        0x75.toByte(), 0x10.toByte(), //   Report Size (16)
        0x95.toByte(), 0x01.toByte(), //   Report Count (1)
        0x81.toByte(), 0x00.toByte(), //   Input (Data, Array, Absolute)
        0xC0.toByte(),                // End Collection
    )

    data class HidKeyStroke(
        val keyCode: Byte,
        val modifier: Byte = MOD_NONE,
    )

    /**
     * Maps a US-layout ASCII character to a HID keyboard keystroke.
     * Returns null if the character is unsupported.
     */
    fun charToHidKeyStroke(ch: Char): HidKeyStroke? {
        return when (ch) {
            in 'a'..'z' -> HidKeyStroke((0x04 + (ch - 'a')).toByte())
            in 'A'..'Z' -> HidKeyStroke((0x04 + (ch - 'A')).toByte(), MOD_LEFT_SHIFT)
            in '1'..'9' -> HidKeyStroke((0x1E + (ch - '1')).toByte())
            '0' -> HidKeyStroke(0x27.toByte())
            '!' -> HidKeyStroke(0x1E.toByte(), MOD_LEFT_SHIFT)
            '@' -> HidKeyStroke(0x1F.toByte(), MOD_LEFT_SHIFT)
            '#' -> HidKeyStroke(0x20.toByte(), MOD_LEFT_SHIFT)
            '$' -> HidKeyStroke(0x21.toByte(), MOD_LEFT_SHIFT)
            '%' -> HidKeyStroke(0x22.toByte(), MOD_LEFT_SHIFT)
            '^' -> HidKeyStroke(0x23.toByte(), MOD_LEFT_SHIFT)
            '&' -> HidKeyStroke(0x24.toByte(), MOD_LEFT_SHIFT)
            '*' -> HidKeyStroke(0x25.toByte(), MOD_LEFT_SHIFT)
            '(' -> HidKeyStroke(0x26.toByte(), MOD_LEFT_SHIFT)
            ')' -> HidKeyStroke(0x27.toByte(), MOD_LEFT_SHIFT)
            '\n' -> HidKeyStroke(KEY_ENTER)
            '\t' -> HidKeyStroke(KEY_TAB)
            ' ' -> HidKeyStroke(KEY_SPACE)
            '-' -> HidKeyStroke(0x2D.toByte())
            '_' -> HidKeyStroke(0x2D.toByte(), MOD_LEFT_SHIFT)
            '=' -> HidKeyStroke(0x2E.toByte())
            '+' -> HidKeyStroke(0x2E.toByte(), MOD_LEFT_SHIFT)
            '[' -> HidKeyStroke(0x2F.toByte())
            '{' -> HidKeyStroke(0x2F.toByte(), MOD_LEFT_SHIFT)
            ']' -> HidKeyStroke(0x30.toByte())
            '}' -> HidKeyStroke(0x30.toByte(), MOD_LEFT_SHIFT)
            '\\' -> HidKeyStroke(0x31.toByte())
            '|' -> HidKeyStroke(0x31.toByte(), MOD_LEFT_SHIFT)
            ';' -> HidKeyStroke(0x33.toByte())
            ':' -> HidKeyStroke(0x33.toByte(), MOD_LEFT_SHIFT)
            '\'' -> HidKeyStroke(0x34.toByte())
            '"' -> HidKeyStroke(0x34.toByte(), MOD_LEFT_SHIFT)
            '`' -> HidKeyStroke(0x35.toByte())
            '~' -> HidKeyStroke(0x35.toByte(), MOD_LEFT_SHIFT)
            ',' -> HidKeyStroke(0x36.toByte())
            '<' -> HidKeyStroke(0x36.toByte(), MOD_LEFT_SHIFT)
            '.' -> HidKeyStroke(0x37.toByte())
            '>' -> HidKeyStroke(0x37.toByte(), MOD_LEFT_SHIFT)
            '/' -> HidKeyStroke(0x38.toByte())
            '?' -> HidKeyStroke(0x38.toByte(), MOD_LEFT_SHIFT)
            else -> null
        }
    }

    /**
     * Returns unique unsupported characters in [text] (ignoring '\r').
     */
    fun findUnsupportedChars(text: String): List<Char> {
        val unsupported = LinkedHashSet<Char>()
        for (ch in text) {
            if (ch == '\r') continue
            if (charToHidKeyStroke(ch) == null) {
                unsupported.add(ch)
            }
        }
        return unsupported.toList()
    }

    fun keyboardReport(modifier: Byte = MOD_NONE, keyCode: Byte = 0x00): ByteArray {
        return byteArrayOf(modifier, 0x00, keyCode, 0x00, 0x00, 0x00, 0x00, 0x00)
    }

    fun mouseReport(buttons: Byte, dx: Int, dy: Int, wheel: Int): ByteArray {
        return byteArrayOf(
            buttons,
            dx.coerceIn(-127, 127).toByte(),
            dy.coerceIn(-127, 127).toByte(),
            wheel.coerceIn(-127, 127).toByte(),
        )
    }

    fun consumerReport(usageCode: Int): ByteArray {
        val low = (usageCode and 0xFF).toByte()
        val high = ((usageCode ushr 8) and 0xFF).toByte()
        return byteArrayOf(low, high)
    }
}

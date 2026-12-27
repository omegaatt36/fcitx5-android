/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.text.InputType
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.input.picker.PickerWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChewingKeyboardTest {
    private fun ime(uniqueName: String, addon: String = "") = InputMethodEntry(
        uniqueName, "", "", "", "", "", addon, false
    )

    @Test
    fun daChenMappingIsCompleteAndUsesAscii() {
        val mapping = ChewingKeyboard.DaChenMapping.flatten().toMap()
        assertEquals(41, mapping.size)
        assertEquals(
            "1234567890-qwertyuiopasdfghjkl;zxcvbnm,./",
            ChewingKeyboard.DaChenMapping.flatten().joinToString("") { it.second }
        )
        assertTrue(mapping.values.all { value -> value.length == 1 && value[0].code < 128 })
        assertEquals("1", mapping["ㄅ"])
        assertEquals("6", mapping["ˊ"])
        assertEquals("7", mapping["˙"])
        assertEquals(".", mapping["ㄡ"])
        assertEquals("/", mapping["ㄥ"])
    }

    @Test
    fun detectsChewingByUniqueNameOrAddon() {
        assertTrue(ChewingKeyboard.isChewing(ime("chewing")))
        assertTrue(ChewingKeyboard.isChewing(ime("variant", "chewing")))
        assertFalse(ChewingKeyboard.isChewing(ime("keyboard-us", "keyboard")))
    }

    @Test
    fun keyboardSelectionPreservesNumericLayouts() {
        val chewing = ime("chewing", "chewing")
        assertEquals(
            ChewingKeyboard.Name,
            KeyboardWindow.selectKeyboard(InputType.TYPE_CLASS_TEXT, chewing)
        )
        assertEquals(
            NumberKeyboard.Name,
            KeyboardWindow.selectKeyboard(InputType.TYPE_CLASS_NUMBER, chewing)
        )
        assertEquals(
            NumberKeyboard.Name,
            KeyboardWindow.selectKeyboard(InputType.TYPE_CLASS_PHONE, chewing)
        )
        assertEquals(
            TextKeyboard.Name,
            KeyboardWindow.selectKeyboard(InputType.TYPE_CLASS_TEXT, ime("keyboard-us"))
        )
    }

    @Test
    fun defaultLayoutOmitsCandidateSymbolAndPeriodKeys() {
        val labels = ChewingKeyboard.Layout.flatten().mapNotNull {
            (it.appearance as? KeyDef.Appearance.Text)?.displayText
        }
        assertFalse("選" in labels)
        assertFalse("符" in labels)
        assertFalse("。" in labels)
    }

    @Test
    fun bottomRowCommitsChineseComma() {
        val comma = ChewingKeyboard.Layout.last()[1]
        assertEquals("，", (comma.appearance as KeyDef.Appearance.Text).displayText)
        val press = comma.behaviors.single() as KeyDef.Behavior.Press
        assertEquals(KeyAction.CommitAction("，"), press.action)
    }

    @Test
    fun bottomRowWidensBackspaceAndReturnWithoutShrinkingSpace() {
        val bottomRow = ChewingKeyboard.Layout.last()
        val backspace = bottomRow.single { it is BackspaceKey }
        val enter = bottomRow.single { it is ReturnKey }
        val fixedWidth = bottomRow.sumOf { it.appearance.percentWidth.toDouble() }

        assertEquals(6, bottomRow.size)
        assertEquals(0.12f, backspace.appearance.percentWidth, 0f)
        assertEquals(0.14f, enter.appearance.percentWidth, 0f)
        assertTrue(bottomRow.any { it is SpaceKey && it.appearance.percentWidth == 0f })
        assertEquals(0.48, 1.0 - fixedWidth, 0.0001)
    }

    @Test
    fun abcNavigationReturnsToActiveAlphabeticKeyboard() {
        val chewing = ime("chewing", "chewing")
        assertEquals(
            ChewingKeyboard.Name,
            KeyboardWindow.resolveTextLayout(
                TextKeyboard.Name, InputType.TYPE_CLASS_TEXT, chewing
            )
        )
        assertEquals(
            TextKeyboard.Name,
            KeyboardWindow.resolveTextLayout(
                TextKeyboard.Name, InputType.TYPE_CLASS_TEXT, ime("keyboard-us")
            )
        )
        assertEquals(
            NumberKeyboard.Name,
            KeyboardWindow.resolveTextLayout(
                TextKeyboard.Name, InputType.TYPE_CLASS_PHONE, chewing
            )
        )
        assertEquals(
            PickerWindow.Key.Symbol.name,
            KeyboardWindow.resolveTextLayout(
                PickerWindow.Key.Symbol.name, InputType.TYPE_CLASS_TEXT, chewing
            )
        )
    }

    @Test
    fun alphabeticKeyboardsAreNotRememberedAsSymbolLayouts() {
        assertFalse(KeyboardWindow.shouldRememberSymbolLayout(TextKeyboard.Name))
        assertFalse(KeyboardWindow.shouldRememberSymbolLayout(ChewingKeyboard.Name))
        assertTrue(KeyboardWindow.shouldRememberSymbolLayout(NumberKeyboard.Name))
        assertTrue(
            KeyboardWindow.shouldRememberSymbolLayout(PickerWindow.Key.Symbol.name)
        )
    }
}

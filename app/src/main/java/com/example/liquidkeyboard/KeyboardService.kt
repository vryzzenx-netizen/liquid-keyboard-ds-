package com.example.liquidkeyboard

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View

class KeyboardService : InputMethodService() {

    private lateinit var keyboardView: KeyboardView

    override fun onCreateInputView(): View {
        keyboardView = KeyboardView(this)
        keyboardView.setKeyboardListener(object : KeyboardView.KeyboardListener {
            override fun onKey(text: String) {
                currentInputConnection?.commitText(text, 1)
            }

            override fun onDelete() {
                currentInputConnection?.deleteSurroundingText(1, 0)
            }

            override fun onEnter() {
                currentInputConnection?.sendKeyEvent(
                    KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)
                )
                currentInputConnection?.sendKeyEvent(
                    KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER)
                )
            }
        })
        return keyboardView
    }
}
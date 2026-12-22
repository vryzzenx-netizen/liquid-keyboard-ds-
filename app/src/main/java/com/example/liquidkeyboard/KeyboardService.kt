package com.example.liquidkeyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.ViewGroup

class KeyboardService : InputMethodService() {

    private lateinit var keyboardView: KeyboardView

    override fun onCreateInputView(): View {
        keyboardView = KeyboardView(this)
        keyboardView.setKeyboardListener(object : KeyboardView.KeyboardListener {
            override fun onKey(text: String) {
                currentInputConnection.commitText(text, 1)
            }
            override fun onDelete() {
                currentInputConnection.deleteSurroundingText(1, 0)
            }
            override fun onEnter() {
                currentInputConnection.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER))
            }
        })
        return keyboardView
    }
}
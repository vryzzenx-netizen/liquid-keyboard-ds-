package com.example.liquidkeyboard

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import kotlin.math.max

class KeyboardView(context: Context) : View(context) {

    interface KeyboardListener {
        fun onKey(text: String)
        fun onDelete()
        fun onEnter()
    }

    private var listener: KeyboardListener? = null
    private var currentLayout = Layout.EN
    private val keys = mutableListOf<Key>()
    private var pressedKey: Key? = null
    private var pressScale = 1f
    private var pressAnim: SpringAnimation? = null

    enum class Layout { EN, RU }

    data class Key(
        val label: String,
        val row: Int,
        val col: Int,
        val width: Float = 1f,
        val action: KeyAction
    )

    sealed class KeyAction {
        object Text : KeyAction()
        object Delete : KeyAction()
        object Enter : KeyAction()
        object Shift : KeyAction()
        object SwitchLang : KeyAction()
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null) // Для корректной работы шейдера
        buildLayout(Layout.EN)
    }

    fun setKeyboardListener(l: KeyboardListener) { listener = l }

    private fun buildLayout(layout: Layout) {
        keys.clear()
        when (layout) {
            Layout.EN -> {
                val rows = listOf(
                    listOf("q","w","e","r","t","y","u","i","o","p"),
                    listOf("a","s","d","f","g","h","j","k","l"),
                    listOf("⇧","z","x","c","v","b","n","m","⌫"),
                    listOf("123","🌐","space","⏎")
                )
                addKeys(rows, Layout.EN)
            }
            Layout.RU -> {
                val rows = listOf(
                    listOf("й","ц","у","к","е","н","г","ш","щ","з"),
                    listOf("ф","ы","в","а","п","р","о","л","д"),
                    listOf("⇧","я","ч","с","м","и","т","ь","⌫"),
                    listOf("123","🌐","space","⏎")
                )
                addKeys(rows, Layout.RU)
            }
        }
    }

    private fun addKeys(rows: List<List<String>>, layout: Layout) {
        rows.forEachIndexed { rowIdx, row ->
            row.forEachIndexed { colIdx, label ->
                val action = when (label) {
                    "⇧" -> KeyAction.Shift
                    "⌫" -> KeyAction.Delete
                    "⏎" -> KeyAction.Enter
                    "🌐" -> KeyAction.SwitchLang
                    "space" -> KeyAction.Text
                    else -> KeyAction.Text
                }
                val width = when (label) {
                    "space" -> 3f
                    "⇧", "⌫", "⏎", "🌐", "123" -> 1.5f
                    else -> 1f
                }
                keys.add(Key(label, rowIdx, colIdx, width, action))
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Отрисовка фона с эффектом LiquidGlass "Алмаз"
        drawLiquidGlassBackground(canvas)

        val keyHeight = height / 4f
        val totalWidth = width.toFloat()
        val rowWidths = keys.groupBy { it.row }.mapValues { (_, list) -> list.sumOf { it.width.toDouble() }.toFloat() }

        keys.forEach { key ->
            val rowWidth = rowWidths[key.row] ?: 1f
            val keyWidth = (totalWidth / rowWidth) * key.width
            val x = keys.filter { it.row == key.row && it.col < key.col }.sumOf { (totalWidth / rowWidth) * it.width.toDouble() }.toFloat()
            val y = key.row * keyHeight

            val rect = RectF(x + 4, y + 4, x + keyWidth - 4, y + keyHeight - 4)
            val isPressed = pressedKey == key
            val scale = if (isPressed) pressScale else 1f

            canvas.save()
            canvas.scale(scale, scale, rect.centerX(), rect.centerY())

            // Фон клавиши (стекло)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = if (isPressed) Color.argb(180, 255, 255, 255) else Color.argb(120, 255, 255, 255)
            paint.setShadowLayer(8f, 0f, 4f, Color.argb(80, 0, 0, 0))
            canvas.drawRoundRect(rect, 16f, 16f, paint)

            // Текст
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            textPaint.color = Color.BLACK
            textPaint.textSize = keyHeight * 0.35f
            textPaint.textAlign = Paint.Align.CENTER
            val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2
            canvas.drawText(key.label, rect.centerX(), textY, textPaint)

            canvas.restore()
        }
    }

    private fun drawLiquidGlassBackground(canvas: Canvas) {
        // Здесь будет применяться шейдер LiquidGlass "Алмаз" (см. следующий файл)
        // Для простоты пока рисуем градиент, но в реальном проекте нужно использовать AGSL.
        val paint = Paint()
        paint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(Color.parseColor("#E0F7FA"), Color.parseColor("#B2EBF2"), Color.parseColor("#80DEEA")),
            null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                val key = findKeyAt(event.x, event.y)
                if (key != null) {
                    pressedKey = key
                    animatePress(true)
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                val key = pressedKey
                if (key != null) {
                    animatePress(false)
                    handleKeyAction(key)
                    pressedKey = null
                    invalidate()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                pressedKey = null
                animatePress(false)
                invalidate()
            }
        }
        return true
    }

    private fun animatePress(pressed: Boolean) {
        pressAnim?.cancel()
        val target = if (pressed) 0.92f else 1f
        pressAnim = SpringAnimation(this, "pressScale", target).apply {
            spring = SpringForce(target).apply {
                dampingRatio = if (pressed) 0.6f else 0.8f
                stiffness = if (pressed) 1500f else 800f
            }
            start()
        }
    }

    // Свойство для анимации
    var pressScaleValue: Float = 1f
        set(value) {
            field = value
            pressScale = value
            invalidate()
        }

    private fun findKeyAt(x: Float, y: Float): Key? {
        val keyHeight = height / 4f
        val row = (y / keyHeight).toInt()
        val rowKeys = keys.filter { it.row == row }
        val rowWidth = rowKeys.sumOf { it.width.toDouble() }.toFloat()
        var currentX = 0f
        for (key in rowKeys) {
            val keyWidth = (width.toFloat() / rowWidth) * key.width
            if (x >= currentX && x <= currentX + keyWidth) return key
            currentX += keyWidth
        }
        return null
    }

    private fun handleKeyAction(key: Key) {
        when (key.action) {
            is KeyAction.Text -> listener?.onKey(key.label)
            is KeyAction.Delete -> listener?.onDelete()
            is KeyAction.Enter -> listener?.onEnter()
            is KeyAction.SwitchLang -> {
                currentLayout = if (currentLayout == Layout.EN) Layout.RU else Layout.EN
                buildLayout(currentLayout)
                invalidate()
            }
            is KeyAction.Shift -> { /* Реализуйте переключение регистра */ }
        }
    }
}
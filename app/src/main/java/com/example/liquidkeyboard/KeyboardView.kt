package com.example.liquidkeyboard

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import androidx.dynamicanimation.animation.FloatPropertyCompat
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

class KeyboardView(context: Context) : View(context) {

    interface KeyboardListener {
        fun onKey(text: String)
        fun onDelete()
        fun onEnter()
    }

    private var listener: KeyboardListener? = null
    private var currentLayout = Layout.EN
    private var isShift = false
    private val keys = mutableListOf<Key>()
    private var pressedKey: Key? = null
    var pressScale = 1f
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
        object Space : KeyAction()
        object Delete : KeyAction()
        object Enter : KeyAction()
        object Shift : KeyAction()
        object SwitchLang : KeyAction()
        object None : KeyAction()
    }

    private val scaleProperty = object : FloatPropertyCompat<KeyboardView>("pressScale") {
        override fun getValue(view: KeyboardView): Float = view.pressScale
        override fun setValue(view: KeyboardView, value: Float) {
            view.pressScale = value
            view.invalidate()
        }
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        buildLayout(Layout.EN)
    }

    fun setKeyboardListener(l: KeyboardListener) {
        listener = l
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (230 * resources.displayMetrics.density).toInt()
        setMeasuredDimension(w, h)
    }

    private fun buildLayout(layout: Layout) {
        keys.clear()
        val rows = when (layout) {
            Layout.EN -> listOf(
                listOf("q","w","e","r","t","y","u","i","o","p"),
                listOf("a","s","d","f","g","h","j","k","l"),
                listOf("⇧","z","x","c","v","b","n","m","⌫"),
                listOf("123","🌐","space","⏎")
            )
            Layout.RU -> listOf(
                listOf("й","ц","у","к","е","н","г","ш","щ","з"),
                listOf("ф","ы","в","а","п","р","о","л","д"),
                listOf("⇧","я","ч","с","м","и","т","ь","⌫"),
                listOf("123","🌐","space","⏎")
            )
        }

        rows.forEachIndexed { r, row ->
            row.forEachIndexed { c, label ->
                val action = when (label) {
                    "space" -> KeyAction.Space
                    "⇧" -> KeyAction.Shift
                    "⌫" -> KeyAction.Delete
                    "⏎" -> KeyAction.Enter
                    "🌐" -> KeyAction.SwitchLang
                    "123" -> KeyAction.None
                    else -> KeyAction.Text
                }
                val width = when (label) {
                    "space" -> 3f
                    "⇧", "⌫", "⏎", "🌐", "123" -> 1.5f
                    else -> 1f
                }
                keys.add(Key(label, r, c, width, action))
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawLiquidGlassDiamondBackground(canvas)

        val keyHeight = height / 4f
        val totalWidth = width.toFloat()
        val rowWidths = keys.groupBy { it.row }
            .mapValues { (_, list) -> list.sumOf { it.width.toDouble() }.toFloat() }

        keys.forEach { key ->
            val rowWidth = rowWidths[key.row] ?: 1f
            val keyWidth = (totalWidth / rowWidth) * key.width
            val x = keys.filter { it.row == key.row && it.col < key.col }
                .sumOf { ((totalWidth / rowWidth) * it.width).toDouble() }.toFloat()
            val y = key.row * keyHeight

            val rect = RectF(x + 4f, y + 4f, x + keyWidth - 4f, y + keyHeight - 4f)
            val isPressed = pressedKey == key
            val scale = if (isPressed) pressScale else 1f

            canvas.save()
            canvas.scale(scale, scale, rect.centerX(), rect.centerY())

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = if (isPressed) {
                Color.argb(210, 255, 255, 255)
            } else {
                Color.argb(125, 255, 255, 255)
            }
            paint.setShadowLayer(8f, 0f, 4f, Color.argb(80, 0, 0, 0))
            canvas.drawRoundRect(rect, 18f, 18f, paint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D2B45")
                textSize = keyHeight * 0.34f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2
            val label = if (key.action is KeyAction.Text && isShift) {
                key.label.uppercase()
            } else if (key.action is KeyAction.Shift && isShift) {
                "⇩"
            } else {
                key.label
            }
            canvas.drawText(label, rect.centerX(), textY, textPaint)
            canvas.restore()
        }
    }

    private fun drawLiquidGlassDiamondBackground(canvas: Canvas) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#D8F3FF"),
                    Color.parseColor("#9AD8F8"),
                    Color.parseColor("#6EC6FF"),
                    Color.parseColor("#B3E5FC")
                ),
                floatArrayOf(0f, 0.35f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val facetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(85, 255, 255, 255)
        }
        val p1 = Path().apply {
            moveTo(0f, 0f)
            lineTo(width.toFloat(), height * 0.45f)
            lineTo(width * 0.35f, height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        val p2 = Path().apply {
            moveTo(width.toFloat(), 0f)
            lineTo(width * 0.55f, height.toFloat())
            lineTo(width.toFloat(), height * 0.65f)
            close()
        }
        canvas.drawPath(p1, facetPaint)
        canvas.drawPath(p2, facetPaint)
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
                    handleKeyAction(key)
                }
                pressedKey = null
                animatePress(false)
                invalidate()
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
        val target = if (pressed) 0.90f else 1f
        pressAnim = SpringAnimation(this, scaleProperty, target).apply {
            spring = SpringForce(target).apply {
                dampingRatio = if (pressed) 0.55f else 0.8f
                stiffness = if (pressed) 1500f else 800f
            }
            start()
        }
    }

    private fun findKeyAt(x: Float, y: Float): Key? {
        val keyHeight = height / 4f
        val row = (y / keyHeight).toInt()
        if (row !in 0..3) return null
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
            is KeyAction.Text -> {
                val text = if (isShift) key.label.uppercase() else key.label
                listener?.onKey(text)
                if (isShift) {
                    isShift = false
                    invalidate()
                }
            }
            is KeyAction.Space -> listener?.onKey(" ")
            is KeyAction.Delete -> listener?.onDelete()
            is KeyAction.Enter -> listener?.onEnter()
            is KeyAction.SwitchLang -> {
                currentLayout = if (currentLayout == Layout.EN) Layout.RU else Layout.EN
                buildLayout(currentLayout)
                invalidate()
            }
            is KeyAction.Shift -> {
                isShift = !isShift
                invalidate()
            }
            is KeyAction.None -> {}
        }
    }
}
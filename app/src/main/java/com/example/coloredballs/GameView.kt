package com.example.coloredballs

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import kotlin.math.hypot
import kotlin.random.Random

class Circle(var x: Float, var y: Float, val radius: Float, val color: Int)

class GameView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density

    private val palette = listOf(
        Color.parseColor("#E53935"),
        Color.parseColor("#FB8C00"),
        Color.parseColor("#FDD835"),
        Color.parseColor("#43A047"),
        Color.parseColor("#1E88E5"),
        Color.parseColor("#8E24AA")
    )
    private val bgColor = Color.parseColor("#F2F2F2")
    private val outlineColor = Color.parseColor("#333333")

    private val circles = mutableListOf<Circle>()
    private val targets = mutableListOf<Int>()
    private val pocket = RectF()
    private val radius = 26 * d

    private var dragged: Circle? = null
    private var dx = 0f; private var dy = 0f
    private var startX = 0f; private var startY = 0f
    private var gameOver = false

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3 * d
        color = outlineColor
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = outlineColor
        textAlign = Paint.Align.CENTER
    }

    init {
        fitsSystemWindows = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) newGame()
    }

    private fun newGame() {
        gameOver = false
        dragged = null
        circles.clear()
        targets.clear()

        val pocketW = 160 * d
        val pocketH = 72 * d
        val pocketBottom = height - paddingBottom - 24 * d
        pocket.set(
            (width - pocketW) / 2f, pocketBottom - pocketH,
            (width + pocketW) / 2f, pocketBottom
        )

        val left = paddingLeft + radius
        val right = width - paddingRight - radius
        val top = paddingTop + 72 * d + radius
        val bottom = (pocket.top - 24 * d - radius).coerceAtLeast(top + 1)

        for (color in palette) {
            var x = 0f
            var y = 0f
            var tries = 0
            do {
                x = Random.nextFloat() * (right - left) + left
                y = Random.nextFloat() * (bottom - top) + top
                tries++
            } while (tries < 100 && circles.any { hypot(it.x - x, it.y - y) < 2 * radius + 8 * d })
            circles.add(Circle(x, y, radius, color))
        }
        targets.addAll(palette.shuffled())
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(bgColor)
        val cx = width / 2f

        textPaint.textSize = 15 * d
        canvas.drawText("Перетащите кружок в прямоугольник того же цвета", cx, paddingTop + 32 * d, textPaint)
        canvas.drawText("Осталось кружков: ${circles.size}", cx, paddingTop + 56 * d, textPaint)

        if (!gameOver && targets.isNotEmpty()) {
            fill.color = targets.first()
            canvas.drawRect(pocket, fill)
            canvas.drawRect(pocket, stroke)
        }

        for (c in circles) {
            fill.color = c.color
            canvas.drawCircle(c.x, c.y, c.radius, fill)
            canvas.drawCircle(c.x, c.y, c.radius, stroke)
        }

        if (gameOver) {
            textPaint.textSize = 32 * d
            canvas.drawText("Игра окончена!", cx, height / 2f, textPaint)
            textPaint.textSize = 16 * d
            canvas.drawText("Нажмите на экран, чтобы сыграть снова", cx, height / 2f + 40 * d, textPaint)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (gameOver) {
                    newGame()
                    invalidate()
                    return true
                }
                val hit = circles.lastOrNull { hypot(e.x - it.x, e.y - it.y) <= it.radius }
                if (hit != null) {
                    dragged = hit
                    dx = hit.x - e.x
                    dy = hit.y - e.y
                    startX = hit.x
                    startY = hit.y
                    circles.remove(hit)
                    circles.add(hit)
                    invalidate()
                }
            }

            MotionEvent.ACTION_MOVE -> {
                dragged?.let { c ->
                    val minX = paddingLeft + c.radius
                    val maxX = width - paddingRight - c.radius
                    val minY = paddingTop + c.radius
                    val maxY = height - paddingBottom - c.radius
                    c.x = (e.x + dx).coerceIn(minX, maxX)
                    c.y = (e.y + dy).coerceIn(minY, maxY)
                    invalidate()
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragged?.let { drop(it) }
                dragged = null
                invalidate()
            }
        }
        return true
    }

    private fun drop(c: Circle) {
        if (!pocket.contains(c.x, c.y)) return

        if (c.color == targets.first()) {
            circles.remove(c)
            targets.removeAt(0)
            if (circles.isEmpty()) {
                gameOver = true
                Toast.makeText(context, "Игра окончена!", Toast.LENGTH_LONG).show()
            }
        } else {
            c.x = startX
            c.y = startY
        }
    }
}
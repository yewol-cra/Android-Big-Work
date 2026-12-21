package com.example.androidmajorassignment.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.example.androidmajorassignment.R
import com.example.androidmajorassignment.game.Cell
import com.example.androidmajorassignment.game.Direction
import com.example.androidmajorassignment.game.Levels
import com.example.androidmajorassignment.game.SnakeGame
import kotlin.math.abs
import kotlin.math.min

/**
 * 像素风棋盘自绘 View。
 * 只读取 [SnakeGame] 的状态进行绘制，并通过 [onSwipe] 把滑动手势回调给 Activity，
 * 不包含任何游戏规则。
 */
class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /** 当前要绘制的游戏对象 */
    var game: SnakeGame? = null
        set(value) {
            field = value
            invalidate()
        }

    /** 滑动方向回调 */
    var onSwipe: ((Direction) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val fillPaint = Paint()
    private val linePaint = Paint()
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val colorBoard = context.getColor(R.color.game_board)
    private val colorGrid = context.getColor(R.color.grid_line)
    private val colorFrame = context.getColor(R.color.pixel_green_dark)
    private val colorSnakeBody = context.getColor(R.color.snake_body)
    private val colorSnakeHead = context.getColor(R.color.snake_head)
    private val colorFood = context.getColor(R.color.pixel_red)
    private val colorBlock = context.getColor(R.color.pixel_gray)
    private val colorEye = context.getColor(R.color.bg_dark)

    private var downX = 0f
    private var downY = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val snakeGame = game ?: return

        val pad = 6f * density
        val cell = min(
            (width - pad * 2) / Levels.COLS,
            (height - pad * 2) / Levels.ROWS
        )
        if (cell <= 0f) return

        val boardWidth = cell * Levels.COLS
        val boardHeight = cell * Levels.ROWS
        val left = (width - boardWidth) / 2f
        val top = (height - boardHeight) / 2f

        // 棋盘底板
        fillPaint.color = colorBoard
        canvas.drawRect(left, top, left + boardWidth, top + boardHeight, fillPaint)

        // 网格线
        linePaint.color = colorGrid
        linePaint.strokeWidth = 1f
        for (i in 0..Levels.COLS) {
            val x = left + i * cell
            canvas.drawLine(x, top, x, top + boardHeight, linePaint)
        }
        for (i in 0..Levels.ROWS) {
            val y = top + i * cell
            canvas.drawLine(left, y, left + boardWidth, y, linePaint)
        }

        // 外边框
        strokePaint.color = colorFrame
        strokePaint.strokeWidth = 3f * density
        canvas.drawRect(left, top, left + boardWidth, top + boardHeight, strokePaint)

        // 障碍块
        snakeGame.config.blocked.forEach { block ->
            drawCellRect(canvas, block, left, top, cell, 0.06f, colorBlock)
        }

        // 食物
        if (snakeGame.food.x >= 0) drawFood(canvas, snakeGame, left, top, cell)

        // 蛇身
        snakeGame.body.forEachIndexed { index, bodyCell ->
            val isHead = index == 0
            drawCellRect(
                canvas, bodyCell, left, top, cell, 0.1f,
                if (isHead) colorSnakeHead else colorSnakeBody
            )
            if (isHead) drawEyes(canvas, bodyCell, snakeGame.direction, left, top, cell)
        }
    }

    /** 绘制一个带有内缩比例的像素方块 */
    private fun drawCellRect(
        canvas: Canvas,
        cell: Cell,
        left: Float,
        top: Float,
        size: Float,
        insetRatio: Float,
        color: Int
    ) {
        val inset = size * insetRatio
        fillPaint.color = color
        canvas.drawRect(
            left + cell.x * size + inset,
            top + cell.y * size + inset,
            left + (cell.x + 1) * size - inset,
            top + (cell.y + 1) * size - inset,
            fillPaint
        )
    }

    /** 食物：红色方块 + 绿色果梗 + 高光像素 */
    private fun drawFood(canvas: Canvas, snakeGame: SnakeGame, left: Float, top: Float, size: Float) {
        val food = snakeGame.food
        drawCellRect(canvas, food, left, top, size, 0.18f, colorFood)
        fillPaint.color = colorSnakeBody
        val stem = size * 0.12f
        canvas.drawRect(
            left + (food.x + 0.62f) * size,
            top + (food.y + 0.12f) * size,
            left + (food.x + 0.62f) * size + stem,
            top + (food.y + 0.12f) * size + stem,
            fillPaint
        )
        fillPaint.color = colorSnakeHead
        val glint = size * 0.1f
        canvas.drawRect(
            left + (food.x + 0.26f) * size,
            top + (food.y + 0.28f) * size,
            left + (food.x + 0.26f) * size + glint,
            top + (food.y + 0.28f) * size + glint,
            fillPaint
        )
    }

    /** 蛇头眼睛：沿前进方向前移，两只眼在垂直方向分开 */
    private fun drawEyes(
        canvas: Canvas,
        head: Cell,
        direction: Direction,
        left: Float,
        top: Float,
        size: Float
    ) {
        val centerX = left + (head.x + 0.5f) * size
        val centerY = top + (head.y + 0.5f) * size
        val forward = 0.2f * size
        val sideways = 0.18f * size
        val eyeSize = size * 0.16f
        val sideX = -direction.dy.toFloat()
        val sideY = direction.dx.toFloat()

        fillPaint.color = colorEye
        for (sign in intArrayOf(1, -1)) {
            val eyeCenterX = centerX + direction.dx * forward + sideX * sideways * sign
            val eyeCenterY = centerY + direction.dy * forward + sideY * sideways * sign
            canvas.drawRect(
                eyeCenterX - eyeSize / 2f, eyeCenterY - eyeSize / 2f,
                eyeCenterX + eyeSize / 2f, eyeCenterY + eyeSize / 2f,
                fillPaint
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                return true
            }

            MotionEvent.ACTION_UP -> {
                val dx = event.x - downX
                val dy = event.y - downY
                if (abs(dx) < touchSlop && abs(dy) < touchSlop) {
                    performClick()
                } else {
                    val direction = if (abs(dx) > abs(dy)) {
                        if (dx > 0) Direction.RIGHT else Direction.LEFT
                    } else {
                        if (dy > 0) Direction.DOWN else Direction.UP
                    }
                    onSwipe?.invoke(direction)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}

package com.example.androidmajorassignment.game

import com.example.androidmajorassignment.data.SaveData

/**
 * 贪吃蛇核心规则类（纯 Kotlin，不依赖 Android 组件，便于单独测试）。
 * 只负责棋盘状态与单步推进，不关心绘制和计时。
 */
class SnakeGame(val config: LevelConfig) {

    /** 蛇身队列，下标 0 为蛇头 */
    private val cells = ArrayDeque<Cell>()

    /** 对外只读的蛇身快照 */
    val body: List<Cell> get() = cells.toList()

    var direction: Direction = Direction.RIGHT
        private set
    private var nextDirection: Direction = Direction.RIGHT

    var food: Cell = Cell(0, 0)
        private set

    var score: Int = 0
        private set

    var eaten: Int = 0
        private set

    var state: GameState = GameState.READY
        private set

    init {
        reset()
    }

    /** 重置为初始状态：三节蛇位于棋盘中央，朝右，分数清零 */
    fun reset() {
        cells.clear()
        val startX = Levels.COLS / 2
        val startY = Levels.ROWS / 2
        for (i in 0 until Levels.INITIAL_LENGTH) {
            cells.addLast(Cell(startX - i, startY))
        }
        direction = Direction.RIGHT
        nextDirection = Direction.RIGHT
        score = 0
        eaten = 0
        state = GameState.READY
        placeFood()
    }

    /** 读档：校验存档数据合法后恢复蛇身、食物、分数与已吃数量 */
    fun restore(save: SaveData): Boolean {
        if (save.level != config.level || save.body.isEmpty()) return false
        if (save.body.any { it in config.blocked || !inBounds(it) }) return false
        if (save.food in config.blocked || !inBounds(save.food)) return false

        cells.clear()
        cells.addAll(save.body)
        food = save.food
        direction = save.direction
        nextDirection = save.direction
        score = save.score
        eaten = save.eaten
        state = GameState.READY
        return true
    }

    /** 开始（或从暂停恢复）游戏 */
    fun start() {
        if (state == GameState.READY || state == GameState.PAUSED) state = GameState.RUNNING
    }

    /** 暂停游戏 */
    fun pause() {
        if (state == GameState.RUNNING) state = GameState.PAUSED
    }

    /** 转向，禁止 180 度掉头 */
    fun turn(target: Direction) {
        if (!target.isOpposite(direction)) nextDirection = target
    }

    /** 按当前方向前进一格，返回本步结果 */
    fun step(): StepResult {
        if (state != GameState.RUNNING) return StepResult.IDLE

        direction = nextDirection
        val head = cells.first()
        val next = Cell(head.x + direction.dx, head.y + direction.dy)

        if (!inBounds(next)) return lose(StepResult.HIT_WALL)
        if (next in config.blocked) return lose(StepResult.HIT_BLOCK)

        val growing = next == food
        // 不吃食物时尾巴会移开，因此尾格不算碰撞
        val bodyToCheck = if (growing) cells.toList() else cells.dropLast(1)
        if (next in bodyToCheck) return lose(StepResult.HIT_SELF)

        cells.addFirst(next)
        if (!growing) {
            cells.removeLast()
            return StepResult.MOVED
        }

        score += config.pointsPerFood
        eaten++
        if (eaten >= config.targetFood) {
            state = GameState.WON
            return StepResult.WON
        }
        placeFood()
        return StepResult.ATE
    }

    private fun lose(result: StepResult): StepResult {
        state = GameState.LOST
        return result
    }

    private fun inBounds(cell: Cell): Boolean =
        cell.x in 0 until Levels.COLS && cell.y in 0 until Levels.ROWS

    /** 在所有空闲格中随机放置食物 */
    private fun placeFood() {
        val free = ArrayList<Cell>()
        for (y in 0 until Levels.ROWS) {
            for (x in 0 until Levels.COLS) {
                val cell = Cell(x, y)
                if (cell !in config.blocked && cell !in cells) free.add(cell)
            }
        }
        food = if (free.isEmpty()) Cell(-1, -1) else free.random()
    }
}

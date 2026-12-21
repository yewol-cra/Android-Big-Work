package com.example.androidmajorassignment.game

/**
 * 单个关卡的配置数据。
 *
 * @param level        关卡序号（从 1 开始）
 * @param name         关卡名，用于界面展示
 * @param tickMs       每移动一格的间隔毫秒数，越小速度越快
 * @param targetFood   通关需要吃到的食物数量
 * @param pointsPerFood 每个食物对应的分数
 * @param blocked      障碍格集合，level 1 为空
 */
data class LevelConfig(
    val level: Int,
    val name: String,
    val tickMs: Long,
    val targetFood: Int,
    val pointsPerFood: Int,
    val blocked: Set<Cell> = emptySet()
)

/** 棋盘尺寸与三个关卡的静态配置 */
object Levels {

    /** 棋盘列数（横向格数） */
    const val COLS = 18

    /** 棋盘行数（纵向格数） */
    const val ROWS = 22

    /** 蛇的初始长度 */
    const val INITIAL_LENGTH = 3

    private val level1 = LevelConfig(1, "草原", 320L, targetFood = 5, pointsPerFood = 10)
    private val level2 = LevelConfig(
        level = 2, name = "石阵", tickMs = 230L,
        targetFood = 8, pointsPerFood = 15, blocked = blocksOfLevel2()
    )
    private val level3 = LevelConfig(
        level = 3, name = "霓虹", tickMs = 150L,
        targetFood = 10, pointsPerFood = 20, blocked = blocksOfLevel3()
    )

    /** 全部关卡，下标 0 对应第 1 关 */
    val all: List<LevelConfig> = listOf(level1, level2, level3)

    /** 关卡总数 */
    val count: Int get() = all.size

    /** 按关卡号取配置，越界时取最近的关卡 */
    fun byLevel(level: Int): LevelConfig = all[(level - 1).coerceIn(0, all.lastIndex)]

    /** 第 2 关：两道留缺口的横墙 */
    private fun blocksOfLevel2(): Set<Cell> = buildSet {
        for (x in 1 until COLS - 1) {
            if (x !in 4..6) add(Cell(x, 7))
            if (x !in 11..13) add(Cell(x, 14))
        }
    }

    /** 第 3 关：两纵两横的墙体迷宫 + 四角方块 */
    private fun blocksOfLevel3(): Set<Cell> = buildSet {
        for (y in 2 until ROWS - 2) {
            if (y !in 9..11) add(Cell(5, y))
            if (y !in 12..14) add(Cell(12, y))
        }
        for (x in 3 until COLS - 3) {
            if (x !in 7..9) add(Cell(x, 5))
            if (x !in 9..11) add(Cell(x, 17))
        }
        for (dx in 0..1) for (dy in 0..1) {
            add(Cell(2 + dx, 2 + dy))
            add(Cell(COLS - 3 + dx, 2 + dy))
            add(Cell(2 + dx, ROWS - 3 + dy))
            add(Cell(COLS - 3 + dx, ROWS - 3 + dy))
        }
    }
}

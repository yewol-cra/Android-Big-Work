package com.example.androidmajorassignment.game

/** 棋盘网格坐标（x 为列，y 为行，左上角为原点） */
data class Cell(val x: Int, val y: Int)

/** 四个移动方向及其对应的坐标偏移 */
enum class Direction(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    /** 判断是否为反方向，用于禁止 180 度掉头 */
    fun isOpposite(other: Direction): Boolean = dx + other.dx == 0 && dy + other.dy == 0
}

/** 单步推进结果，Activity 根据它决定刷新界面还是结束游戏 */
enum class StepResult {
    IDLE,
    MOVED,
    ATE,
    HIT_WALL,
    HIT_BLOCK,
    HIT_SELF,
    WON
}

/** 游戏状态 */
enum class GameState {
    READY,
    RUNNING,
    PAUSED,
    WON,
    LOST
}

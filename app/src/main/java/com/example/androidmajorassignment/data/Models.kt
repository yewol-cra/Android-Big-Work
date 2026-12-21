package com.example.androidmajorassignment.data

import com.example.androidmajorassignment.game.Cell
import com.example.androidmajorassignment.game.Direction

/** 玩家数据：最高分与已解锁的最高关卡（单机单人，主键固定为 1） */
data class UserData(
    val bestScore: Int,
    val unlockedLevel: Int
)

/** 单关存档：蛇身、食物、方向、分数与已吃食物数量 */
data class SaveData(
    val level: Int,
    val score: Int,
    val eaten: Int,
    val body: List<Cell>,
    val food: Cell,
    val direction: Direction,
    val updatedAt: Long
)

/** 一局结束后的战绩记录 */
data class RecordItem(
    val id: Long,
    val level: Int,
    val score: Int,
    val win: Boolean,
    val durationSec: Int,
    val createdAt: Long
)

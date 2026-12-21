package com.example.androidmajorassignment.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.androidmajorassignment.game.Cell
import com.example.androidmajorassignment.game.Direction

/**
 * 数据访问层：封装所有 SQL 操作，Activity 只调用这里的方法，
 * 不直接接触 Cursor 与 SQL 语句。
 */
class GameRepository(context: Context) {

    private val helper = GameDbHelper(context.applicationContext)
    private val db: SQLiteDatabase get() = helper.writableDatabase

    // ---------------- 玩家数据 ----------------

    /** 读取玩家数据，表为空时返回默认值（0 分、仅解锁第 1 关） */
    fun loadUser(): UserData {
        db.query("t_user", arrayOf("best_score", "unlocked_level"), "_id=1", null, null, null, null)
            .use { cursor ->
                return if (cursor.moveToFirst()) {
                    UserData(cursor.getInt(0), cursor.getInt(1))
                } else {
                    UserData(0, 1)
                }
            }
    }

    /** 更新最高分与解锁进度，只增不减 */
    fun updateUser(bestScore: Int? = null, unlockedLevel: Int? = null) {
        val current = loadUser()
        val values = ContentValues().apply {
            put("best_score", maxOf(current.bestScore, bestScore ?: current.bestScore))
            put("unlocked_level", maxOf(current.unlockedLevel, unlockedLevel ?: current.unlockedLevel))
            put("updated_at", System.currentTimeMillis())
        }
        db.update("t_user", values, "_id=1", null)
    }

    // ---------------- 关卡存档 ----------------

    /** 写入（覆盖）某一关的存档 */
    fun saveSnapshot(save: SaveData) {
        val values = ContentValues().apply {
            put("level", save.level)
            put("score", save.score)
            put("eaten", save.eaten)
            put("body", encodeBody(save.body))
            put("food_x", save.food.x)
            put("food_y", save.food.y)
            put("direction", save.direction.ordinal)
            put("updated_at", save.updatedAt)
        }
        db.insertWithOnConflict("t_save", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** 读取指定关卡的存档 */
    fun loadSave(level: Int): SaveData? {
        db.query("t_save", null, "level=?", arrayOf(level.toString()), null, null, null)
            .use { cursor ->
                return if (cursor.moveToFirst()) cursor.toSaveData() else null
            }
    }

    /** 读取最近一次存档，用于主菜单的“继续游戏” */
    fun loadLatestSave(): SaveData? {
        db.query("t_save", null, null, null, null, null, "updated_at DESC", "1")
            .use { cursor ->
                return if (cursor.moveToFirst()) cursor.toSaveData() else null
            }
    }

    /** 删除某一关的存档（通关、失败或重新开始时调用） */
    fun deleteSave(level: Int) {
        db.delete("t_save", "level=?", arrayOf(level.toString()))
    }

    // ---------------- 历史战绩 ----------------

    /** 插入一条战绩记录 */
    fun addRecord(level: Int, score: Int, win: Boolean, durationSec: Int) {
        val values = ContentValues().apply {
            put("level", level)
            put("score", score)
            put("win", if (win) 1 else 0)
            put("duration", durationSec)
            put("created_at", System.currentTimeMillis())
        }
        db.insert("t_record", null, values)
    }

    /** 按时间倒序读取最近若干条战绩 */
    fun loadRecords(limit: Int = 50): List<RecordItem> {
        val result = ArrayList<RecordItem>()
        db.query(
            "t_record", null, null, null, null, null,
            "created_at DESC, _id DESC", limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    RecordItem(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow("_id")),
                        level = cursor.getInt(cursor.getColumnIndexOrThrow("level")),
                        score = cursor.getInt(cursor.getColumnIndexOrThrow("score")),
                        win = cursor.getInt(cursor.getColumnIndexOrThrow("win")) == 1,
                        durationSec = cursor.getInt(cursor.getColumnIndexOrThrow("duration")),
                        createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return result
    }

    // ---------------- 工具方法 ----------------

    /** 蛇身序列化为 "x,y;x,y;..."，避免为每个格子建一张表 */
    private fun encodeBody(body: List<Cell>): String =
        body.joinToString(";") { "${it.x},${it.y}" }

    /** 解析蛇身字符串，格式错误时返回 null */
    private fun decodeBody(text: String): List<Cell>? = runCatching {
        text.split(";")
            .filter { it.isNotBlank() }
            .map { part ->
                val pair = part.split(",")
                Cell(pair[0].toInt(), pair[1].toInt())
            }
    }.getOrNull()

    /** Cursor 行转 SaveData */
    private fun Cursor.toSaveData(): SaveData? {
        val level = getInt(getColumnIndexOrThrow("level"))
        val body = decodeBody(getString(getColumnIndexOrThrow("body"))) ?: return null
        val directionIndex = getInt(getColumnIndexOrThrow("direction"))
        return SaveData(
            level = level,
            score = getInt(getColumnIndexOrThrow("score")),
            eaten = getInt(getColumnIndexOrThrow("eaten")),
            body = body,
            food = Cell(
                getInt(getColumnIndexOrThrow("food_x")),
                getInt(getColumnIndexOrThrow("food_y"))
            ),
            direction = Direction.entries.getOrElse(directionIndex) { Direction.RIGHT },
            updatedAt = getLong(getColumnIndexOrThrow("updated_at"))
        )
    }
}

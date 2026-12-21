package com.example.androidmajorassignment.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * 数据库帮助类：负责建库、建表与版本升级。
 *
 * 共三张表：
 * - t_user   玩家数据（最高分、已解锁关卡）
 * - t_save   关卡存档（每关最多一条，主键为关卡号）
 * - t_record 历史战绩（每局结束时插入一条）
 */
class GameDbHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE t_user (
                _id INTEGER PRIMARY KEY,
                best_score INTEGER NOT NULL DEFAULT 0,
                unlocked_level INTEGER NOT NULL DEFAULT 1,
                updated_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE t_save (
                level INTEGER PRIMARY KEY,
                score INTEGER NOT NULL,
                eaten INTEGER NOT NULL,
                body TEXT NOT NULL,
                food_x INTEGER NOT NULL,
                food_y INTEGER NOT NULL,
                direction INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE t_record (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                level INTEGER NOT NULL,
                score INTEGER NOT NULL,
                win INTEGER NOT NULL,
                duration INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        // 初始化唯一一条玩家数据，默认只解锁第 1 关
        db.execSQL(
            "INSERT INTO t_user (_id, best_score, unlocked_level, updated_at) VALUES (1, 0, 1, 0)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 课程作业阶段数据可丢弃，版本升级时直接重建
        db.execSQL("DROP TABLE IF EXISTS t_user")
        db.execSQL("DROP TABLE IF EXISTS t_save")
        db.execSQL("DROP TABLE IF EXISTS t_record")
        onCreate(db)
    }

    companion object {
        private const val DB_NAME = "pixel_snake.db"
        private const val DB_VERSION = 1
    }
}

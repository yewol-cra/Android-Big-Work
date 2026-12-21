package com.example.androidmajorassignment

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.androidmajorassignment.data.GameRepository
import com.example.androidmajorassignment.game.Levels

/**
 * 主菜单：展示最高分与关卡解锁状态，负责进入游戏或战绩页。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var repo: GameRepository
    private lateinit var bestText: TextView
    private lateinit var continueButton: Button
    private lateinit var levelButtons: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = GameRepository(this)
        bestText = findViewById(R.id.tv_best)
        continueButton = findViewById(R.id.btn_continue)
        levelButtons = listOf(
            findViewById(R.id.btn_level_1),
            findViewById(R.id.btn_level_2),
            findViewById(R.id.btn_level_3)
        )

        levelButtons.forEachIndexed { index, button ->
            button.setOnClickListener { openLevel(index + 1) }
        }
        continueButton.setOnClickListener { continueLastGame() }
        findViewById<Button>(R.id.btn_record).setOnClickListener {
            startActivity(Intent(this, RecordActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    /** 根据数据库中的玩家数据刷新最高分、关卡按钮与继续游戏入口 */
    private fun refreshUi() {
        val user = repo.loadUser()
        bestText.text = getString(R.string.best_score, user.bestScore)

        levelButtons.forEachIndexed { index, button ->
            val level = Levels.byLevel(index + 1)
            val unlocked = level.level <= user.unlockedLevel
            button.isEnabled = unlocked
            button.text = if (unlocked) {
                getString(R.string.level_name_format, level.level, level.name)
            } else {
                getString(R.string.level_locked, level.level)
            }
        }

        val save = repo.loadLatestSave()
        if (save == null) {
            continueButton.visibility = View.GONE
        } else {
            continueButton.visibility = View.VISIBLE
            continueButton.text = getString(R.string.continue_format, save.level, save.score)
        }
    }

    /** 开始某一关的新游戏，同时清除该关旧存档 */
    private fun openLevel(level: Int) {
        val user = repo.loadUser()
        if (level > user.unlockedLevel) {
            Toast.makeText(this, R.string.toast_locked, Toast.LENGTH_SHORT).show()
            return
        }
        repo.deleteSave(level)
        startActivity(
            Intent(this, GameActivity::class.java)
                .putExtra(GameActivity.EXTRA_LEVEL, level)
                .putExtra(GameActivity.EXTRA_CONTINUE, false)
        )
    }

    /** 读取最近一条存档并进入对应关卡 */
    private fun continueLastGame() {
        val save = repo.loadLatestSave() ?: return
        startActivity(
            Intent(this, GameActivity::class.java)
                .putExtra(GameActivity.EXTRA_LEVEL, save.level)
                .putExtra(GameActivity.EXTRA_CONTINUE, true)
        )
    }
}

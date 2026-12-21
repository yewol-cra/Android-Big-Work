package com.example.androidmajorassignment

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.androidmajorassignment.data.GameRepository
import com.example.androidmajorassignment.data.SaveData
import com.example.androidmajorassignment.game.Direction
import com.example.androidmajorassignment.game.GameState
import com.example.androidmajorassignment.game.LevelConfig
import com.example.androidmajorassignment.game.Levels
import com.example.androidmajorassignment.game.SnakeGame
import com.example.androidmajorassignment.game.StepResult
import com.example.androidmajorassignment.view.GameView

/**
 * 游戏界面：负责计时驱动、输入处理、界面刷新以及存档 / 战绩的读写。
 * 具体的移动与碰撞规则由 [SnakeGame] 完成。
 */
class GameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LEVEL = "extra_level"
        const val EXTRA_CONTINUE = "extra_continue"
    }

    private lateinit var repo: GameRepository
    private lateinit var config: LevelConfig
    private lateinit var game: SnakeGame
    private lateinit var gameView: GameView
    private lateinit var levelText: TextView
    private lateinit var scoreText: TextView
    private lateinit var targetText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var elapsedMs = 0L
    private var runningSince = 0L
    private var resumedBefore = false
    private var pauseDialog: AlertDialog? = null

    /** 游戏主循环：每隔 tickMs 推进一步 */
    private val tickRunnable = object : Runnable {
        override fun run() {
            if (game.state != GameState.RUNNING) return
            handleStep(game.step())
            if (game.state == GameState.RUNNING) {
                handler.postDelayed(this, game.config.tickMs)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        config = Levels.byLevel(intent.getIntExtra(EXTRA_LEVEL, 1))
        repo = GameRepository(this)
        game = SnakeGame(config)

        gameView = findViewById(R.id.game_view)
        levelText = findViewById(R.id.tv_level)
        scoreText = findViewById(R.id.tv_score)
        targetText = findViewById(R.id.tv_target)

        gameView.game = game
        gameView.onSwipe = { direction -> turn(direction) }
        bindDirectionButtons()
        findViewById<Button>(R.id.btn_pause).setOnClickListener { pauseGame() }

        // 继续游戏时从数据库恢复存档，恢复失败则按新局处理
        val wantContinue = intent.getBooleanExtra(EXTRA_CONTINUE, false)
        val save = if (wantContinue) repo.loadSave(config.level) else null
        val restored = save != null && game.restore(save)

        updateHud()
        showStartDialog(restored)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                exitWithSave()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        // 从后台回到前台时弹出暂停框，避免蛇在用户看不到时继续移动
        if (resumedBefore && game.state == GameState.PAUSED) showPauseDialog()
        resumedBefore = true
    }

    override fun onPause() {
        super.onPause()
        if (game.state == GameState.RUNNING) {
            handler.removeCallbacks(tickRunnable)
            stopTimer()
            game.pause()
            saveSnapshot()
            updateHud()
        }
    }

    // ---------------- 输入处理 ----------------

    private fun bindDirectionButtons() {
        val mapping = mapOf(
            R.id.btn_up to Direction.UP,
            R.id.btn_down to Direction.DOWN,
            R.id.btn_left to Direction.LEFT,
            R.id.btn_right to Direction.RIGHT
        )
        mapping.forEach { (id, direction) ->
            findViewById<Button>(id).setOnClickListener { turn(direction) }
        }
    }

    private fun turn(direction: Direction) {
        if (game.state == GameState.RUNNING) game.turn(direction)
    }

    // ---------------- 游戏流程 ----------------

    private fun showStartDialog(restored: Boolean) {
        val builder = AlertDialog.Builder(this)
            .setTitle(getString(R.string.start_title, config.level, config.name))
            .setCancelable(false)
        if (restored) {
            builder
                .setMessage(getString(R.string.start_message_resume, game.score, config.targetFood))
                .setPositiveButton(R.string.action_resume) { _, _ -> startGame() }
                .setNeutralButton(R.string.action_restart) { _, _ -> restartGame() }
                .setNegativeButton(R.string.action_back_menu) { _, _ -> finish() }
        } else {
            builder
                .setMessage(
                    getString(
                        R.string.start_message,
                        config.targetFood, config.tickMs, config.pointsPerFood
                    )
                )
                .setPositiveButton(R.string.action_start) { _, _ -> startGame() }
                .setNegativeButton(R.string.action_back_menu) { _, _ -> finish() }
        }
        builder.show()
    }

    private fun startGame() {
        game.start()
        startTimer()
        updateHud()
        handler.removeCallbacks(tickRunnable)
        handler.postDelayed(tickRunnable, game.config.tickMs)
    }

    private fun restartGame() {
        handler.removeCallbacks(tickRunnable)
        repo.deleteSave(config.level)
        elapsedMs = 0L
        runningSince = 0L
        game.reset()
        updateHud()
        startGame()
    }

    private fun pauseGame() {
        if (game.state != GameState.RUNNING) return
        handler.removeCallbacks(tickRunnable)
        stopTimer()
        game.pause()
        saveSnapshot()
        updateHud()
        showPauseDialog()
    }

    private fun showPauseDialog() {
        if (pauseDialog?.isShowing == true) return
        pauseDialog = AlertDialog.Builder(this)
            .setTitle(R.string.pause_title)
            .setMessage(R.string.pause_message)
            .setCancelable(false)
            .setPositiveButton(R.string.action_resume) { _, _ -> resumeGame() }
            .setNeutralButton(R.string.action_restart) { _, _ -> restartGame() }
            .setNegativeButton(R.string.action_exit_save) { _, _ -> finish() }
            .show()
    }

    private fun resumeGame() {
        if (game.state != GameState.PAUSED) return
        game.start()
        startTimer()
        handler.postDelayed(tickRunnable, game.config.tickMs)
    }

    private fun handleStep(result: StepResult) {
        when (result) {
            StepResult.WON -> onWin()
            StepResult.HIT_WALL, StepResult.HIT_BLOCK, StepResult.HIT_SELF -> onLose()
            else -> updateHud()
        }
    }

    private fun onWin() {
        handler.removeCallbacks(tickRunnable)
        stopTimer()
        val seconds = durationSec()
        repo.addRecord(config.level, game.score, true, seconds)
        repo.deleteSave(config.level)

        val nextLevel = config.level + 1
        repo.updateUser(bestScore = game.score, unlockedLevel = minOf(nextLevel, Levels.count))
        updateHud()

        val builder = AlertDialog.Builder(this)
            .setTitle(R.string.win_title)
            .setCancelable(false)
        if (nextLevel <= Levels.count) {
            builder
                .setMessage(getString(R.string.win_message, game.score, seconds, nextLevel))
                .setPositiveButton(R.string.action_next_level) { _, _ ->
                    startActivity(
                        Intent(this, GameActivity::class.java)
                            .putExtra(EXTRA_LEVEL, nextLevel)
                            .putExtra(EXTRA_CONTINUE, false)
                    )
                    finish()
                }
                .setNegativeButton(R.string.action_back_menu) { _, _ -> finish() }
        } else {
            builder
                .setMessage(getString(R.string.win_message_last, game.score, seconds))
                .setPositiveButton(R.string.action_back_menu) { _, _ -> finish() }
        }
        builder.show()
    }

    private fun onLose() {
        handler.removeCallbacks(tickRunnable)
        stopTimer()
        val seconds = durationSec()
        repo.addRecord(config.level, game.score, false, seconds)
        repo.deleteSave(config.level)
        repo.updateUser(bestScore = game.score)
        updateHud()

        AlertDialog.Builder(this)
            .setTitle(R.string.lose_title)
            .setMessage(getString(R.string.lose_message, game.score))
            .setCancelable(false)
            .setPositiveButton(R.string.action_play_again) { _, _ -> restartGame() }
            .setNegativeButton(R.string.action_back_menu) { _, _ -> finish() }
            .show()
    }

    /** 返回键：处于进行中或暂停时先保存再退出 */
    private fun exitWithSave() {
        handler.removeCallbacks(tickRunnable)
        stopTimer()
        val needSave = game.state == GameState.RUNNING || game.state == GameState.PAUSED
        if (needSave) {
            game.pause()
            saveSnapshot()
            Toast.makeText(this, R.string.toast_saved, Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    // ---------------- 数据与界面 ----------------

    /** 把当前游戏状态写入 t_save 表 */
    private fun saveSnapshot() {
        if (game.state != GameState.RUNNING && game.state != GameState.PAUSED) return
        repo.saveSnapshot(
            SaveData(
                level = config.level,
                score = game.score,
                eaten = game.eaten,
                body = game.body,
                food = game.food,
                direction = game.direction,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private fun updateHud() {
        levelText.text = getString(R.string.hud_level, config.level, config.name)
        scoreText.text = getString(R.string.hud_score, game.score)
        targetText.text = getString(R.string.hud_target, game.eaten, config.targetFood)
        gameView.invalidate()
    }

    /** 每局有效游戏时长（暂停时间不计入） */
    private fun startTimer() {
        runningSince = SystemClock.elapsedRealtime()
    }

    private fun stopTimer() {
        if (runningSince > 0L) {
            elapsedMs += SystemClock.elapsedRealtime() - runningSince
            runningSince = 0L
        }
    }

    private fun durationSec(): Int = (elapsedMs / 1000L).toInt()
}

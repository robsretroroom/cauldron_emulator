package com.swordfish.lemuroid.app.mobile.feature.game

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.swordfish.lemuroid.app.flint.RunningGame

/**
 * The "game running" notification opens this invisible screen: it brings the task the game runs in to the front (the
 * library's task, or the task of a game started from Hearth) and closes. Only when Android doesn't know that task any
 * more does it open the game screen as before.
 */
class GameFrontActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val taskId = RunningGame.last(applicationContext)?.taskId ?: -1
        if (!RunningGame.bringToFront(this, taskId)) {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Intent>(EXTRA_GAME_INTENT)?.let {
                runCatching { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_GAME_INTENT = "game_intent"
    }
}

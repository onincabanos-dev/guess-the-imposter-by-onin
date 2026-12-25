package com.onin.imposter

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.onin.imposter.game.Game
import com.onin.imposter.ui.App

class MainActivity : ComponentActivity() {
    private val game: Game by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        game.load(assets.open("words.txt").bufferedReader().readText())
        setContent { App(game) }
    }
    override fun onStop() { game.shown = false; super.onStop() }
}

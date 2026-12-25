package com.onin.imposter.game

import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel

enum class Screen { SPLASH, MENU, PLAYERS, CATEGORIES, SETTINGS, REVEAL, DISCUSS, AFTER_DISCUSS, ROUND, FINAL }

class Game : ViewModel() {
    var screen by mutableStateOf(Screen.SPLASH)
    val names = mutableStateListOf<String>().apply { repeat(20) { add("PLAYER " + (it + 1)) } }
    var count by mutableIntStateOf(5)
    var imposterCount by mutableIntStateOf(1)
    var seconds by mutableIntStateOf(60)
    var rounds by mutableIntStateOf(3)
    var randomMode by mutableStateOf(true)
    val enabled = mutableStateListOf<String>()
    var db: Map<String, List<List<String>>> = emptyMap()
    var round = 1
    var category = ""
    var word = ""
    private var decoy = ""
    var imposters = setOf<Int>()
    val out = mutableStateListOf<Int>()
    val scores = mutableStateListOf<Int>()
    var turn by mutableIntStateOf(0)
    var shown by mutableStateOf(false)
    var deadline = 0L
    var impostersShown by mutableStateOf(false)
    var wordShown by mutableStateOf(false)
    private val times = IntArray(20)
    private var last = setOf<Int>()
    private val used = mutableSetOf<String>()
    private val pairs = mutableSetOf<String>()
    var winner = ""

    fun load(text: String) {
        if (db.isNotEmpty()) return
        db = text.lines().filter { ':' in it }.associate { line ->
            line.substringBefore(':') to line.substringAfter(':').split(';').map { it.split(',') }
        }
        enabled.addAll(db.keys)
    }
    val maxImposters get() = (count - 1) / 2
    fun namesValid() = names.take(count).map { it.trim().lowercase() }.let { n -> n.none { it.isEmpty() } && n.distinct().size == count }
    fun newMatch() { round = 1; scores.clear(); repeat(count) { scores.add(0) }; startRound() }

    fun startRound() {
        category = enabled.random()
        val groups = db.getValue(category)
        var open = groups.flatten().filter { (category + "/" + it) !in used }
        if (open.isEmpty()) { used.removeAll { it.startsWith(category + "/") }; open = groups.flatten().filter { it != word } }
        word = open.random()
        used.add(category + "/" + word)
        val related = groups.first { word in it } - word
        decoy = related.filter { (word + "/" + it) !in pairs }.ifEmpty { related }.random()
        pairs.add(word + "/" + decoy)
        val pool = (0 until count).toMutableList()
        imposters = List(imposterCount.coerceIn(1, maxImposters)) {
            val weights = pool.map { p -> 1.0 / (1 + times[p]) * if (p in last) 0.25 else 1.0 }
            var r = Math.random() * weights.sum()
            var i = 0
            while (i < pool.lastIndex && r >= weights[i]) { r -= weights[i]; i++ }
            pool.removeAt(i)
        }.toSet()
        imposters.forEach { times[it]++ }
        last = imposters
        out.clear(); turn = 0; shown = false; impostersShown = false; wordShown = false
        screen = Screen.REVEAL
    }
    fun secret(p: Int) = if (p in imposters) "IMPOSTER" to decoy else "NORMAL PLAYER" to word
    fun nextReveal() { shown = false; if (turn + 1 < count) turn++ else discuss() }
    fun discuss() { deadline = SystemClock.elapsedRealtime() + seconds * 1000L; screen = Screen.DISCUSS }
    fun endDiscussion() { screen = Screen.AFTER_DISCUSS }
    fun finish(team: String) {
        winner = team
        for (p in 0 until count) if ((p in imposters) == (team == "IMPOSTERS")) scores[p]++
        screen = Screen.ROUND
    }
    fun nextRound() { if (round < rounds) { round++; startRound() } else screen = Screen.FINAL }
}

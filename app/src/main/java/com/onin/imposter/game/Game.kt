package com.onin.imposter.game

import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel

enum class Screen { SPLASH, MENU, PLAYERS, CATEGORIES, SETTINGS, REVEAL, DISCUSS, VOTE, RESULT, GUESS, ROUND, FINAL }

class Game : ViewModel() {
    var screen by mutableStateOf(Screen.SPLASH)
    val names = mutableStateListOf<String>().apply { repeat(20) { add("PLAYER ${it + 1}") } }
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
    private val votes = mutableMapOf<Int, Int>()
    var tally = listOf<Pair<Int, Int>>()
    var accused: Int? = null
    private var ties = 0
    var winner = ""
    private val used = mutableSetOf<String>()
    private val pairs = mutableSetOf<String>()
    private val times = IntArray(20)
    private var last = setOf<Int>()

    fun load(text: String) {
        if (db.isNotEmpty()) return
        db = text.lines().filter { ':' in it }.associate { line ->
            line.substringBefore(':') to line.substringAfter(':').split(';').map { it.split(',') }
        }
        enabled.addAll(db.keys)
    }
    val maxImposters get() = (count - 1) / 2
    val active get() = (0 until count).filter { it !in out }
    fun namesValid() = names.take(count).map { it.trim().lowercase() }.let { n -> n.none { it.isEmpty() } && n.distinct().size == count }

    fun newMatch() { round = 1; scores.clear(); repeat(count) { scores.add(0) }; startRound() }

    fun startRound() {
        category = enabled.random()
        val groups = db.getValue(category)
        var open = groups.flatten().filter { "$category/$it" !in used }
        if (open.isEmpty()) { used.removeAll { it.startsWith("$category/") }; open = groups.flatten().filter { it != word } }
        word = open.random()
        used.add("$category/$word")
        val related = groups.first { word in it } - word
        decoy = related.filter { "$word/$it" !in pairs }.ifEmpty { related }.random()
        pairs.add("$word/$decoy")
        // Weighted draw: recent and frequent imposters are less likely, never impossible.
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
        out.clear(); turn = 0; shown = false; ties = 0; screen = Screen.REVEAL
    }
    fun secret(p: Int) = if (p in imposters) "IMPOSTER" to decoy else "NORMAL PLAYER" to word

    fun nextReveal() { shown = false; if (turn + 1 < count) turn++ else discuss() }
    fun discuss() { deadline = SystemClock.elapsedRealtime() + seconds * 1000L; screen = Screen.DISCUSS }
    fun startVote() { votes.clear(); turn = 0; shown = false; screen = Screen.VOTE }
    fun vote(target: Int) {
        val voter = active[turn]
        if (target == voter || voter in votes) return
        votes[voter] = target; shown = false
        if (turn + 1 < active.size) { turn++; return }
        tally = votes.values.groupingBy { it }.eachCount().toList().sortedByDescending { it.second }
        accused = tally.filter { it.second == tally[0].second }.singleOrNull()?.first
        if (accused == null) ties++ else ties = 0
        screen = Screen.RESULT
    }
    fun afterResult() {
        val a = accused
        if (a == null) { if (ties >= 3) finish("IMPOSTERS") else startVote(); return }
        out.add(a)
        if (a in imposters) screen = Screen.GUESS
        else if (active.count { it in imposters } * 2 >= active.size) finish("IMPOSTERS")
        else discuss()
    }
    fun guess(text: String) {
        when {
            matches(text, word) -> finish("IMPOSTERS")
            out.containsAll(imposters) -> finish("NORMAL PLAYERS")
            active.count { it in imposters } * 2 >= active.size -> finish("IMPOSTERS")
            else -> discuss()
        }
    }
    private fun matches(a: String, b: String): Boolean {
        fun clean(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
        val x = clean(a); val y = clean(b)
        if (x == y) return true
        // One wrong, missing or extra letter is allowed on long words.
        if (y.length < 7 || kotlin.math.abs(x.length - y.length) > 1) return false
        val start = x.commonPrefixWith(y).length
        val end = x.drop(start).commonSuffixWith(y.drop(start)).length
        return maxOf(x.length, y.length) - start - end <= 1
    }
    private fun finish(team: String) {
        winner = team
        for (p in 0 until count) if ((p in imposters) == (team == "IMPOSTERS")) scores[p]++
        screen = Screen.ROUND
    }
    fun nextRound() { if (round < rounds) { round++; startRound() } else screen = Screen.FINAL }
}

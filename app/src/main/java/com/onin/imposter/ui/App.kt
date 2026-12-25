package com.onin.imposter.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onin.imposter.game.*
import com.onin.imposter.game.Screen as S
import kotlinx.coroutines.delay

@Composable fun Title(t: String) = Text(t, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
@Composable fun Btn(t: String, on: Boolean = true, click: () -> Unit) =
    Button(click, Modifier.fillMaxWidth(), enabled = on) { Text(t) }
@Composable fun Stepper(label: String, v: Int, range: IntRange, set: (Int) -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label: $v", Modifier.weight(1f))
        TextButton({ set(v - 1) }, enabled = v > range.first) { Text("−") }
        TextButton({ set(v + 1) }, enabled = v < range.last) { Text("+") }
    }

@Composable fun App(g: Game) = MaterialTheme(darkColorScheme(
    primary = Color(0xFF2E9BFF), onPrimary = Color.Black, background = Color.Black,
    surface = Color(0xFF17181C), onSurfaceVariant = Color(0xFF9A9CA5))) {
    Surface(Modifier.fillMaxSize(), color = Color.Black) {
        BackHandler(g.screen != S.MENU) {
            g.screen = when (g.screen) { S.PLAYERS -> S.MENU; S.CATEGORIES -> S.PLAYERS; S.SETTINGS -> S.CATEGORIES; else -> g.screen }
        }
        key(g.screen, g.turn) {
            Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { Content(g) }
        }
    }
}

@Composable private fun Content(g: Game) {
    fun name(p: Int) = g.names[p].trim()
    when (g.screen) {
        S.SPLASH -> { Title("GUESS THE IMPOSTER"); Text("BY ONIN"); LaunchedEffect(Unit) { delay(1200); g.screen = S.MENU } }
        S.MENU -> { Title("GUESS THE IMPOSTER"); Text("BY ONIN"); Btn("PLAY") { g.screen = S.PLAYERS } }
        S.PLAYERS -> {
            Title("Players")
            Stepper("Players", g.count, 3..20) { g.count = it; g.imposterCount = g.imposterCount.coerceAtMost(g.maxImposters) }
            repeat(g.count) { i -> OutlinedTextField(g.names[i], { g.names[i] = it.take(20) }, Modifier.fillMaxWidth(), singleLine = true) }
            if (!g.namesValid()) Text("Names must be filled in and different.")
            Btn("NEXT", g.namesValid()) { g.screen = S.CATEGORIES }
        }
        S.CATEGORIES -> {
            Title("Categories")
            Row { FilterChip(g.randomMode, { g.randomMode = true }, { Text("RANDOM") }); Spacer(Modifier.width(8.dp))
                FilterChip(!g.randomMode, { g.randomMode = false; while (g.enabled.size > 1) g.enabled.removeAt(1) }, { Text("MANUAL") }) }
            g.db.keys.forEach { c -> FilterChip(c in g.enabled, {
                if (!g.randomMode) { g.enabled.clear(); g.enabled.add(c) } else if (!g.enabled.remove(c)) g.enabled.add(c)
            }, { Text(c) }, Modifier.fillMaxWidth()) }
            Btn("NEXT", g.enabled.isNotEmpty()) { g.screen = S.SETTINGS }
        }
        S.SETTINGS -> {
            Title("Settings")
            Stepper("Imposters", g.imposterCount, 1..g.maxImposters) { g.imposterCount = it }
            Stepper("Rounds", g.rounds, 1..20) { g.rounds = it }
            listOf(30, 60, 120, 180).forEach { s -> FilterChip(g.seconds == s, { g.seconds = s }, { Text(if (s == 30) "30 SECONDS" else "${s / 60} MIN") }) }
            Btn("START GAME") { g.newMatch() }
        }
        S.REVEAL -> {
            Text("Round ${g.round} • ${g.category}")
            Title(name(g.turn))
            if (!g.shown) { Text("Only ${name(g.turn)} should look."); Btn("TAP TO REVEAL") { g.shown = true } }
            else { val (role, w) = g.secret(g.turn); Text("YOUR ROLE: $role"); Title(w); Btn("HIDE AND PASS THE PHONE") { g.nextReveal() } }
        }
        S.DISCUSS -> {
            var left by remember { mutableLongStateOf(g.seconds.toLong()) }
            LaunchedEffect(g.deadline) {
                while (true) {
                    left = (g.deadline - SystemClock.elapsedRealtime() + 999) / 1000
                    if (left <= 0) { g.startVote(); break }
                    delay(200)
                }
            }
            Title("Discuss"); Text("%d:%02d".format(left.coerceAtLeast(0) / 60, left.coerceAtLeast(0) % 60), fontSize = 64.sp)
            Text("Give clues without saying your word.")
            if (g.out.isNotEmpty()) Text("Eliminated: " + g.out.joinToString { name(it) })
            Btn("VOTE NOW") { g.startVote() }
            TextButton({ g.screen = S.MENU }) { Text("QUIT GAME") }
        }
        S.VOTE -> {
            val voter = g.active[g.turn]
            Title(name(voter))
            if (!g.shown) Btn("I HAVE THE PHONE") { g.shown = true }
            else { Text("Who is an imposter?"); g.active.filter { it != voter }.forEach { p -> Btn(name(p)) { g.vote(p) } } }
        }
        S.RESULT -> {
            Title("Votes"); g.tally.forEach { Text("${name(it.first)}: ${it.second}") }
            val a = g.accused
            Text(if (a == null) "Tie! Vote again. Three ties in a row and imposters win."
                else name(a) + if (a in g.imposters) " is an IMPOSTER!" else " is NOT an imposter.")
            Btn("CONTINUE") { g.afterResult() }
        }
        S.GUESS -> {
            var text by remember { mutableStateOf("") }
            Title(name(g.accused!!)); Text("One guess: what is the normal players’ word?")
            OutlinedTextField(text, { text = it }, singleLine = true)
            Btn("SUBMIT", text.isNotBlank()) { g.guess(text) }
        }
        S.ROUND -> {
            Title("${g.winner} WIN"); Text("Word: ${g.word}")
            Text("Imposters: " + g.imposters.joinToString { name(it) })
            g.scores.indices.forEach { Text("${name(it)}: ${g.scores[it]}") }
            Btn(if (g.round < g.rounds) "NEXT ROUND" else "FINAL SCOREBOARD") { g.nextRound() }
        }
        S.FINAL -> {
            val best = g.scores.maxOrNull() ?: 0
            Title("Winner: " + g.scores.indices.filter { g.scores[it] == best }.joinToString { name(it) })
            g.scores.indices.sortedByDescending { g.scores[it] }.forEach { Text("${name(it)}: ${g.scores[it]}") }
            Btn("REMATCH") { g.newMatch() }
            Btn("BACK TO LOBBY") { g.screen = S.PLAYERS }
        }
    }
}

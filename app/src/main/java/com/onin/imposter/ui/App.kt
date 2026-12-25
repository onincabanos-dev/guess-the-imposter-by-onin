package com.onin.imposter.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onin.imposter.game.*
import com.onin.imposter.game.Screen as S
import kotlinx.coroutines.delay

private val Bg = Color(0xFF080B12)
private val Panel = Color(0xFF121927)
private val Blue = Color(0xFF4D9DFF)
private val Purple = Color(0xFF9875FF)
private val Muted = Color(0xFF9AA8BD)

@Composable private fun Heading(t: String, sub: String? = null) {
    Text(t, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
    if (sub != null) Text(sub, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
}
@Composable private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp))
        .border(1.dp, Color(0xFF27344A), RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}
@Composable private fun ActionButton(label: String, enabled: Boolean = true, click: () -> Unit) {
    Button(click, Modifier.fillMaxWidth().height(54.dp), enabled = enabled,
        shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue, contentColor = Color.White)) {
        Text(label, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    }
}
@Composable private fun SecondaryButton(label: String, click: () -> Unit) {
    OutlinedButton(click, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF394963))) { Text(label, color = Color.White, fontWeight = FontWeight.SemiBold) }
}
@Composable private fun Stepper(label: String, v: Int, range: IntRange, set: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.SemiBold)
        TextButton({ set(v - 1) }, enabled = v > range.first) { Text("−", fontSize = 22.sp) }
        Text(v.toString(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        TextButton({ set(v + 1) }, enabled = v < range.last) { Text("+", fontSize = 22.sp) }
    }
}
@Composable fun App(g: Game) = MaterialTheme(colorScheme = darkColorScheme(
    primary = Blue, onPrimary = Color.White, background = Bg, surface = Panel, onSurface = Color.White,
    onSurfaceVariant = Muted, secondary = Purple)) {
    Surface(Modifier.fillMaxSize(), color = Bg) {
        BackHandler(g.screen != S.MENU && g.screen != S.SPLASH) {
            g.screen = when (g.screen) { S.PLAYERS -> S.MENU; S.CATEGORIES -> S.PLAYERS; S.SETTINGS -> S.CATEGORIES; else -> g.screen }
        }
        key(g.screen, g.round, g.turn) {
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF111B2B), Bg, Bg)))
                .safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ONIN  /  PARTY GAME", color = Blue, fontWeight = FontWeight.Black, letterSpacing = 3.sp, fontSize = 12.sp)
                Content(g)
                Text("GUESS THE IMPOSTER  •  BY ONIN", color = Color(0xFF58677E), fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
        }
    }
}

@Composable private fun Content(g: Game) {
    fun name(p: Int) = g.names[p].trim()
    when (g.screen) {
        S.SPLASH -> { Heading("GUESS THE\nIMPOSTER", "A social deduction party game"); LaunchedEffect(Unit) { delay(900); g.screen = S.MENU } }
        S.MENU -> {
            Spacer(Modifier.height(28.dp))
            Heading("GUESS THE\nIMPOSTER", "READ THE ROOM. FIND THE IMPOSTER.")
            PanelCard { Text("ONE PHONE. EVERYONE PLAYS.", color = Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp); Text("Pass the phone, keep your role secret, and figure out who has the different word.", color = Color.White, fontSize = 15.sp) }
            ActionButton("START GAME  →") { g.screen = S.PLAYERS }
        }
        S.PLAYERS -> {
            Heading("PLAYER SETUP", "Add everyone joining this match")
            PanelCard { Stepper("Players", g.count, 3..20) { g.count = it; g.imposterCount = g.imposterCount.coerceAtMost(g.maxImposters) }; Text(g.count.toString() + " PLAYERS", color = Blue, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            PanelCard { repeat(g.count) { i -> OutlinedTextField(g.names[i], { g.names[i] = it.take(20) }, Modifier.fillMaxWidth(), label = { Text("Player " + (i + 1)) }, singleLine = true, shape = RoundedCornerShape(12.dp)) } }
            if (!g.namesValid()) Text("Names must be filled in and different.", color = Color(0xFFFF8585))
            ActionButton("CONTINUE  →", g.namesValid()) { g.screen = S.CATEGORIES }
        }
        S.CATEGORIES -> {
            Heading("CHOOSE CATEGORIES", "Pick what your group knows")
            PanelCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(g.randomMode, { g.randomMode = true }, { Text("RANDOM") })
                    FilterChip(!g.randomMode, { g.randomMode = false; while (g.enabled.size > 1) g.enabled.removeAt(1) }, { Text("MANUAL") })
                }
                g.db.keys.forEach { c -> FilterChip(c in g.enabled, { if (!g.randomMode) { g.enabled.clear(); g.enabled.add(c) } else if (!g.enabled.remove(c)) g.enabled.add(c) }, { Text(c) }, Modifier.fillMaxWidth()) }
            }
            ActionButton("CONTINUE  →", g.enabled.isNotEmpty()) { g.screen = S.SETTINGS }
        }
        S.SETTINGS -> {
            Heading("MATCH SETTINGS", "Set up your game")
            PanelCard { Stepper("Imposters", g.imposterCount, 1..g.maxImposters) { g.imposterCount = it }; Stepper("Rounds", g.rounds, 1..20) { g.rounds = it } }
            PanelCard {
                Text("DISCUSSION TIMER", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(30, 60, 120, 180).forEach { s -> FilterChip(g.seconds == s, { g.seconds = s }, { Text(if (s == 30) "30s" else (s / 60).toString() + "m") }) } }
            }
            ActionButton("START MATCH  ▶") { g.newMatch() }
        }
        S.REVEAL -> {
            Text("ROUND " + g.round + "  •  " + g.category, color = Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Heading(name(g.turn), "PASS THE PHONE TO THIS PLAYER")
            PanelCard {
                if (!g.shown) { Text("🔒  PRIVATE ROLE", color = Muted, fontWeight = FontWeight.Bold); Text("Make sure only " + name(g.turn) + " is looking.", color = Color.White); ActionButton("TAP TO REVEAL") { g.shown = true } }
                else {
                    val (role, w) = g.secret(g.turn)
                    Text("YOUR ROLE", color = Muted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Heading(role, if (role == "IMPOSTER") "Blend in. Your word is different." else "Keep your word secret.")
                    Text(w, fontSize = 30.sp, fontWeight = FontWeight.Black, color = if (role == "IMPOSTER") Purple else Blue)
                    SecondaryButton("HIDE & PASS PHONE  →") { g.nextReveal() }
                }
            }
        }
        S.DISCUSS -> {
            var left by remember { mutableLongStateOf(g.seconds.toLong()) }
            LaunchedEffect(g.deadline) { while (true) { left = (g.deadline - SystemClock.elapsedRealtime() + 999) / 1000; if (left <= 0) { g.endDiscussion(); break }; delay(200) } }
            Heading("DISCUSSION", "Talk it out. Who sounds suspicious?")
            PanelCard {
                Text("TIME LEFT", color = Muted, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("%d:%02d".format(left.coerceAtLeast(0) / 60, left.coerceAtLeast(0) % 60), Modifier.fillMaxWidth(), fontSize = 64.sp, fontWeight = FontWeight.Black, color = Blue, textAlign = TextAlign.Center)
                Text("Give clues without saying your word.", color = Muted, textAlign = TextAlign.Center)
            }
            if (g.out.isNotEmpty()) Text("Out: " + g.out.joinToString { name(it) }, color = Muted)
            ActionButton("END DISCUSSION") { g.endDiscussion() }
            TextButton({ g.screen = S.MENU }) { Text("QUIT MATCH", color = Muted) }
        }
        S.AFTER_DISCUSS -> {
            Heading("DISCUSSION OVER", "Time to reveal what happened")
            PanelCard {
                Text("THE REVEAL", color = Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                if (!g.impostersShown) ActionButton("👁  SEE IMPOSTER") { g.impostersShown = true }
                else {
                    Text("IMPOSTER" + if (g.imposters.size > 1) "S" else "", color = Purple, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    g.imposters.sorted().forEach { Text("•  " + name(it), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                }
                Divider(color = Color(0xFF29364A))
                if (!g.wordShown) SecondaryButton("REVEAL WORD") { g.wordShown = true }
                else { Text("ORIGINAL WORD", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text(g.word, color = Blue, fontSize = 28.sp, fontWeight = FontWeight.Black) }
            }
            PanelCard {
                Text("WHO WON THIS ROUND?", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Your group decides the winner in person.", color = Color.White)
                ActionButton("IMPOSTERS WIN") { g.finish("IMPOSTERS") }
                SecondaryButton("NORMAL PLAYERS WIN") { g.finish("NORMAL PLAYERS") }
            }
        }
        S.ROUND -> {
            Heading(g.winner + " WIN", "ROUND " + g.round + " COMPLETE")
            PanelCard {
                Text("THE WORD WAS", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Heading(g.word)
                Text("IMPOSTERS: " + g.imposters.joinToString { name(it) }, color = Purple, fontWeight = FontWeight.Bold)
            }
            PanelCard { Text("SCOREBOARD", color = Blue, fontWeight = FontWeight.Bold); g.scores.indices.sortedByDescending { g.scores[it] }.forEach { Text(name(it) + "     •     " + g.scores[it] + " pts", color = Color.White) } }
            ActionButton(if (g.round < g.rounds) "NEXT ROUND  →" else "FINAL SCOREBOARD") { g.nextRound() }
        }
        S.FINAL -> {
            val best = g.scores.maxOrNull() ?: 0
            Heading("MATCH COMPLETE", "GG! FINAL RESULTS")
            PanelCard {
                Heading("🏆")
                Text("WINNER", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Heading(g.scores.indices.filter { g.scores[it] == best }.joinToString { name(it) })
                g.scores.indices.sortedByDescending { g.scores[it] }.forEach { Text(name(it) + "     •     " + g.scores[it] + " pts", color = Color.White) }
            }
            ActionButton("REMATCH") { g.newMatch() }
            SecondaryButton("BACK TO LOBBY") { g.screen = S.PLAYERS }
        }
    }
}

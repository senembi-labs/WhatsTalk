package com.senembi.whatstalk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.senembi.whatstalk.ads.AdBanner
import com.senembi.whatstalk.data.Course
import com.senembi.whatstalk.data.Progress
import com.senembi.whatstalk.engine.Lesson

/**
 * Lista de conversas, como a tela inicial de um app de mensagens: cada lição é um contato.
 * Mostra o progresso do curso, a sequência de dias e, embaixo, o banner de anúncio.
 */
@Composable
fun HomeScreen(course: Course, progress: Progress, onOpen: (String) -> Unit, onAbout: () -> Unit) {
    // Lê a versão para recompor quando o progresso muda.
    @Suppress("UNUSED_VARIABLE") val v = progress.version
    val ids = course.lessons.map { it.id }
    val done = progress.completedCount(ids)
    val streak = progress.streak
    // Sugestão: a primeira lição ainda não concluída.
    val suggested = course.lessons.firstOrNull { progress.timesDone(it.id) == 0 }?.id

    Column(Modifier.fillMaxSize().background(Wt.Bg)) {
        Column(Modifier.fillMaxWidth().background(Wt.Ink).statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("WhatsTalk", fontFamily = Wt.Title, fontSize = 26.sp, color = Wt.Paper)
                    Text(course.manifest.title.uppercase(), fontFamily = Wt.Mono, fontSize = 10.sp, color = Wt.Lime)
                }
                if (streak > 0) {
                    Box(
                        Modifier.background(Wt.Lime, RoundedCornerShape(Wt.RadiusSmall)).padding(horizontal = 10.dp, vertical = 4.dp),
                    ) { Text("$streak ${if (streak == 1) "DIA" else "DIAS"} SEGUIDOS", fontFamily = Wt.Mono, fontSize = 10.sp, color = Wt.Ink) }
                }
                IconButton(onClick = onAbout) {
                    Icon(Icons.Filled.Info, contentDescription = "Sobre", tint = Wt.Paper)
                }
            }
            Row(Modifier.padding(top = 10.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { if (ids.isEmpty()) 0f else done.toFloat() / ids.size },
                    modifier = Modifier.weight(1f).height(6.dp),
                    color = Wt.Lime,
                    trackColor = Wt.Paper.copy(alpha = 0.2f),
                )
                Text("  $done/${ids.size} conversas", fontFamily = Wt.Mono, fontSize = 10.sp, color = Wt.Paper.copy(alpha = 0.8f))
            }
        }

        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            itemsIndexed(course.lessons, key = { _, l -> l.id }) { i, lesson ->
                LessonRow(i + 1, lesson, progress, suggested == lesson.id) { onOpen(lesson.id) }
                HorizontalDivider(Modifier.padding(start = 76.dp), color = Wt.Ink.copy(alpha = 0.08f))
            }
            item(key = "rodape") {
                Text(
                    "Toque numa conversa e responda falando em inglês. Não sabe dizer? Use o botão de tradução e fale em português.",
                    fontSize = 12.sp, color = Wt.Muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
        }
        Box(Modifier.fillMaxWidth().navigationBarsPadding()) { AdBanner() }
    }
}

@Composable
private fun LessonRow(n: Int, lesson: Lesson, progress: Progress, suggested: Boolean, onClick: () -> Unit) {
    val times = progress.timesDone(lesson.id)
    val best = progress.best(lesson.id)
    val preview = progress.lastLine(lesson.id) ?: lesson.blocks.firstOrNull { it.id == lesson.start }?.say?.text.orEmpty()
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(50.dp).background(if (times > 0) Wt.Lime else Wt.Ink, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(lesson.contact.avatar, fontFamily = Wt.Title, fontSize = 24.sp, color = if (times > 0) Wt.Ink else Wt.Paper) }
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(lesson.contact.name, fontFamily = Wt.Title, fontSize = 18.sp, color = Wt.Ink, modifier = Modifier.weight(1f))
                Text(
                    when {
                        times > 0 && best >= 0 -> "✓ $best%"
                        suggested -> "NOVA"
                        else -> "%02d".format(n)
                    },
                    fontFamily = Wt.Mono, fontSize = 11.sp,
                    color = if (times > 0 || suggested) Wt.LimeDeep else Wt.Muted,
                )
            }
            Text(lesson.title, fontFamily = Wt.Mono, fontSize = 11.sp, color = Wt.Muted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(preview, fontSize = 14.sp, color = Wt.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (suggested) {
                    Box(Modifier.padding(start = 8.dp).size(10.dp).background(Wt.LimeDeep, CircleShape))
                }
            }
        }
    }
}

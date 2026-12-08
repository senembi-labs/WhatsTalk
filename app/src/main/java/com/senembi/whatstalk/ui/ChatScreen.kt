package com.senembi.whatstalk.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.senembi.whatstalk.ChatItem
import com.senembi.whatstalk.ChatViewModel
import com.senembi.whatstalk.R
import com.senembi.whatstalk.engine.Reply
import kotlin.math.roundToInt

/**
 * Tela de conversa no estilo de um app de mensagens: cabeçalho com o contato, balões,
 * painel de respostas possíveis e barra de entrada com microfone.
 */
@Composable
fun ChatScreen(
    vm: ChatViewModel,
    micGranted: Boolean,
    withMic: (() -> Unit) -> Unit,
    onBack: () -> Unit,
    onNext: (String) -> Unit,
) {
    if (vm.sessionOrNull == null) return
    val listState = rememberLazyListState()
    val count = vm.items.size + if (vm.typing) 1 else 0
    LaunchedEffect(count, vm.showSuggestions) {
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(Modifier.fillMaxSize().background(Wt.Bg)) {
        Header(vm, onBack)
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(vm.items, key = { it.id }) { item ->
                when (item) {
                    is ChatItem.Contact -> ContactBubble(item, onSpeak = { slow -> vm.speakContact(item, slow) })
                    is ChatItem.User -> UserBubble(item)
                    is ChatItem.Tutor -> TutorCard(item, onSpeak = { slow -> vm.speakTutor(item, slow) })
                    is ChatItem.Notice -> Notice(item.text)
                }
            }
            if (vm.typing) item(key = "typing") { TypingBubble() }
        }

        val block = vm.current
        AnimatedVisibility(visible = vm.showSuggestions && block != null && !block.isEnd) {
            if (block != null) Suggestions(block.hint, block.replies, onSpeak = { vm.speakReply(it) })
        }

        if (vm.session.finished && vm.current?.isEnd == true) {
            EndCard(vm, onBack = onBack, onNext = onNext)
        } else {
            InputBar(vm, micGranted, withMic)
        }
    }
}

@Composable
private fun Header(vm: ChatViewModel, onBack: () -> Unit) {
    val c = vm.lesson.contact
    val status = when {
        vm.speech.listening -> "ouvindo você…"
        vm.typing -> "digitando…"
        else -> c.status
    }
    Row(
        Modifier.fillMaxWidth().background(Wt.Ink).statusBarsPadding().padding(start = 2.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar às conversas", tint = Wt.Paper)
        }
        Box(Modifier.size(42.dp).background(Wt.Lime, CircleShape), contentAlignment = Alignment.Center) {
            Text(c.avatar, fontFamily = Wt.Title, fontSize = 22.sp, color = Wt.Ink)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(c.name, fontFamily = Wt.Title, fontSize = 20.sp, color = Wt.Paper)
            Text(status, fontFamily = Wt.Mono, fontSize = 11.sp, color = Wt.Lime)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(vm.lesson.title.uppercase(), fontFamily = Wt.Mono, fontSize = 10.sp, color = Wt.Paper.copy(alpha = 0.7f))
            Text(
                if (vm.speech.onDevice) "fala: no aparelho" else "fala: offline preferido",
                fontFamily = Wt.Mono, fontSize = 9.sp, color = Wt.Paper.copy(alpha = 0.5f),
            )
        }
        IconButton(onClick = { vm.restart() }) {
            Icon(Icons.Filled.Refresh, contentDescription = "Recomeçar", tint = Wt.Paper)
        }
    }
}

@Composable
private fun ContactBubble(item: ChatItem.Contact, onSpeak: (Boolean) -> Unit) {
    var showPt by rememberSaveable(item.id) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth()) {
        Surface(
            color = Wt.Surface,
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = Wt.Radius, bottomEnd = Wt.Radius, bottomStart = Wt.Radius),
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 320.dp).clickable { showPt = !showPt },
        ) {
            Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
                Text(item.text, fontSize = 16.sp, color = Wt.Ink, modifier = Modifier.padding(end = 8.dp))
                if (showPt && item.pt != null) {
                    Text(item.pt, fontSize = 14.sp, fontStyle = FontStyle.Italic, color = Wt.Muted, modifier = Modifier.padding(top = 4.dp, end = 8.dp))
                }
                SpeakRow(onSpeak, extra = if (item.pt != null) (if (showPt) "ocultar" else "tradução") else null, onExtra = { showPt = !showPt })
            }
        }
    }
}

@Composable
private fun SpeakRow(onSpeak: (Boolean) -> Unit, extra: String? = null, onExtra: () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onSpeak(false) }, modifier = Modifier.size(32.dp)) {
            Icon(painterResource(R.drawable.ic_volume), contentDescription = "Ouvir", tint = Wt.LimeDeep, modifier = Modifier.size(18.dp))
        }
        Label("devagar", Modifier.clickable { onSpeak(true) }.padding(horizontal = 6.dp, vertical = 6.dp))
        if (extra != null) Label(extra, Modifier.clickable { onExtra() }.padding(horizontal = 6.dp, vertical = 6.dp))
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier, color: Color = Wt.Muted) {
    Text(text.uppercase(), fontFamily = Wt.Mono, fontSize = 10.sp, color = color, modifier = modifier)
}

@Composable
private fun UserBubble(item: ChatItem.User) {
    val bg = when {
        item.help -> Wt.Paper
        item.ok -> Wt.UserBubble
        else -> Color(0xFFF6E3DA)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(topStart = Wt.Radius, topEnd = 4.dp, bottomEnd = Wt.Radius, bottomStart = Wt.Radius),
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (item.help) Label("ajuda em português", Modifier.padding(bottom = 2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_mic), contentDescription = null, tint = Wt.Muted, modifier = Modifier.size(16.dp))
                    Text(item.text.ifBlank { "…" }, fontSize = 16.sp, color = Wt.Ink, modifier = Modifier.padding(start = 6.dp))
                }
                val status = when {
                    item.help && item.ok -> "frase encontrada"
                    item.ok && item.score != null && item.score < 1.0 -> "✓ entendido (${(item.score * 100).roundToInt()}%)"
                    item.ok -> "✓ entendido"
                    else -> "✗ não reconhecida"
                }
                Label(status, Modifier.align(Alignment.End).padding(top = 2.dp), color = if (item.ok) Wt.LimeDeep else Wt.Danger)
            }
        }
    }
}

@Composable
private fun TutorCard(item: ChatItem.Tutor, onSpeak: (Boolean) -> Unit) {
    Surface(
        color = Wt.Surface,
        shape = RoundedCornerShape(Wt.Radius),
        border = BorderStroke(1.5.dp, Wt.Lime),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 4.dp)) {
            Label("agora diga em inglês", color = Wt.LimeDeep)
            Text(item.say, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Wt.Ink, modifier = Modifier.padding(top = 4.dp))
            if (item.pt != null) Text(item.pt, fontSize = 14.sp, color = Wt.Muted)
            SpeakRow(onSpeak)
        }
    }
}

@Composable
private fun Notice(text: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text,
            fontFamily = Wt.Mono, fontSize = 11.sp, color = Wt.Muted, textAlign = TextAlign.Center,
            modifier = Modifier.background(Color(0xFFDDE3E6), RoundedCornerShape(Wt.RadiusSmall)).padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun TypingBubble() {
    Surface(color = Wt.Surface, shape = RoundedCornerShape(Wt.Radius), shadowElevation = 1.dp) {
        Text("digitando…", fontFamily = Wt.Mono, fontSize = 12.sp, color = Wt.Muted, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}

@Composable
private fun Suggestions(hint: String?, replies: List<Reply>, onSpeak: (Reply) -> Unit) {
    Surface(
        color = Wt.Surface,
        shape = RoundedCornerShape(topStart = Wt.Radius, topEnd = Wt.Radius),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Label("você pode responder", color = Wt.LimeDeep)
            if (hint != null) Text(hint, fontSize = 13.sp, color = Wt.Muted, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
            replies.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.say, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Wt.Ink)
                        r.pt?.let { Text(it, fontSize = 13.sp, color = Wt.Muted) }
                    }
                    IconButton(onClick = { onSpeak(r) }) {
                        Icon(painterResource(R.drawable.ic_volume), contentDescription = "Ouvir", tint = Wt.LimeDeep)
                    }
                }
            }
        }
    }
}

@Composable
private fun InputBar(vm: ChatViewModel, micGranted: Boolean, withMic: (() -> Unit) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val listening = vm.speech.listening
    val micScale by animateFloatAsState(if (listening) 1f + vm.speech.level * 0.25f else 1f, label = "mic")

    Column(Modifier.fillMaxWidth().background(Wt.Bg).navigationBarsPadding().imePadding()) {
        if (listening) {
            Text(
                if (vm.speech.partial.isBlank()) "Ouvindo… fale agora" else vm.speech.partial,
                fontFamily = Wt.Mono, fontSize = 12.sp, color = Wt.LimeDeep,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(onClick = { vm.showSuggestions = !vm.showSuggestions }, active = vm.showSuggestions, description = "Ver respostas") {
                Icon(Icons.Filled.Info, contentDescription = null, tint = Wt.Ink)
            }
            Spacer(Modifier.size(6.dp))
            RoundIcon(onClick = { withMic { vm.listenHelp() } }, active = false, description = "Não sei dizer: fale em português") {
                Icon(painterResource(R.drawable.ic_translate), contentDescription = null, tint = Wt.Ink)
            }
            Spacer(Modifier.size(6.dp))
            TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Responda em inglês…", color = Wt.Muted) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Wt.Surface,
                    unfocusedContainerColor = Wt.Surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            )
            Spacer(Modifier.size(6.dp))
            if (text.isNotBlank()) {
                Box(
                    Modifier.size(52.dp).background(Wt.LimeDeep, CircleShape).clickable { vm.typed(text); text = "" },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = Color.White) }
            } else {
                Box(
                    Modifier.size(52.dp).scale(micScale)
                        .background(if (listening) Wt.LimeDeep else Wt.Lime, CircleShape)
                        .clickable { if (listening) vm.stopListening() else withMic { vm.listenTarget() } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_mic),
                        contentDescription = if (listening) "Parar" else "Falar em inglês",
                        tint = if (listening) Color.White else Wt.Ink,
                    )
                }
            }
        }
        if (!micGranted) {
            Text(
                "O microfone é pedido no primeiro toque. Sem ele, digite as respostas.",
                fontFamily = Wt.Mono, fontSize = 10.sp, color = Wt.Muted,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun RoundIcon(onClick: () -> Unit, active: Boolean, description: String, content: @Composable () -> Unit) {
    Box(
        Modifier.size(44.dp)
            .shadow(1.dp, CircleShape)
            .clip(CircleShape)
            .background(if (active) Wt.Lime else Wt.Surface)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun EndCard(vm: ChatViewModel, onBack: () -> Unit, onNext: (String) -> Unit) {
    val next = vm.nextLesson
    Surface(
        color = Wt.Surface,
        shape = RoundedCornerShape(topStart = Wt.Radius, topEnd = Wt.Radius),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Label("lição concluída", color = Wt.LimeDeep)
            vm.lastScore?.let {
                Text("$it%", fontFamily = Wt.Title, fontSize = 34.sp, color = Wt.Ink)
                Text(
                    when {
                        it >= 90 -> "Excelente! Você respondeu quase tudo de primeira."
                        it >= 60 -> "Muito bem! Repita para falar com mais naturalidade."
                        else -> "Boa prática! Repetir a conversa ajuda a fixar as frases."
                    },
                    fontSize = 13.sp, color = Wt.Muted, textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.size(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.restart() }, shape = RoundedCornerShape(Wt.Radius)) {
                    Text("REPETIR", fontFamily = Wt.Mono, color = Wt.Ink)
                }
                if (next != null) {
                    Button(
                        onClick = { onNext(next.id) },
                        shape = RoundedCornerShape(Wt.Radius),
                        colors = ButtonDefaults.buttonColors(containerColor = Wt.Lime, contentColor = Wt.Ink),
                    ) { Text("PRÓXIMA: ${next.contact.name.uppercase()}", fontFamily = Wt.Mono) }
                } else {
                    Button(
                        onClick = onBack,
                        shape = RoundedCornerShape(Wt.Radius),
                        colors = ButtonDefaults.buttonColors(containerColor = Wt.Lime, contentColor = Wt.Ink),
                    ) { Text("CONVERSAS", fontFamily = Wt.Mono) }
                }
            }
        }
    }
}

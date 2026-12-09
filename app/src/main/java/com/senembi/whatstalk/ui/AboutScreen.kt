package com.senembi.whatstalk.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.senembi.whatstalk.BuildConfig
import com.senembi.whatstalk.ads.Ads
import com.senembi.whatstalk.data.Progress

/** Sobre: como funciona, privacidade, anúncios e progresso. */
@Composable
fun AboutScreen(progress: Progress, onBack: () -> Unit, onPrivacyOptions: () -> Unit) {
    val ctx = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Wt.Bg)) {
        Row(
            Modifier.fillMaxWidth().background(Wt.Ink).statusBarsPadding().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Wt.Paper) }
            Text("Sobre", fontFamily = Wt.Title, fontSize = 22.sp, color = Wt.Paper)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
        ) {
            Section("WhatsTalk") {
                Body("Pratique inglês conversando por voz, como numa conversa de mensagens. Cada conversa é escrita por pessoas: o app não usa inteligência artificial generativa, só reconhece a sua fala e segue o roteiro da conversa.")
                Body("Versão ${BuildConfig.VERSION_NAME} · Senembi T-Apps")
            }
            Section("Como usar") {
                Body("1. Toque no microfone e responda em inglês.")
                Body("2. Não sabe dizer? Toque no botão de tradução e fale em português: o app mostra a frase em inglês para você repetir.")
                Body("3. O botão (i) mostra as respostas possíveis. Toque num balão para ver a tradução.")
                Body("4. Sem microfone, você pode digitar as respostas.")
            }
            Section("Microfone e privacidade") {
                Body("O reconhecimento de fala é feito pelo serviço de voz do seu aparelho, preferindo o modo offline. O WhatsTalk não grava nem envia o seu áudio a nenhum servidor. O progresso fica só neste aparelho.")
                Action("Instalar reconhecimento de voz offline") {
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                }
                Action("Política de privacidade") {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
            Section("Anúncios") {
                Body("O WhatsTalk é gratuito e exibe anúncios do Google AdMob: um banner na lista de conversas e, às vezes, um anúncio ao sair de uma conversa concluída. Nunca no meio da conversa.")
                if (BuildConfig.ADMOB_TEST_IDS) Body("Esta versão usa anúncios de teste.")
                if (Ads.privacyOptionsRequired) Action("Privacidade dos anúncios", onPrivacyOptions)
            }
            Section("Progresso") {
                Action("Zerar o progresso") { confirmReset = true }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Zerar o progresso?") },
            text = { Text("As conversas concluídas, o aproveitamento e a sequência de dias serão apagados deste aparelho.") },
            confirmButton = { TextButton(onClick = { progress.reset(); confirmReset = false }) { Text("Zerar") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Surface(color = Wt.Surface, shape = RoundedCornerShape(Wt.Radius), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title.uppercase(), fontFamily = Wt.Mono, fontSize = 11.sp, color = Wt.LimeDeep, modifier = Modifier.padding(bottom = 6.dp))
            content()
        }
    }
}

@Composable
private fun Body(text: String) {
    Text(text, fontSize = 14.sp, color = Wt.Ink, modifier = Modifier.padding(vertical = 3.dp))
}

@Composable
private fun Action(text: String, onClick: () -> Unit) {
    Text(
        text.uppercase(),
        fontFamily = Wt.Mono, fontSize = 12.sp, color = Wt.LimeDeep,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
    )
}

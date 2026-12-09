package com.senembi.whatstalk

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.senembi.whatstalk.ads.Ads
import com.senembi.whatstalk.data.Course
import com.senembi.whatstalk.data.Progress
import com.senembi.whatstalk.ui.AboutScreen
import com.senembi.whatstalk.ui.ChatScreen
import com.senembi.whatstalk.ui.HomeScreen
import com.senembi.whatstalk.ui.WtTheme

class MainActivity : ComponentActivity() {

    private val vm: ChatViewModel by viewModels()
    private var micGranted by mutableStateOf(false)
    private var afterGrant: (() -> Unit)? = null

    private val askMic = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        micGranted = ok
        if (ok) afterGrant?.invoke()
        afterGrant = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        micGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        Ads.start(this)
        val course = Course.get(this)
        val progress = Progress.get(this)

        setContent {
            WtTheme {
                // Navegação simples: "home", "about" ou "chat:<id da lição>".
                var screen by rememberSaveable { mutableStateOf("home") }

                fun openLesson(id: String) {
                    vm.open(id)
                    screen = "chat:$id"
                }
                /** Sai da conversa; se a lição foi concluída, pode passar por um intersticial. */
                fun leaveChat(then: () -> Unit) {
                    val completed = vm.completedNow
                    vm.close()
                    screen = "home" // a lista fica por trás do anúncio
                    if (completed) Ads.interstitialThen(this@MainActivity, then) else then()
                }

                when {
                    screen == "about" -> {
                        BackHandler { screen = "home" }
                        AboutScreen(
                            progress = progress,
                            onBack = { screen = "home" },
                            onPrivacyOptions = { Ads.showPrivacyOptions(this@MainActivity) },
                        )
                    }
                    screen.startsWith("chat:") -> {
                        val id = screen.removePrefix("chat:")
                        // Depois de recriar a Activity (rotação), a sessão continua no ViewModel.
                        if (vm.sessionOrNull?.lesson?.id != id) vm.open(id)
                        BackHandler { leaveChat {} }
                        ChatScreen(
                            vm = vm,
                            micGranted = micGranted,
                            withMic = ::withMic,
                            onBack = { leaveChat {} },
                            onNext = { next -> leaveChat { openLesson(next) } },
                        )
                    }
                    else -> HomeScreen(
                        course = course,
                        progress = progress,
                        onOpen = ::openLesson,
                        onAbout = { screen = "about" },
                    )
                }
            }
        }
    }

    /** Executa [action] quando houver permissão de microfone (pede na primeira vez). */
    private fun withMic(action: () -> Unit) {
        if (micGranted) action()
        else {
            afterGrant = action
            askMic.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    override fun onStop() {
        super.onStop()
        vm.speech.stop()
    }
}

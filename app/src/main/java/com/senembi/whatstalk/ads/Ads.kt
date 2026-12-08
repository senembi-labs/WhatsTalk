package com.senembi.whatstalk.ads

import android.app.Activity
import android.os.SystemClock
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.senembi.whatstalk.BuildConfig
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Anúncios do WhatsTalk (AdMob), no mesmo padrão do 3Drawn e do Pizza 3D:
 *
 * - Consentimento pelo UMP (Google User Messaging Platform): o formulário só aparece onde a lei
 *   exige (EEE/Reino Unido/Suíça e estados dos EUA com lei de privacidade). Sem consentimento
 *   possível, nenhum anúncio é pedido.
 * - Banner adaptativo na lista de conversas (nunca na tela de conversa, para não atrapalhar o microfone).
 * - Intersticial ao SAIR de uma lição concluída, no máximo um a cada [INTERSTITIAL_GAP_MS].
 *   Nunca no meio da conversa.
 */
object Ads {

    /** O SDK foi iniciado (consentimento resolvido e anúncios permitidos). */
    var ready by mutableStateOf(false)
        private set

    /** O usuário pode reabrir as opções de privacidade (país com formulário de consentimento). */
    var privacyOptionsRequired by mutableStateOf(false)
        private set

    private const val INTERSTITIAL_GAP_MS = 3 * 60 * 1000L
    private val started = AtomicBoolean(false)
    private var consent: ConsentInformation? = null
    private var interstitial: InterstitialAd? = null
    private var loadingInterstitial = false
    private var lastInterstitialAt = 0L

    /** Chamar no onCreate da Activity: pede/atualiza o consentimento e, se permitido, inicia o SDK. */
    fun start(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        consent = info
        val params = ConsentRequestParameters.Builder().build()
        info.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                    privacyOptionsRequired = info.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                    if (info.canRequestAds()) initSdk(activity)
                }
            },
            { _ ->
                // Sem rede ou erro do UMP: usa o consentimento já salvo, se houver.
                if (info.canRequestAds()) initSdk(activity)
            },
        )
        // Consentimento de uma sessão anterior: já pode iniciar enquanto a atualização corre.
        if (info.canRequestAds()) initSdk(activity)
    }

    private fun initSdk(activity: Activity) {
        if (!started.compareAndSet(false, true)) return
        val app = activity.applicationContext
        runCatching {
            MobileAds.initialize(app) {
                ready = true
                preloadInterstitial(activity)
            }
        }.onFailure { started.set(false) }
    }

    /** Sobre > Privacidade dos anúncios. */
    fun showPrivacyOptions(activity: Activity, onDone: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ ->
            if (consent?.canRequestAds() == true) initSdk(activity)
            onDone()
        }
    }

    private fun preloadInterstitial(activity: Activity) {
        if (!ready || interstitial != null || loadingInterstitial) return
        loadingInterstitial = true
        InterstitialAd.load(
            activity.applicationContext,
            BuildConfig.ADMOB_INTERSTITIAL,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    loadingInterstitial = false
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    loadingInterstitial = false
                }
            },
        )
    }

    /**
     * Mostra o intersticial (se carregado e fora do intervalo mínimo) e chama [then] quando ele fecha.
     * Sem anúncio, chama [then] na hora: o usuário nunca fica preso esperando.
     */
    fun interstitialThen(activity: Activity, then: () -> Unit) {
        val ad = interstitial
        val now = SystemClock.elapsedRealtime()
        if (!ready || ad == null || (lastInterstitialAt != 0L && now - lastInterstitialAt < INTERSTITIAL_GAP_MS)) {
            preloadInterstitial(activity)
            then()
            return
        }
        interstitial = null
        lastInterstitialAt = now
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadInterstitial(activity)
                then()
            }
            override fun onAdFailedToShowFullScreenContent(e: com.google.android.gms.ads.AdError) {
                preloadInterstitial(activity)
                then()
            }
        }
        ad.show(activity)
    }
}

/** Banner adaptativo ancorado (largura da tela). Não ocupa espaço até o SDK estar pronto. */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    if (!Ads.ready) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = maxWidth.value.toInt().coerceAtLeast(320)
        val key = remember(width) { width }
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { c ->
                AdView(c).apply {
                    adUnitId = BuildConfig.ADMOB_BANNER
                    setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(c, key))
                    loadAd(AdRequest.Builder().build())
                }
            },
            onRelease = { it.destroy() },
        )
    }
}

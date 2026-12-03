package com.whistl.app.ui.components

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-5094398915127531/2784202049"

/**
 * Loads and displays Google AdMob Interstitial ads.
 * Falls back immediately to [onFinished] when offline or if no ad is ready.
 */
class InterstitialAdManager(
    context: Context,
    private val adUnitId: String = INTERSTITIAL_AD_UNIT_ID
) {
    private val appContext = context.applicationContext
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false

    fun loadAd() {
        if (interstitialAd != null || isLoading) return
        isLoading = true

        InterstitialAd.load(
            appContext,
            adUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoading = false
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    interstitialAd = null
                }
            }
        )
    }

    fun showIfReady(activity: Activity, onFinished: () -> Unit) {
        val ad = interstitialAd
        if (ad == null) {
            onFinished()
            loadAd()
            return
        }

        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                onFinished()
                loadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                onFinished()
                loadAd()
            }
        }
        ad.show(activity)
    }
}


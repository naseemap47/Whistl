package com.whistl.app.ui.components

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
const val NATIVE_AD_UNIT_ID = "ca-app-pub-5094398915127531/7644974032"

/**
 * Loads and renders a Google AdMob Native Advanced ad.
 * Collapses cleanly to zero space when offline or if the ad fails to load.
 */
@Composable
fun NativeAdCard(
    modifier: Modifier = Modifier,
    adUnitId: String = NATIVE_AD_UNIT_ID
) {
    val context = LocalContext.current
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(adUnitId) {
        var isDisposed = false
        val adLoader = AdLoader.Builder(context, adUnitId)
            .forNativeAd { loadedAd ->
                if (isDisposed) {
                    loadedAd.destroy()
                } else {
                    nativeAd?.destroy()
                    nativeAd = loadedAd
                }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (!isDisposed) {
                        nativeAd = null
                    }
                }
            })
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .build()

        adLoader.loadAd(AdRequest.Builder().build())

        onDispose {
            isDisposed = true
            nativeAd?.destroy()
            nativeAd = null
        }
    }

    val loadedAd = nativeAd
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary.toArgb()
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant.toArgb()

    AnimatedVisibility(visible = loadedAd != null) {
        if (loadedAd != null) {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    factory = { ctx ->
                        val density = ctx.resources.displayMetrics.density
                        fun dp(value: Int): Int = (value * density).toInt()

                        val adView = NativeAdView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                        }

                        val root = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                        }

                        // "Ad" attribution badge
                        val adBadge = TextView(ctx).apply {
                            text = "Ad"
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(onSurfaceVariantColor)
                            background = GradientDrawable().apply {
                                setColor(surfaceVariantColor)
                                cornerRadius = dp(4).toFloat()
                            }
                            setPadding(dp(6), dp(2), dp(6), dp(2))
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply {
                                bottomMargin = dp(6)
                            }
                        }
                        root.addView(adBadge)

                        // Header row: icon + headline/body
                        val headerRow = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            )
                        }

                        val iconView = ImageView(ctx).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                                marginEnd = dp(10)
                            }
                        }

                        val textColumn = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(
                                0,
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                1f
                            )
                        }

                        val headlineView = TextView(ctx).apply {
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(onSurfaceColor)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                        }

                        val bodyView = TextView(ctx).apply {
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                            setTextColor(onSurfaceVariantColor)
                            maxLines = 2
                            ellipsize = TextUtils.TruncateAt.END
                        }

                        textColumn.addView(headlineView)
                        textColumn.addView(bodyView)
                        headerRow.addView(iconView)
                        headerRow.addView(textColumn)
                        root.addView(headerRow)

                        // Call to action button
                        val ctaButton = Button(ctx).apply {
                            isAllCaps = false
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(onPrimaryColor)
                            background = GradientDrawable().apply {
                                setColor(primaryColor)
                                cornerRadius = dp(10).toFloat()
                            }
                            minimumHeight = 0
                            minHeight = 0
                            setPadding(dp(12), dp(8), dp(12), dp(8))
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply {
                                topMargin = dp(8)
                            }
                        }
                        root.addView(ctaButton)

                        adView.addView(root)
                        adView.iconView = iconView
                        adView.headlineView = headlineView
                        adView.bodyView = bodyView
                        adView.callToActionView = ctaButton
                        adView
                    },
                    update = { adView ->
                        (adView.headlineView as? TextView)?.text = loadedAd.headline

                        val bodyView = adView.bodyView as? TextView
                        if (loadedAd.body != null) {
                            bodyView?.text = loadedAd.body
                            bodyView?.visibility = View.VISIBLE
                        } else {
                            bodyView?.visibility = View.GONE
                        }

                        val iconView = adView.iconView as? ImageView
                        val iconDrawable = loadedAd.icon?.drawable
                        if (iconDrawable != null) {
                            iconView?.setImageDrawable(iconDrawable)
                            iconView?.visibility = View.VISIBLE
                        } else {
                            iconView?.visibility = View.GONE
                        }

                        val ctaView = adView.callToActionView as? Button
                        if (loadedAd.callToAction != null) {
                            ctaView?.text = loadedAd.callToAction
                            ctaView?.visibility = View.VISIBLE
                        } else {
                            ctaView?.visibility = View.GONE
                        }

                        adView.setNativeAd(loadedAd)
                    }
                )
            }
        }
    }
}


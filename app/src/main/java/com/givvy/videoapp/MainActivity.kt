package com.givvy.videoapp

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions

class MainActivity : ComponentActivity(), IUnityAdsInitializationListener {

    private val unityGameID = "6261625"
    private val testMode = false
    private val adUnitId = "Rewarded_Android"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        UnityAds.initialize(applicationContext, unityGameID, testMode, this)

        setContent {
            WebViewScreen(
                url = "http://givvystyle.gamer.free/",
                onShowAd = { showRewardedAd() }
            )
        }
    }

    override fun onInitializationComplete() {
        loadRewardedAd()
    }

    override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError?, message: String?) {
        Toast.makeText(this, "Ads Init Failed: $message", Toast.LENGTH_SHORT).show()
    }

    private fun loadRewardedAd() {
        UnityAds.load(adUnitId, object : IUnityAdsLoadListener {
            override fun onUnityAdsAdLoaded(placementId: String?) {}
            override fun onUnityAdsFailedToLoad(placementId: String?, error: UnityAds.UnityAdsLoadError?, message: String?) {}
        })
    }

    private fun showRewardedAd() {
        UnityAds.show(this, adUnitId, UnityAdsShowOptions(), object : IUnityAdsShowListener {
            override fun onUnityAdsShowFailure(placementId: String?, error: UnityAds.UnityAdsShowError?, message: String?) {
                loadRewardedAd()
            }
            override fun onUnityAdsShowStart(placementId: String?) {}
            override fun onUnityAdsShowClick(placementId: String?) {}
            override fun onUnityAdsShowComplete(placementId: String?, state: UnityAds.UnityAdsShowCompletionState?) {
                if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                    Toast.makeText(this@MainActivity, "تم احتساب المكافأة!", Toast.LENGTH_SHORT).show()
                }
                loadRewardedAd()
            }
        })
    }
}

class WebAppInterface(private val onShowAd: () -> Unit) {
    @JavascriptInterface
    fun showAd() {
        onShowAd()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(url: String, onShowAd: () -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                addJavascriptInterface(WebAppInterface(onShowAd), "AndroidApp")
                loadUrl(url)
            }
        }
    )
}

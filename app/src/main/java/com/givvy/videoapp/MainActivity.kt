package com.example.givvystyle

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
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
    private val adUnitId = "Rewarded_"
    private val testMode = false // خليه true لو عايز تجرب بإعلانات تجريبية
    private val siteUrl = "https://givvystyle.gamer.free"

    private var webView: WebView? = null
    private var isAdLoaded = false

    private val loadListener = object : IUnityAdsLoadListener {
        override fun onUnityAdsAdLoaded(placementId: String) {
            Log.d("UnityAds", "Ad loaded: $placementId")
            isAdLoaded = true
        }

        override fun onUnityAdsFailedToLoad(
            placementId: String,
            error: UnityAds.UnityAdsLoadError,
            message: String
        ) {
            Log.e("UnityAds", "Failed to load $placementId: $error - $message")
            isAdLoaded = false
        }
    }

    private val showListener = object : IUnityAdsShowListener {
        override fun onUnityAdsShowFailure(
            placementId: String,
            error: UnityAds.UnityAdsShowError,
            message: String
        ) {
            Log.e("UnityAds", "Show failure $placementId: $error - $message")
            isAdLoaded = false
            loadRewardedAd()
        }

        override fun onUnityAdsShowStart(placementId: String) {
            Log.d("UnityAds", "Ad started: $placementId")
        }

        override fun onUnityAdsShowClick(placementId: String) {
            Log.d("UnityAds", "Ad clicked: $placementId")
        }

        override fun onUnityAdsShowComplete(
            placementId: String,
            state: UnityAds.UnityAdsShowCompletionState
        ) {
            Log.d("UnityAds", "Ad completed: $placementId - $state")
            isAdLoaded = false
            // تحميل الإعلان التالي فوراً عشان يبقى جاهز للجولة اللي بعدها
            loadRewardedAd()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // تهيئة Unity Ads
        UnityAds.initialize(applicationContext, unityGameID, testMode, this)

        // التعامل مع زر الرجوع داخل الموقع
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView?.canGoBack() == true) {
                    webView?.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        setContent {
            WebViewScreen()
        }
    }

    override fun onInitializationComplete() {
        Log.d("UnityAds", "Unity Ads Initialization Complete")
        loadRewardedAd()
    }

    override fun onInitializationFailed(
        error: UnityAds.UnityAdsInitializationError?,
        message: String?
    ) {
        Log.e("UnityAds", "Initialization Failed: $error - $message")
    }

    private fun loadRewardedAd() {
        UnityAds.load(adUnitId, loadListener)
    }

    private fun showRewardedAd() {
        runOnUiThread {
            if (isAdLoaded) {
                UnityAds.show(this, adUnitId, UnityAdsShowOptions(), showListener)
            } else {
                Toast.makeText(this, "جاري تجهيز الإعلان...", Toast.LENGTH_SHORT).show()
                loadRewardedAd()
            }
        }
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun showAd() {
            showRewardedAd()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Composable
    fun WebViewScreen() {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        // منع فتح النوافذ المنبثقة (Popups) نهائياً
                        setSupportMultipleWindows(false)
                        javaScriptCanOpenWindowsAutomatically = false
                    }

                    // ربط الجافاسكريبت مع Unity Ads
                    addJavascriptInterface(WebAppInterface(), "AndroidApp")

                    // منع التحويلات الإعلانية الخارجية (Redirects)
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString() ?: return false
                            return if (url.contains("givvystyle.gamer.free")) {
                                false // اسمح بالتصفح داخل موقعك فقط
                            } else {
                                Log.d("AdBlock", "Blocked redirect: $url")
                                true // ابلوك أي تحويل إعلاني خارجي
                            }
                        }
                    }

                    webChromeClient = WebChromeClient()

                    loadUrl(siteUrl)
                    webView = this
                }
            }
        )
    }
}

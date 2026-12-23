package com.rankpulse.mobile

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var offlinePanel: View
    private lateinit var skeletonPanel: View
    private var skeletonGeneration = 0
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var statusDot: View
    private lateinit var connectionStatus: TextView
    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var connectivityManager: ConnectivityManager
    private var offlinePanelVisible = false
    private var offlineToastShown = false
    private var callbackRegistered = false
    private var currentDestination = DEST_HOME
    private var syncingNavigation = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onLost(network: Network) {
            runOnUiThread { updateNetworkState(hasInternetConnection()) }
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            runOnUiThread { updateNetworkState(hasInternetConnection()) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val root = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        offlinePanel = findViewById(R.id.offlinePanel)
        skeletonPanel = findViewById(R.id.skeletonPanel)
        statusDot = findViewById(R.id.statusDot)
        connectionStatus = findViewById(R.id.connectionStatus)
        bottomNavigation = findViewById(R.id.bottomNavigation)
        findViewById<MaterialButton>(R.id.retryButton).setOnClickListener {
            if (hasInternetConnection()) {
                hideOfflinePanel()
                navigateTo(currentDestination)
            } else {
                showOfflinePanel(showToast = true)
            }
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean {
                val uri = request.url
                if (uri.host == WEBSITE_HOST) return false
                startActivity(Intent(Intent.ACTION_VIEW, uri))
                return true
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                showSkeleton()
            }

            override fun onPageFinished(view: WebView, url: String) {
                applyNativeWebShell(view)
                syncNavigationWithUrl(url)
                waitForWebContentReady()
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (request.isForMainFrame) {
                    runOnUiThread {
                        hideSkeleton()
                        showOfflinePanel(showToast = true)
                    }
                }
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            if (syncingNavigation) return@setOnItemSelectedListener true
            val destination = when (item.itemId) {
                R.id.nav_home -> DEST_HOME
                R.id.nav_overview -> DEST_OVERVIEW
                R.id.nav_monitors -> DEST_MONITORS
                R.id.nav_history -> DEST_HISTORY
                R.id.nav_alerts -> DEST_ALERTS
                else -> DEST_HOME
            }
            currentDestination = destination
            navigateTo(destination)
            true
        }

        currentDestination = savedInstanceState?.getString(STATE_DESTINATION) ?: DEST_HOME
        syncingNavigation = true
        bottomNavigation.selectedItemId = menuIdFor(currentDestination)
        syncingNavigation = false
        val restored = savedInstanceState?.let { webView.restoreState(it) } != null
        if (!hasInternetConnection()) {
            showOfflinePanel(showToast = true)
        } else if (!restored) {
            navigateTo(currentDestination)
        }

        onBackPressedDispatcher.addCallback(this) {
            if (webView.canGoBack() && !offlinePanelVisible) webView.goBack() else finish()
        }
    }

    override fun onStart() {
        super.onStart()
        if (!callbackRegistered) {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
            callbackRegistered = true
        }
        updateNetworkState(hasInternetConnection())
    }

    override fun onStop() {
        if (callbackRegistered) {
            connectivityManager.unregisterNetworkCallback(networkCallback)
            callbackRegistered = false
        }
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_DESTINATION, currentDestination)
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }

    private fun navigateTo(destination: String) {
        if (!hasInternetConnection()) {
            showOfflinePanel(showToast = true)
            return
        }

        hideOfflinePanel()
        showSkeleton()
        if (destination == DEST_HOME) {
            if (webView.url != HOME_URL) webView.loadUrl(HOME_URL) else waitForWebContentReady()
            return
        }

        val route = when (destination) {
            DEST_MONITORS -> "monitors"
            DEST_HISTORY -> "history"
            DEST_ALERTS -> "alerts"
            else -> "overview"
        }
        val dashboardUrl = "$DASHBOARD_URL#$route"
        if (webView.url?.startsWith(DASHBOARD_URL) == true) {
            webView.evaluateJavascript("window.location.hash = ${org.json.JSONObject.quote(route)};", null)
            waitForWebContentReady()
        } else {
            webView.loadUrl(dashboardUrl)
        }
    }

    private fun syncNavigationWithUrl(url: String) {
        val uri = android.net.Uri.parse(url)
        val destination = if (!uri.path.orEmpty().startsWith("/dashboard")) {
            DEST_HOME
        } else {
            when (uri.fragment) {
                "monitors" -> DEST_MONITORS
                "history" -> DEST_HISTORY
                "alerts" -> DEST_ALERTS
                else -> DEST_OVERVIEW
            }
        }
        currentDestination = destination
        val itemId = menuIdFor(destination)
        if (bottomNavigation.selectedItemId != itemId) {
            syncingNavigation = true
            bottomNavigation.selectedItemId = itemId
            syncingNavigation = false
        }
    }

    private fun applyNativeWebShell(view: WebView) {
        val script = """
            (function() {
              var style = document.getElementById('rankpulse-native-shell');
              if (!style) {
                style = document.createElement('style');
                style.id = 'rankpulse-native-shell';
                document.head.appendChild(style);
              }
              style.textContent = '.app-layout > .sidebar, .app-layout > .sidebar-overlay, .app-layout .topbar, header.nav { display: none !important; } .app-layout .main-layout { margin-left: 0 !important; min-height: 0 !important; } .app-layout .main-content { padding-top: 16px !important; }';
            })();
        """.trimIndent()
        view.evaluateJavascript(script, null)
    }

    private fun menuIdFor(destination: String): Int = when (destination) {
        DEST_OVERVIEW -> R.id.nav_overview
        DEST_MONITORS -> R.id.nav_monitors
        DEST_HISTORY -> R.id.nav_history
        DEST_ALERTS -> R.id.nav_alerts
        else -> R.id.nav_home
    }

    private fun updateNetworkState(available: Boolean) {
        setConnectionStatus(available)
        if (available) {
            offlineToastShown = false
            if (offlinePanelVisible) {
                hideOfflinePanel()
                navigateTo(currentDestination)
            }
        } else {
            showOfflinePanel(showToast = true)
        }
    }

    private fun hasInternetConnection(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun loadHomePage() {
        webView.visibility = View.VISIBLE
        progressBar.visibility = View.VISIBLE
        progressBar.progress = 0
        webView.loadUrl(HOME_URL)
    }

    private fun showSkeleton() {
        skeletonGeneration += 1
        skeletonPanel.alpha = 1f
        skeletonPanel.visibility = View.VISIBLE
    }

    private fun hideSkeleton() {
        skeletonGeneration += 1
        skeletonPanel.visibility = View.GONE
        skeletonPanel.alpha = 1f
    }

    private fun waitForWebContentReady() {
        val generation = skeletonGeneration
        fun checkForLoadingState(attempt: Int) {
            if (isFinishing || isDestroyed || generation != skeletonGeneration) return
            webView.evaluateJavascript(
                """(function(){var p=document.querySelector(".page:not([hidden])");return !!p && p.innerText.indexOf("Loading") >= 0;})()""",
            ) { result ->
                if (result == "true" && attempt < 10) {
                    mainHandler.postDelayed({ checkForLoadingState(attempt + 1) }, 250)
                } else {
                    mainHandler.postDelayed({
                        if (generation == skeletonGeneration) hideSkeleton()
                    }, 180)
                }
            }
        }
        mainHandler.postDelayed({ checkForLoadingState(0) }, 120)
    }
    private fun showOfflinePanel(showToast: Boolean) {
        setConnectionStatus(false)
        offlinePanelVisible = true
        webView.visibility = View.GONE
        progressBar.visibility = View.GONE
        offlinePanel.visibility = View.VISIBLE
        if (showToast && !offlineToastShown) {
            Toast.makeText(this, R.string.no_internet_toast, Toast.LENGTH_LONG).show()
            offlineToastShown = true
        }
    }

    private fun hideOfflinePanel() {
        setConnectionStatus(true)
        offlinePanelVisible = false
        offlinePanel.visibility = View.GONE
        webView.visibility = View.VISIBLE
    }

    private fun setConnectionStatus(online: Boolean) {
        statusDot.setBackgroundResource(
            if (online) R.drawable.status_dot_background else R.drawable.status_dot_offline_background,
        )
        connectionStatus.setText(if (online) R.string.status_live else R.string.status_offline)
        connectionStatus.setBackgroundResource(
            if (online) R.drawable.status_badge_live_background else R.drawable.status_badge_offline_background,
        )
        connectionStatus.setTextColor(
            getColor(if (online) R.color.status_success else R.color.status_offline),
        )
    }

    private companion object {
        const val WEBSITE_HOST = "rankpulse-api.whitebush-33c646e4.francecentral.azurecontainerapps.io"
        const val HOME_URL = "https://$WEBSITE_HOST/"
        const val DASHBOARD_URL = "https://$WEBSITE_HOST/dashboard"
        const val STATE_DESTINATION = "current_destination"
        const val DEST_HOME = "home"
        const val DEST_OVERVIEW = "overview"
        const val DEST_MONITORS = "monitors"
        const val DEST_HISTORY = "history"
        const val DEST_ALERTS = "alerts"
    }
}

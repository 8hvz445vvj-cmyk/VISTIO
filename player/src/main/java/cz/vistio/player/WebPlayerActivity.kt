package cz.vistio.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import cz.vistio.domain.isAllowedPage

/**
 * Zobrazí oficiální stránku stanice beze změn. Přehrávač, přihlášení, reklamy
 * i DRM obstarává stránka sama. Vistio jen blokuje odchod mimo web stanice.
 */
class WebPlayerActivity : ComponentActivity() {
    private lateinit var root: FrameLayout
    private var webView: WebView? = null
    private var cursor: CursorView? = null
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var allowed: List<String> = emptyList()
    private val hideCursor = Runnable { cursor?.visibility = View.GONE }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        allowed = intent.getStringArrayExtra(EXTRA_DOMAINS)?.toList().orEmpty()
        if (!isAllowedPage(url, allowed)) {
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val web = runCatching { WebView(this) }.getOrNull()
        if (web == null) {
            Toast.makeText(this, R.string.web_unavailable, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        webView = web
        root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)
        root.addView(web, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        if (packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) {
            cursor = CursorView(this).also {
                it.elevation = 100f
                it.isFocusable = false
                root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            }
            root.post {
                cursor?.apply {
                    cursorX = root.width / 2f
                    cursorY = root.height / 2f
                    invalidate()
                }
            }
        }
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            javaScriptCanOpenWindowsAutomatically = false
            allowFileAccess = false
            allowContentAccess = false
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.webViewClient = client
        web.webChromeClient = chrome
        onBackPressedDispatcher.addCallback(this, back)
        web.loadUrl(url)
        Toast.makeText(
            this,
            if (cursor != null) R.string.hint_remote else R.string.hint_touch,
            Toast.LENGTH_LONG,
        ).show()
    }

    private val client = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val scheme = request.url.scheme
            // Odkazy do jiných aplikací se neotevírají.
            if (scheme != "https" && scheme != "http") return true
            // Vnořené rámce (přehrávač, reklamy) zůstávají beze změny.
            if (!request.isForMainFrame || isAllowedPage(request.url.toString(), allowed)) return false
            Toast.makeText(this@WebPlayerActivity, R.string.blocked_redirect, Toast.LENGTH_SHORT).show()
            return true
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            Toast.makeText(this@WebPlayerActivity, R.string.web_crashed, Toast.LENGTH_LONG).show()
            finish()
            return true
        }
    }

    private val chrome = object : WebChromeClient() {
        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            if (fullscreenView != null) {
                callback.onCustomViewHidden()
                return
            }
            fullscreenView = view
            fullscreenCallback = callback
            root.addView(view, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            cursor?.visibility = View.GONE
            systemBars(visible = false)
        }

        override fun onHideCustomView() {
            leaveFullscreen()
        }

        override fun onPermissionRequest(request: PermissionRequest) {
            // Povolí se jen identifikátor pro chráněné přehrávání, nikdy kamera ani mikrofon.
            val drm = PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
            if (drm in request.resources && isAllowedPage(request.origin.toString(), allowed)) {
                request.grant(arrayOf(drm))
            } else {
                request.deny()
            }
        }
    }

    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            val web = webView
            when {
                fullscreenView != null -> leaveFullscreen()
                web != null && web.canGoBack() -> web.goBack()
                else -> finish()
            }
        }
    }

    private fun leaveFullscreen() {
        val view = fullscreenView ?: return
        fullscreenView = null
        root.removeView(view)
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        systemBars(visible = true)
    }

    private fun systemBars(visible: Boolean) {
        val controller = WindowCompat.getInsetsController(window, root)
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    /** Na televizi: šipky hýbou ukazatelem, OK klepne, na okraji se stránka posouvá. */
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val pointer = cursor ?: return super.dispatchKeyEvent(event)
        val dx: Int
        val dy: Int
        var click = false
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> { dx = -1; dy = 0 }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { dx = 1; dy = 0 }
            KeyEvent.KEYCODE_DPAD_UP -> { dx = 0; dy = -1 }
            KeyEvent.KEYCODE_DPAD_DOWN -> { dx = 0; dy = 1 }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { dx = 0; dy = 0; click = true }
            else -> return super.dispatchKeyEvent(event)
        }
        if (event.action != KeyEvent.ACTION_DOWN) return true

        val wasHidden = pointer.visibility != View.VISIBLE
        pointer.visibility = View.VISIBLE
        pointer.removeCallbacks(hideCursor)
        pointer.postDelayed(hideCursor, CURSOR_TIMEOUT_MS)

        if (click) {
            if (!wasHidden && event.repeatCount == 0) tap(pointer.cursorX, pointer.cursorY)
            return true
        }
        val step = resources.displayMetrics.density * (16 + minOf(event.repeatCount, 10) * 4)
        val width = root.width.toFloat()
        val height = root.height.toFloat()
        val newY = pointer.cursorY + dy * step
        if (fullscreenView == null && (newY < 0 || newY > height)) {
            webView?.scrollBy(0, (dy * step * 2).toInt())
        }
        pointer.cursorX = (pointer.cursorX + dx * step).coerceIn(0f, width - 1)
        pointer.cursorY = newY.coerceIn(0f, height - 1)
        pointer.invalidate()
        return true
    }

    private fun tap(x: Float, y: Float) {
        val time = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN to 0L, MotionEvent.ACTION_UP to 60L).forEach { (action, delay) ->
            val motion = MotionEvent.obtain(time, time + delay, action, x, y, 0)
            motion.source = InputDevice.SOURCE_TOUCHSCREEN
            root.dispatchTouchEvent(motion)
            motion.recycle()
        }
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
    }

    override fun onPause() {
        webView?.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onDestroy() {
        webView?.let {
            (it.parent as? FrameLayout)?.removeView(it)
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_URL = "url"
        private const val EXTRA_DOMAINS = "domains"
        private const val CURSOR_TIMEOUT_MS = 5_000L

        fun intent(context: Context, url: String, allowedDomains: List<String>): Intent =
            Intent(context, WebPlayerActivity::class.java)
                .putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_DOMAINS, allowedDomains.toTypedArray())
    }
}

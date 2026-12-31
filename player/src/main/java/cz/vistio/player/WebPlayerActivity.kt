package cz.vistio.player

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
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
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.isAllowedPage
import cz.vistio.storage.UserStore

/**
 * Otevře oficiální stránku stanice a její vlastní přehrávač roztáhne přes obrazovku
 * (obdoba tlačítka „celá obrazovka“). Stream se nevytahuje; přihlášení, reklamy
 * v přehrávači i DRM obstarává stránka.
 */
class WebPlayerActivity : ComponentActivity() {
    private lateinit var root: FrameLayout
    private var webView: WebView? = null
    private var cursor: CursorView? = null
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var allowed: List<String> = emptyList()
    private lateinit var store: UserStore
    private var ids: List<String> = emptyList()
    private var names: List<String> = emptyList()
    private var urls: List<String> = emptyList()
    private var domains: List<String> = emptyList()
    private var index = 0

    /** Chce uživatel jen přehrávač? */
    private var wantPlayer = false
    /** Vyplňuje právě přehrávač obrazovku? */
    private var playerShown = false
    private var usePointer = false
    /** Uživatel chce přehrávač i přes rozpoznané okno na stránce. */
    private var forcePlayer = false
    private var okDown = false
    private var okLong = false
    private var menu: AlertDialog? = null
    private var loading: LoadingView? = null
    private var loadingSince = 0L
    private var stateSince = 0L
    private var lastState = ""
    private val script by lazy { assets.open("vistio.js").bufferedReader().use { it.readText() } }
    private val poll = object : Runnable {
        override fun run() {
            tick()
            webView?.postDelayed(this, if (loading?.visibility == View.VISIBLE) FAST_POLL_MS else POLL_MS)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = UserStore(this)
        ids = list(EXTRA_IDS)
        names = list(EXTRA_NAMES)
        urls = list(EXTRA_URLS)
        domains = list(EXTRA_DOMAINS)
        index = (savedInstanceState?.getInt(STATE_INDEX) ?: intent.getIntExtra(EXTRA_INDEX, 0))
            .coerceIn(0, maxOf(urls.size - 1, 0))
        wantPlayer = ids.isNotEmpty()
        val url = urls.getOrNull(index).orEmpty()
        allowed = allowedFor(index)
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
        if (wantPlayer) {
            loading = LoadingView(this).also {
                it.elevation = 50f
                root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            }
        }
        val tv = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        if (tv) {
            cursor = CursorView(this).also {
                it.elevation = 100f
                it.isFocusable = false
                it.visibility = View.GONE
                root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            }
            root.post {
                cursor?.apply {
                    cursorX = root.width / 2f
                    cursorY = root.height / 2f
                }
            }
        } else {
            // Telefon nemá dlouhé OK, nabídku otevírá tlačítko v rohu.
            val button = TextView(this).apply {
                text = "⋮"
                textSize = 24f
                setTextColor(Color.WHITE)
                setBackgroundColor(0x88000000.toInt())
                gravity = Gravity.CENTER
                elevation = 100f
                contentDescription = getString(R.string.menu_title)
                setOnClickListener { showMenu() }
            }
            val size = (44 * resources.displayMetrics.density).toInt()
            root.addView(button, FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.END))
            if (wantPlayer) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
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
            // Přehrávač stanice se smí spustit sám po otevření kanálu.
            mediaPlaybackRequiresUserGesture = false
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.webViewClient = client
        web.webChromeClient = chrome
        onBackPressedDispatcher.addCallback(this, back)
        systemBars(visible = false)
        open(index)
        if (tv) {
            Toast.makeText(
                this,
                if (wantPlayer) R.string.hint_player else R.string.hint_page,
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun list(key: String): List<String> = intent.getStringArrayExtra(key)?.toList().orEmpty()

    private fun allowedFor(position: Int): List<String> =
        domains.getOrNull(position).orEmpty().split(',').filter { it.isNotEmpty() }

    private fun open(position: Int) {
        index = position
        allowed = allowedFor(position)
        val url = urls[position]
        if (!isAllowedPage(url, allowed)) return
        playerShown = false
        forcePlayer = false
        ids.getOrNull(position)?.let(store::addHistory)
        if (wantPlayer) showLoading(names.getOrNull(position).orEmpty())
        webView?.loadUrl(url)
    }

    private fun showLoading(name: String) {
        loading?.show(name)
        loadingSince = SystemClock.uptimeMillis()
        stateSince = loadingSince
        lastState = ""
    }

    private fun hideLoading() {
        loading?.visibility = View.GONE
    }

    /** Clonu s názvem kanálu odkryjeme, až je co ukázat. */
    private fun updateLoading(state: String) {
        val now = SystemClock.uptimeMillis()
        if (state != lastState) {
            lastState = state
            stateSince = now
        }
        if (loading?.visibility != View.VISIBLE) return
        val steady = now - stateSince
        val done = state == "ready" ||
            (state == "player" && steady > PLAYER_GRACE_MS) ||
            (state == "user" && steady > USER_GRACE_MS) ||
            now - loadingSince > LOADING_LIMIT_MS
        if (done) hideLoading()
    }

    private fun switchChannel(step: Int) {
        if (ids.size < 2) return
        leaveFullscreen()
        val next = Math.floorMod(index + step, urls.size)
        Toast.makeText(this, names.getOrNull(next).orEmpty(), Toast.LENGTH_SHORT).show()
        open(next)
    }

    /** Pravidelně drží přehrávač přes celou obrazovku (stránky se mění za běhu). */
    private fun tick() {
        val web = webView ?: return
        val call = "window.__vistio.tick($wantPlayer, $forcePlayer, '${store.cookieMode}')"
        web.evaluateJavascript("$script;$call") {
            val state = it.trim('"')
            playerShown = state == "player" || state == "ready"
            updateLoading(state)
        }
    }

    private fun showMenu() {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        if (ids.isNotEmpty()) {
            items += getString(R.string.menu_player) to {
                wantPlayer = true
                forcePlayer = true
                usePointer = false
                cursor?.visibility = View.GONE
                tick()
            }
            items += getString(R.string.menu_next) to { switchChannel(1) }
            items += getString(R.string.menu_previous) to { switchChannel(-1) }
            val id = ids[index]
            val label = if (id in store.favorites()) R.string.menu_unfavorite else R.string.menu_favorite
            items += getString(label) to {
                store.toggleFavorite(id)
                Unit
            }
        }
        items += getString(R.string.menu_page) to {
            wantPlayer = false
                forcePlayer = false
            usePointer = false
            cursor?.visibility = View.GONE
            leaveFullscreen()
            tick()
        }
        if (cursor != null) {
            items += getString(R.string.menu_pointer) to {
                wantPlayer = false
                forcePlayer = false
                usePointer = true
                hideLoading()
                cursor?.visibility = View.VISIBLE
                tick()
            }
        }
        items += getString(R.string.menu_reload) to {
            playerShown = false
            webView?.reload()
            Unit
        }
        menu?.dismiss()
        menu = AlertDialog.Builder(this)
            .setTitle(names.getOrNull(index) ?: getString(R.string.menu_title))
            .setItems(items.map { it.first }.toTypedArray()) { _, which -> items[which].second() }
            .show()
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
            val start = Uri.parse(urls.getOrNull(index).orEmpty()).path.orEmpty().trimEnd('/')
            val here = Uri.parse(web?.url.orEmpty()).path.orEmpty().trimEnd('/')
            when {
                fullscreenView != null -> leaveFullscreen()
                loading?.visibility == View.VISIBLE -> finish()
                // Zpět po přihlášení nebo proklikání; jinak rovnou do Vistia.
                !playerShown && web != null && here != start && web.canGoBack() -> web.goBack()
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

    /**
     * Ovladač: při přehrávání nahoru/dolů přepíná kanály a OK pozastaví.
     * Na stránce šipky skáčou mezi prvky. Podržení OK otevře nabídku.
     */
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code == KeyEvent.KEYCODE_MENU) {
            if (event.action == KeyEvent.ACTION_UP) showMenu()
            return true
        }
        if (cursor == null) return super.dispatchKeyEvent(event)
        if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (event.repeatCount == 0) {
                    okDown = true
                    okLong = false
                } else if (okDown && !okLong) {
                    okLong = true
                    showMenu()
                }
            } else if (event.action == KeyEvent.ACTION_UP && okDown) {
                okDown = false
                if (!okLong) click()
            }
            return true
        }
        val direction = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> "left"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "right"
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> "up"
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> "down"
            else -> return super.dispatchKeyEvent(event)
        }
        val down = event.action == KeyEvent.ACTION_DOWN
        if (usePointer) {
            if (down) movePointer(direction, event.repeatCount)
            return true
        }
        if (playerShown || fullscreenView != null) {
            // Vlevo a vpravo dostane přehrávač stanice (posun v čase, pokud ho umí).
            if (direction == "left" || direction == "right") return super.dispatchKeyEvent(event)
            if (down && event.repeatCount == 0) switchChannel(if (direction == "up") 1 else -1)
            return true
        }
        if (down) webView?.evaluateJavascript("window.__vistio && window.__vistio.move('$direction')", null)
        return true
    }

    private fun click() {
        val web = webView ?: return
        if (loading?.visibility == View.VISIBLE) return
        val pointer = cursor
        when {
            usePointer && pointer != null -> tap(pointer.cursorX, pointer.cursorY)
            playerShown || fullscreenView != null -> tap(root.width / 2f, root.height / 2f)
            else -> web.evaluateJavascript("window.__vistio ? window.__vistio.point() : ''") { result ->
                val parts = result.trim('"').split(',').mapNotNull { it.toFloatOrNull() }
                if (parts.size == 2) {
                    tap(web.left + parts[0] * web.width, web.top + parts[1] * web.height)
                }
            }
        }
    }

    private fun movePointer(direction: String, repeat: Int) {
        val pointer = cursor ?: return
        val step = resources.displayMetrics.density * (16 + minOf(repeat, 10) * 4)
        val width = root.width.toFloat()
        val height = root.height.toFloat()
        val dx = when (direction) { "left" -> -step; "right" -> step; else -> 0f }
        val dy = when (direction) { "up" -> -step; "down" -> step; else -> 0f }
        val newY = pointer.cursorY + dy
        if (newY < 0 || newY > height) webView?.scrollBy(0, (dy * 2).toInt())
        pointer.cursorX = (pointer.cursorX + dx).coerceIn(0f, width - 1)
        pointer.cursorY = newY.coerceIn(0f, height - 1)
        pointer.invalidate()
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
        webView?.let {
            it.onResume()
            it.removeCallbacks(poll)
            it.postDelayed(poll, FAST_POLL_MS)
        }
    }

    override fun onPause() {
        webView?.removeCallbacks(poll)
        webView?.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_INDEX, index)
    }

    override fun onDestroy() {
        menu?.dismiss()
        webView?.let {
            (it.parent as? FrameLayout)?.removeView(it)
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_IDS = "ids"
        private const val EXTRA_NAMES = "names"
        private const val EXTRA_URLS = "urls"
        private const val EXTRA_DOMAINS = "domains"
        private const val EXTRA_INDEX = "index"
        private const val STATE_INDEX = "index"
        private const val POLL_MS = 1_000L
        private const val FAST_POLL_MS = 250L
        private const val PLAYER_GRACE_MS = 3_000L
        private const val USER_GRACE_MS = 2_500L
        private const val LOADING_LIMIT_MS = 20_000L

        /** Živé kanály: jen přehrávač, šipkami se přepíná mezi nimi. */
        fun channels(
            context: Context,
            channels: List<LiveChannel>,
            index: Int,
            allowedDomains: (LiveChannel) -> List<String>,
        ): Intent = Intent(context, WebPlayerActivity::class.java)
            .putExtra(EXTRA_IDS, channels.map { it.id }.toTypedArray())
            .putExtra(EXTRA_NAMES, channels.map { it.name }.toTypedArray())
            .putExtra(EXTRA_URLS, channels.map { it.pageUrl }.toTypedArray())
            .putExtra(EXTRA_DOMAINS, channels.map { allowedDomains(it).joinToString(",") }.toTypedArray())
            .putExtra(EXTRA_INDEX, index)

        /** Obyčejná stránka stanice (například TV program). */
        fun page(context: Context, url: String, allowedDomains: List<String>): Intent =
            Intent(context, WebPlayerActivity::class.java)
                .putExtra(EXTRA_URLS, arrayOf(url))
                .putExtra(EXTRA_DOMAINS, arrayOf(allowedDomains.joinToString(",")))
    }
}

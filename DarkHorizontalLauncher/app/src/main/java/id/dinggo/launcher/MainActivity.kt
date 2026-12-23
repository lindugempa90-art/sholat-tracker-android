package id.dinggo.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import androidx.viewpager.widget.ViewPager
import androidx.viewpager.widget.PagerAdapter

data class LaunchApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("launcher_settings", MODE_PRIVATE) }
    private val isDarkTheme get() = prefs.getBoolean("dark_mode", true)
    private val bg get() = if (isDarkTheme) Color.rgb(16, 18, 24) else Color.rgb(246, 247, 251)
    private val panel get() = if (isDarkTheme) Color.rgb(30, 34, 43) else Color.rgb(255, 255, 255)
    private val accent get() = if (isDarkTheme) Color.rgb(190, 177, 255) else Color.rgb(91, 76, 180)
    private val primaryText get() = if (isDarkTheme) Color.rgb(245, 245, 250) else Color.rgb(28, 29, 35)
    private val secondaryText get() = if (isDarkTheme) Color.rgb(190, 192, 202) else Color.rgb(95, 98, 110)
    private val mutedText get() = if (isDarkTheme) Color.rgb(135, 139, 151) else Color.rgb(125, 128, 140)
    private val hidden get() = prefs.getStringSet("hidden_apps", emptySet())?.toMutableSet() ?: mutableSetOf()
    private val favorites get() = prefs.getStringSet("favorite_apps", emptySet())?.toMutableSet() ?: mutableSetOf()
    private lateinit var root: LinearLayout
    private lateinit var pager: ViewPager
    private var allApps: List<LaunchApp> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        updateSystemBars()
        loadApps()
        showHome()
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) {
            loadApps()
            if (::pager.isInitialized) pager.adapter = DrawerAdapter("")
        }
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        allApps = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull {
                try { LaunchApp(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, it.loadIcon(packageManager)) }
                catch (_: Exception) { null }
            }
            .filter { it.packageName != packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun baseLayout(): GestureLayout = GestureLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(28), dp(22), dp(18))
        setBackgroundColor(bg)
    }

    private fun showHome() {
        root = baseLayout().apply { onSwipeUp = { showDrawer() } }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(TextView(this).apply {
            text = "HOME"
            textSize = 12f
            letterSpacing = .18f
            setTextColor(secondaryText)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(actionButton(if (isDarkTheme) "☀ Terang" else "☾ Gelap") {
            prefs.edit().putBoolean("dark_mode", !isDarkTheme).apply()
            showHome()
        }, LinearLayout.LayoutParams(-2, dp(42)))
        root.addView(top, marginParams(-1, dp(44), 0, 18))

        val clockCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(20))
            background = rounded(panel, 28)
        }
        clockCard.addView(TextView(this).apply {
            text = "Selamat datang"
            textSize = 13f
            setTextColor(secondaryText)
        })
        clockCard.addView(TextView(this).apply {
            text = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            textSize = 58f
            setTextColor(primaryText)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }, marginParams(-1, -2, 0, 0))
        clockCard.addView(TextView(this).apply {
            text = java.text.SimpleDateFormat("EEEE, d MMMM yyyy", java.util.Locale("id", "ID")).format(java.util.Date())
            textSize = 14f
            setTextColor(secondaryText)
        })
        root.addView(clockCard, marginParams(-1, dp(168), 0, 18))

        root.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "APLIKASI FAVORIT"
            textSize = 11f
            letterSpacing = .14f
            setTextColor(secondaryText)
            typeface = Typeface.DEFAULT_BOLD
        }, marginParams(-1, -2, 0, 12))
        val pinned = favorites
        val homeApps = if (pinned.isEmpty()) allApps.filter { it.packageName !in hidden }.take(4)
            else allApps.filter { it.packageName in pinned && it.packageName !in hidden }.take(4)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = rounded(panel, 26)
        }
        homeApps.forEach { row.addView(appTile(it, false), LinearLayout.LayoutParams(0, dp(96), 1f)) }
        root.addView(row, marginParams(-1, dp(112), 0, 16))

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        actions.addView(actionButton("Aplikasi") { showDrawer() }, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(actionButton("Favorit") { showFavoriteManager() }, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(actionButton("Kelola") { showHideManager() }, LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(actions)
        root.addView(TextView(this).apply {
            text = "Geser ke atas untuk membuka aplikasi"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(mutedText)
        }, marginParams(-1, dp(30), 0, 0))
        displayRoot(root, -dp(20))
    }
    private fun showDrawer() {
        root = baseLayout().apply {
            onSwipeDown = { showHome() }
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        header.addView(TextView(this).apply {
            text = "Aplikasi"; textSize = 25f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(actionButton("Sembunyikan") { showHideManager() }, LinearLayout.LayoutParams(-2, dp(42)))
        root.addView(header, marginParams(-1, -2, 0, 14))
        val search = EditText(this).apply {
            hint = "Cari aplikasi"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            textSize = 15f; setSingleLine(true); setPadding(dp(14), 0, dp(14), 0)
            background = rounded(panel, 16)
        }
        root.addView(search, marginParams(-1, dp(48), 0, 12))
        pager = ViewPager(this).apply { adapter = DrawerAdapter("") }
        root.addView(pager, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "Geser kiri / kanan untuk berpindah halaman"
            textSize = 11f; setTextColor(Color.GRAY); gravity = Gravity.CENTER
        }, marginParams(-1, dp(30), 0, 0))
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                pager.adapter = DrawerAdapter(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        displayRoot(root, dp(24))
    }

    private inner class DrawerAdapter(private val query: String) : PagerAdapter() {
        private val visible = allApps.filter { it.packageName !in hidden && it.label.contains(query, true) }
        private val pages = visible.chunked(20)
        override fun getCount() = maxOf(1, pages.size)
        override fun isViewFromObject(view: View, obj: Any) = view === obj
        override fun instantiateItem(container: ViewGroup, position: Int): Any {
            val grid = GridLayout(this@MainActivity).apply { columnCount = 4; rowCount = 5 }
            val apps = pages.getOrNull(position).orEmpty()
            for (i in 0 until 20) {
                val tile = if (i < apps.size) appTile(apps[i], true) else View(this@MainActivity)
                grid.addView(tile, GridLayout.LayoutParams().apply {
                    width = 0; height = dp(92)
                    columnSpec = GridLayout.spec(i % 4, 1f)
                    rowSpec = GridLayout.spec(i / 4)
                    setMargins(dp(2), dp(3), dp(2), dp(3))
                })
            }
            container.addView(grid, ViewGroup.LayoutParams(-1, -1))
            return grid
        }
        override fun destroyItem(container: ViewGroup, position: Int, obj: Any) { container.removeView(obj as View) }
    }

    private fun appTile(app: LaunchApp, compact: Boolean): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(3), dp(4), dp(3), dp(4))
            isClickable = true; isFocusable = true
            setOnClickListener {
                try { startActivity(packageManager.getLaunchIntentForPackage(app.packageName)) }
                catch (_: Exception) { Toast.makeText(this@MainActivity, "Aplikasi tidak dapat dibuka", Toast.LENGTH_SHORT).show() }
            }
            addView(ImageView(this@MainActivity).apply { setImageDrawable(app.icon) },
                LinearLayout.LayoutParams(dp(if (compact) 42 else 48), dp(if (compact) 42 else 48)))
            addView(TextView(this@MainActivity).apply {
                text = app.label; textSize = if (compact) 10f else 11f
                setTextColor(Color.WHITE); gravity = Gravity.CENTER; maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }, marginParams(-1, -2, 0, 4))
        }
    }

    private fun showFavoriteManager() {
        root = baseLayout()
        root.addView(TextView(this).apply {
            text = "Atur aplikasi favorit"; textSize = 24f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }, marginParams(-1, -2, 0, 6))
        root.addView(TextView(this).apply {
            text = "Pilih maksimal 4 aplikasi untuk ditampilkan di layar utama."
            textSize = 12f; setTextColor(Color.LTGRAY)
        }, marginParams(-1, -2, 0, 14))
        val selected = favorites
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        allApps.filter { it.packageName !in hidden }.forEach { app ->
            list.addView(CheckBox(this).apply {
                text = app.label; textSize = 14f; setTextColor(Color.WHITE)
                buttonTintList = android.content.res.ColorStateList.valueOf(accent)
                isChecked = app.packageName in selected
                setOnCheckedChangeListener { _, checked ->
                    if (checked) {
                        if (selected.size >= 4) {
                            isChecked = false
                            Toast.makeText(this@MainActivity, "Maksimal 4 aplikasi favorit", Toast.LENGTH_SHORT).show()
                        } else {
                            selected.add(app.packageName)
                        }
                    } else {
                        selected.remove(app.packageName)
                    }
                    prefs.edit().putStringSet("favorite_apps", selected.toSet()).apply()
                }
            }, marginParams(-1, dp(48), 0, 2))
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(actionButton("Selesai") { showHome() }, marginParams(-1, dp(48), 0, 10))
        displayRoot(root, dp(12))
    }

    private fun showHideManager() {
        root = baseLayout()
        root.addView(TextView(this).apply {
            text = "Kelola aplikasi"; textSize = 24f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }, marginParams(-1, -2, 0, 6))
        root.addView(TextView(this).apply {
            text = "Centang aplikasi yang ingin disembunyikan."
            textSize = 12f; setTextColor(Color.LTGRAY)
        }, marginParams(-1, -2, 0, 14))
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        allApps.forEach { app ->
            list.addView(CheckBox(this).apply {
                text = app.label; textSize = 14f; setTextColor(Color.WHITE)
                buttonTintList = android.content.res.ColorStateList.valueOf(accent)
                isChecked = app.packageName in hidden
                setOnCheckedChangeListener { _, checked ->
                    val set = hidden
                    if (checked) set.add(app.packageName) else set.remove(app.packageName)
                    prefs.edit().putStringSet("hidden_apps", set).apply()
                }
            }, marginParams(-1, dp(48), 0, 2))
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(actionButton("Selesai") { showHome() }, marginParams(-1, dp(48), 0, 10))
        displayRoot(root, dp(12))
    }

    private fun displayRoot(view: View, startOffsetY: Int) {
        view.alpha = 0f
        view.translationY = startOffsetY.toFloat()
        window.statusBarColor = bg
        window.navigationBarColor = bg
        updateSystemBars()
        setContentView(view)
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(220L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private inner class GestureLayout(context: android.content.Context) : LinearLayout(context) {
        var onSwipeUp: (() -> Unit)? = null
        var onSwipeDown: (() -> Unit)? = null

        private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        private var startX = 0f
        private var startY = 0f
        private var trackingGesture = false
        private var interceptedGesture = false

        // Intercept vertical drags from anywhere in this screen, including over app icons.
        // Horizontal gestures remain available to ViewPager for page navigation.
        override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.x
                    startY = event.y
                    trackingGesture = true
                    interceptedGesture = false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (trackingGesture && !interceptedGesture) {
                        val dx = event.x - startX
                        val dy = event.y - startY
                        if (kotlin.math.abs(dy) > touchSlop &&
                            kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.15f) {
                            interceptedGesture = true
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!interceptedGesture) trackingGesture = false
                }
            }
            return interceptedGesture || super.onInterceptTouchEvent(event)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_UP -> {
                    val dy = event.y - startY
                    if (kotlin.math.abs(dy) >= dp(60)) {
                        if (dy < 0) onSwipeUp?.invoke() else onSwipeDown?.invoke()
                    }
                    trackingGesture = false
                    interceptedGesture = false
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    trackingGesture = false
                    interceptedGesture = false
                    return true
                }
            }
            return true
        }
    }

    private fun updateSystemBars() {
        window.decorView.systemUiVisibility = if (isDarkTheme) 0 else
            (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
    }

    private fun actionButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label; gravity = Gravity.CENTER; textSize = 13f; setTextColor(Color.WHITE)
        background = rounded(panel, 18); isClickable = true; isFocusable = true
        setOnClickListener { action() }
        setPadding(dp(10), 0, dp(10), 0)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun marginParams(w: Int, h: Int, left: Int, bottom: Int) =
        LinearLayout.LayoutParams(if (w < 0) w else dp(w), if (h < 0) h else dp(h)).apply {
            leftMargin = dp(left); bottomMargin = dp(bottom)
        }
}

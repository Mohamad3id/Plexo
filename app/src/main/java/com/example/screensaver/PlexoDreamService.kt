package com.example.screensaver

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import coil.Coil
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

private val tmdbSizeSegmentRegex = Regex("""(/t/p/)(w\d+|h\d+)(/)""", RegexOption.IGNORE_CASE)

/**
 * Upgrades TMDB thumbnail/backdrop URLs to full `/t/p/original/` resolution
 * while leaving IPTV server URLs and non-TMDB assets untouched.
 */
fun upgradeImageUrlToHighRes(url: String): String {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return trimmed
    return if (trimmed.contains("image.tmdb.org/t/p/", ignoreCase = true)) {
        trimmed.replace(tmdbSizeSegmentRegex, "$1original$3")
    } else {
        trimmed
    }
}

@Serializable
data class DreamSlideEntry(
    val title: String,
    val subtitle: String = "",
    val imageUrl: String = "",
)

/**
 * Shared lightweight cache readable directly from DreamService without spinning up Room/DataStore.
 */
object PlexoDreamCache {
    private const val PREFS_NAME = "plexo_dream_cache"
    private const val KEY_SLIDES_JSON = "slides_json"
    private const val KEY_SLIDE_SECONDS = "slide_seconds"
    private const val KEY_IS_ARABIC = "is_arabic"
    private val json = Json { ignoreUnknownKeys = true }

    fun saveSlides(
        context: Context,
        slides: List<DreamSlideEntry>,
        isArabic: Boolean,
    ) {
        val clean = slides.filter { it.title.isNotBlank() || it.imageUrl.isNotBlank() }.take(16)
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_SLIDES_JSON, json.encodeToString(clean))
                .putBoolean(KEY_IS_ARABIC, isArabic)
                .apply()
        }
    }

    fun saveSlideSeconds(context: Context, seconds: Int) {
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putInt(KEY_SLIDE_SECONDS, seconds.coerceIn(5, 60))
                .apply()
        }
    }

    fun readSlides(context: Context): List<DreamSlideEntry> = runCatching {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SLIDES_JSON, "").orEmpty()
        if (raw.isBlank()) emptyList() else json.decodeFromString<List<DreamSlideEntry>>(raw)
    }.getOrDefault(emptyList())

    fun readSlideSeconds(context: Context): Int = runCatching {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getInt(KEY_SLIDE_SECONDS, 10).coerceIn(5, 60)
    }.getOrDefault(10)

    fun readIsArabic(context: Context): Boolean = runCatching {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getBoolean(KEY_IS_ARABIC, Locale.getDefault().language.equals("ar", ignoreCase = true))
    }.getOrDefault(Locale.getDefault().language.equals("ar", ignoreCase = true))
}

/**
 * Dedicated Google TV / Android TV system screensaver (Daydream / DreamService).
 * Uses lightweight native Views with Ken Burns motion and anti-burn-in drifting clock.
 */
class PlexoDreamService : DreamService() {

    private val handler = Handler(Looper.getMainLooper())
    private var slides: List<DreamSlideEntry> = emptyList()
    private var slideIntervalMs: Long = 10_000L
    private var isArabic: Boolean = false
    private var slideIndex: Int = 0
    private var activeSlot: Int = 0

    private lateinit var imageA: ImageView
    private lateinit var imageB: ImageView
    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var titleText: TextView
    private lateinit var subtitleText: TextView
    private lateinit var infoContainer: LinearLayout
    private lateinit var brandBadge: TextView

    private var activeKenBurns: AnimatorSet? = null

    private val fallbackDrawables = intArrayOf(
        R.drawable.img_splash_scifi,
        R.drawable.img_splash_action,
        R.drawable.img_splash_epic,
        R.drawable.img_splash_mystery,
        R.drawable.img_offline_cinema,
    )

    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClock()
            handler.postDelayed(this, 15_000L)
        }
    }

    private val slideRunnable = object : Runnable {
        override fun run() {
            advanceSlide()
            handler.postDelayed(this, slideIntervalMs)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false

        slides = PlexoDreamCache.readSlides(this)
        slideIntervalMs = PlexoDreamCache.readSlideSeconds(this) * 1000L
        isArabic = PlexoDreamCache.readIsArabic(this)

        setContentView(buildDreamLayout())
        updateClock()
        showSlide(index = 0, animate = false)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        handler.removeCallbacks(clockRunnable)
        handler.removeCallbacks(slideRunnable)
        handler.post(clockRunnable)
        handler.postDelayed(slideRunnable, slideIntervalMs)
    }

    override fun onDreamingStopped() {
        handler.removeCallbacks(clockRunnable)
        handler.removeCallbacks(slideRunnable)
        activeKenBurns?.cancel()
        activeKenBurns = null
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        activeKenBurns?.cancel()
        activeKenBurns = null
        super.onDetachedFromWindow()
    }

    private fun buildDreamLayout(): View {
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        imageA = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 1f
        }
        imageB = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0f
        }
        val fullParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        )
        root.addView(imageA, fullParams)
        root.addView(imageB, fullParams)

        // Lighter ambient cinematic scrim so high-res artwork stays crisp and vivid
        val scrim = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(78, 8, 9, 14),
                    Color.argb(24, 8, 9, 14),
                    Color.argb(150, 8, 9, 14),
                    Color.argb(232, 6, 7, 11),
                ),
            )
        }
        root.addView(scrim, fullParams)

        // Top-start Plexo brand pill
        brandBadge = TextView(this).apply {
            text = if (isArabic) "PLEXO • شاشة توقف سينمائية" else "PLEXO • CINEMA AMBIENT"
            setTextColor(Color.rgb(245, 197, 66))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.argb(150, 18, 22, 32))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.argb(120, 245, 197, 66))
            }
        }
        val badgeParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START,
        ).apply {
            setMargins(dp(36), dp(28), dp(36), dp(28))
        }
        root.addView(brandBadge, badgeParams)

        // Anti-burn-in drifting bottom info container (Clock, Date, Title, Subtitle)
        infoContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (isArabic) Gravity.END else Gravity.START
        }

        clockText = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 62f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(16f, 0f, 4f, Color.BLACK)
        }
        dateText = TextView(this).apply {
            setTextColor(Color.argb(215, 220, 228, 242))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setShadowLayer(10f, 0f, 2f, Color.BLACK)
        }
        titleText = TextView(this).apply {
            setTextColor(Color.rgb(245, 197, 66))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            maxLines = 1
            setPadding(0, dp(10), 0, 0)
            setShadowLayer(12f, 0f, 2f, Color.BLACK)
        }
        subtitleText = TextView(this).apply {
            setTextColor(Color.argb(200, 210, 216, 226))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            maxLines = 2
            setShadowLayer(8f, 0f, 2f, Color.BLACK)
        }

        infoContainer.addView(clockText)
        infoContainer.addView(dateText)
        infoContainer.addView(titleText)
        infoContainer.addView(subtitleText)

        val infoParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.START,
        ).apply {
            setMargins(dp(44), dp(36), dp(44), dp(38))
        }
        root.addView(infoContainer, infoParams)

        return root
    }

    private fun updateClock() {
        val now = Date()
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        clockText.text = SimpleDateFormat("hh:mm a", locale).format(now)
        dateText.text = SimpleDateFormat("EEEE • dd MMM yyyy", locale).format(now)
    }

    private fun advanceSlide() {
        val total = if (slides.isNotEmpty()) slides.size else fallbackDrawables.size
        slideIndex = (slideIndex + 1) % total
        showSlide(slideIndex, animate = true)
    }

    private fun showSlide(index: Int, animate: Boolean) {
        val nextView = if (activeSlot == 0) imageB else imageA
        val prevView = if (activeSlot == 0) imageA else imageB
        val fallbackRes = fallbackDrawables[index % fallbackDrawables.size]

        if (slides.isNotEmpty()) {
            val entry = slides[index % slides.size]
            titleText.text = entry.title
            subtitleText.text = entry.subtitle.ifBlank {
                if (isArabic) "متوفر الآن على Plexo" else "Now featured on Plexo"
            }
            if (entry.imageUrl.isNotBlank()) {
                val dm = resources.displayMetrics
                val targetW = maxOf(dm.widthPixels, 1920)
                val targetH = maxOf(dm.heightPixels, 1080)
                val highResUrl = upgradeImageUrlToHighRes(entry.imageUrl)
                val requestBuilder = ImageRequest.Builder(this)
                    .data(highResUrl)
                    .size(targetW, targetH)
                    .precision(Precision.EXACT)
                    .allowRgb565(false)
                    .crossfade(false)
                    .placeholder(fallbackRes)
                    .error(fallbackRes)
                    .target(nextView)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    requestBuilder.allowHardware(true)
                }
                Coil.imageLoader(this).enqueue(requestBuilder.build())

                // Preload the next slide at full resolution for crisp instant transitions
                if (slides.size > 1) {
                    val nextEntry = slides[(index + 1) % slides.size]
                    val nextHighRes = upgradeImageUrlToHighRes(nextEntry.imageUrl)
                    if (nextHighRes.isNotBlank()) {
                        val preloadBuilder = ImageRequest.Builder(this)
                            .data(nextHighRes)
                            .size(targetW, targetH)
                            .precision(Precision.EXACT)
                            .allowRgb565(false)
                            .crossfade(false)
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            preloadBuilder.allowHardware(true)
                        }
                        Coil.imageLoader(this).enqueue(preloadBuilder.build())
                    }
                }
            } else {
                nextView.setImageResource(fallbackRes)
            }
        } else {
            nextView.setImageResource(fallbackRes)
            titleText.text = if (isArabic) "أهلاً بك في Plexo" else "Welcome to Plexo"
            subtitleText.text = if (isArabic) {
                "شاشة التوقف المخصصة لأجهزة Google TV و Android TV"
            } else {
                "Ambient cinema screensaver for Google TV & Android TV"
            }
        }

        // Subtle crossfade
        if (animate) {
            nextView.alpha = 0f
            nextView.animate().alpha(1f).setDuration(1_100L).start()
            prevView.animate().alpha(0f).setDuration(1_100L).start()
        } else {
            nextView.alpha = 1f
            prevView.alpha = 0f
        }

        // Slow OLED-safe Ken Burns motion
        activeKenBurns?.cancel()
        val startScale = 1.0f
        val endScale = 1.12f
        val startTx = if (index % 2 == 0) -14f else 14f
        val endTx = -startTx
        nextView.scaleX = startScale
        nextView.scaleY = startScale
        nextView.translationX = startTx
        activeKenBurns = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(nextView, View.SCALE_X, startScale, endScale),
                ObjectAnimator.ofFloat(nextView, View.SCALE_Y, startScale, endScale),
                ObjectAnimator.ofFloat(nextView, View.TRANSLATION_X, startTx, endTx),
            )
            duration = slideIntervalMs
            interpolator = LinearInterpolator()
            start()
        }

        // Gentle anti-burn-in drift on OLED TVs
        if (animate) {
            val driftX = (Random.nextInt(-22, 23)).toFloat()
            val driftY = (Random.nextInt(-18, 10)).toFloat()
            infoContainer.animate()
                .translationX(driftX)
                .translationY(driftY)
                .setDuration(1_400L)
                .start()
        }

        activeSlot = if (activeSlot == 0) 1 else 0
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
}

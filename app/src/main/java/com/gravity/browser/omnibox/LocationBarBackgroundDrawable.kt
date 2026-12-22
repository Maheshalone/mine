package com.gravity.browser.omnibox

import android.animation.AnimatorSet
import android.animation.Keyframe
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.TimeInterpolator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.BlurMaskFilter.Blur
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Paint.Style
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.FloatProperty
import android.view.animation.PathInterpolator
import androidx.annotation.ColorInt
import androidx.annotation.IntDef
import androidx.annotation.Px
import androidx.annotation.VisibleForTesting
import com.gravity.browser.R
import kotlin.math.max

/**
 * Pure Kotlin geometry and animation math helpers mirroring Chromium's
 * `LocationBarBackgroundDrawable` and `GlifGradientUtil` so bounds, insets, path radii,
 * rotation clamping, and blur keyframes can be verified in pure JVM unit tests.
 */
data class IntRectBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

data class FloatRectBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val cornerRadius: Float
)

data class LocationBarStrokeGeometry(
    val outer: FloatRectBounds,
    val hairline: FloatRectBounds,
    val blur: FloatRectBounds
)

object LocationBarBackgroundGeometry {
    /** Small positive epsilon used instead of 0 because BlurMaskFilter disallows radius 0. */
    const val EPSILON = 0.0001f

    /** Chromium's starting and ending GLiF sweep-gradient rotation angles (degrees). */
    const val GLIF_STARTING_ROTATION_DEGREES = 300f
    const val GLIF_ENDING_ROTATION_DEGREES = 450f

    /** Computes `mEffectiveBounds` by applying insets to the drawable bounds. */
    fun computeEffectiveBounds(
        bounds: IntRectBounds,
        insetLeft: Int,
        insetTop: Int,
        insetRight: Int,
        insetBottom: Int
    ): IntRectBounds = IntRectBounds(
        left = bounds.left + insetLeft,
        top = bounds.top + insetTop,
        right = bounds.right - insetRight,
        bottom = bounds.bottom - insetBottom
    )

    /**
     * Computes outer, hairline (inset by `strokePx / 2`), and blur (inset by `strokePx`)
     * rounded-rect bounds and corner radii matching `LocationBarBackgroundDrawable.onBoundsChange`.
     */
    fun computeStrokeGeometry(
        effectiveBounds: IntRectBounds,
        cornerRadiusPx: Float,
        strokePx: Float
    ): LocationBarStrokeGeometry {
        val safeStroke = strokePx.coerceAtLeast(0f)
        val halfStroke = safeStroke / 2f
        val safeRadius = cornerRadiusPx.coerceAtLeast(0f)

        val outer = FloatRectBounds(
            left = effectiveBounds.left.toFloat(),
            top = effectiveBounds.top.toFloat(),
            right = effectiveBounds.right.toFloat(),
            bottom = effectiveBounds.bottom.toFloat(),
            cornerRadius = safeRadius
        )
        val hairline = FloatRectBounds(
            left = outer.left + halfStroke,
            top = outer.top + halfStroke,
            right = outer.right - halfStroke,
            bottom = outer.bottom - halfStroke,
            cornerRadius = max(0f, safeRadius - halfStroke)
        )
        val blur = FloatRectBounds(
            left = outer.left + safeStroke,
            top = outer.top + safeStroke,
            right = outer.right - safeStroke,
            bottom = outer.bottom - safeStroke,
            cornerRadius = max(0f, safeRadius - safeStroke)
        )
        return LocationBarStrokeGeometry(outer = outer, hairline = hairline, blur = blur)
    }

    /**
     * Evaluates the GLiF blur stroke width at animation progress `fraction` in `[0f, 1f]`:
     * starts at `EPSILON`, peaks at `max(maxBlurStrokePx, EPSILON)` at mid-sweep, and returns
     * to `EPSILON`.
     */
    fun computeBlurStrokeForFraction(fraction: Float, maxBlurStrokePx: Float): Float {
        val t = fraction.coerceIn(0f, 1f)
        val peak = max(maxBlurStrokePx, EPSILON)
        val triangle = if (t <= 0.5f) t * 2f else (1f - t) * 2f
        return EPSILON + (peak - EPSILON) * triangle
    }

    /**
     * Linearly interpolates rotation degrees from [startDegrees] to [endDegrees]
     * for animation progress `fraction` in `[0f, 1f]`.
     */
    fun computeRotationDegrees(
        fraction: Float,
        startDegrees: Float = GLIF_STARTING_ROTATION_DEGREES,
        endDegrees: Float = GLIF_ENDING_ROTATION_DEGREES
    ): Float {
        val t = fraction.coerceIn(0f, 1f)
        return startDegrees + (endDegrees - startDegrees) * t
    }
}

/**
 * Port of Chromium's `org.chromium.chrome.browser.omnibox.GlifGradientUtil`.
 * Provides the Google/Chromium GLiF rainbow color stops, sweep angles, interpolator,
 * blur keyframe builder, and sweep-gradient `RotationProperty`.
 */
object GlifGradientUtil {
    /** Duration of the GLiF sweep animation when entering rainbow hairline mode. */
    const val GLIF_ROTATION_DURATION_MS = 1600L

    /** Smooth emphasized ease-in-out curve matching Chromium's GLiF sweep. */
    val GLIF_ROTATION_INTERPOLATOR: TimeInterpolator = PathInterpolator(0.2f, 0f, 0f, 1f)

    /** Google/Chromium GLiF sweep-gradient color stops (seamless wrap from Blue to Blue). */
    val GRADIENT_COLOR_STOPS: IntArray = intArrayOf(
        0xFF4285F4.toInt(), // Google Blue
        0xFFEA4335.toInt(), // Google Red
        0xFFFBBC05.toInt(), // Google Yellow
        0xFF34A853.toInt(), // Google Green
        0xFF4285F4.toInt()  // Seamless wrap
    )

    /** Normalized offsets `[0f, 1f]` paired with [GRADIENT_COLOR_STOPS]. */
    val GRADIENT_STOP_ANGLES: FloatArray = floatArrayOf(
        0.00f,
        0.25f,
        0.50f,
        0.75f,
        1.00f
    )

    /**
     * Builds the `PropertyValuesHolder` keyframe animation pulsing the blur mask radius
     * from `EPSILON` -> `maxBlurStrokePx` -> `EPSILON`.
     */
    fun <T> blurKeyframe(
        property: FloatProperty<T>,
        maxBlurStrokePx: Float
    ): PropertyValuesHolder {
        val peak = max(maxBlurStrokePx, LocationBarBackgroundGeometry.EPSILON)
        val start = Keyframe.ofFloat(0f, LocationBarBackgroundGeometry.EPSILON)
        val mid = Keyframe.ofFloat(0.5f, peak)
        val end = Keyframe.ofFloat(1f, LocationBarBackgroundGeometry.EPSILON)
        return PropertyValuesHolder.ofKeyframe(property, start, mid, end)
    }

    /**
     * `FloatProperty` that rotates the local matrix of the `SweepGradient` shader attached
     * to both [hairlinePaint] and [blurPaint] around [effectiveBounds]'s center.
     */
    class RotationProperty<T>(
        private val hairlinePaint: Paint,
        private val blurPaint: Paint,
        private val effectiveBounds: Rect,
        private val invalidate: () -> Unit,
        private val startRotationDegrees: Float,
        @Suppress("unused") private val endRotationDegrees: Float
    ) : FloatProperty<T>("rotation") {
        private val matrix = Matrix()
        private var currentDegrees: Float = startRotationDegrees

        override fun setValue(target: T, value: Float) {
            currentDegrees = value
            applyMatrix()
            invalidate()
        }

        override fun get(target: T): Float = currentDegrees

        /** Re-applies the current rotation angle after a shader rebuild in `onBoundsChange`. */
        fun applyMatrix() {
            val cx = effectiveBounds.exactCenterX()
            val cy = effectiveBounds.exactCenterY()
            matrix.setRotate(currentDegrees, cx, cy)
            hairlinePaint.shader?.setLocalMatrix(matrix)
            blurPaint.shader?.setLocalMatrix(matrix)
        }
    }
}

/**
 * Port of Chromium's `org.chromium.chrome.browser.omnibox.LocationBarBackgroundDrawable`.
 *
 * Combines a [GradientDrawable] pill background with an optional outer-path-clipped GLiF
 * rainbow hairline stroke + blurred inner glow (`HairlineBehavior.RAINBOW`) or a solid
 * standby border (`HairlineBehavior.SOLID`).
 */
class LocationBarBackgroundDrawable(
    private val backgroundGradient: GradientDrawable,
    @Px cornerRadiusPx: Float,
    @Px private val strokePx: Float,
    @Px blurStrokePx: Float,
    private val colors: IntArray = GlifGradientUtil.GRADIENT_COLOR_STOPS,
    private val positions: FloatArray = GlifGradientUtil.GRADIENT_STOP_ANGLES
) : Drawable() {

    /** Hairline presentation modes matching Chromium's `@HairlineBehavior` IntDef. */
    @IntDef(
        HairlineBehavior.NONE,
        HairlineBehavior.RAINBOW,
        HairlineBehavior.SOLID
    )
    @Retention(AnnotationRetention.SOURCE)
    annotation class HairlineBehavior {
        companion object {
            const val NONE = 0
            const val RAINBOW = 1
            const val SOLID = 2
        }
    }

    private val rainbowBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Style.STROKE
        strokeWidth = strokePx
    }
    private val rainbowBorderBlurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Style.STROKE
        strokeWidth = LocationBarBackgroundGeometry.EPSILON
    }
    private val standbyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Style.STROKE
        strokeWidth = strokePx
    }

    private val outerPath = Path()
    private val hairlinePath = Path()
    private val rainbowBlurPath = Path()
    private val insets = Rect()
    private val effectiveBounds = Rect()
    private val tempRectF = RectF()

    private var cornerRadiusPxInternal: Float = cornerRadiusPx
    private var backgroundColorArgb: Int? = null

    @HairlineBehavior
    private var hairlineBehavior: Int = HairlineBehavior.NONE

    private var blurStrokePxInternal: Float = LocationBarBackgroundGeometry.EPSILON
    private val rotationProperty: GlifGradientUtil.RotationProperty<LocationBarBackgroundDrawable>
    private val animator: AnimatorSet

    private val blurProperty: FloatProperty<LocationBarBackgroundDrawable> =
        object : FloatProperty<LocationBarBackgroundDrawable>("blur") {
            override fun setValue(
                target: LocationBarBackgroundDrawable,
                value: Float
            ) {
                val safeBlur = max(value, LocationBarBackgroundGeometry.EPSILON)
                blurStrokePxInternal = safeBlur
                rainbowBorderBlurPaint.strokeWidth = safeBlur
                rainbowBorderBlurPaint.maskFilter = BlurMaskFilter(safeBlur, Blur.NORMAL)
                invalidateSelf()
            }

            override fun get(target: LocationBarBackgroundDrawable): Float = blurStrokePxInternal
        }

    /**
     * Convenience constructor matching Chromium's primary constructor, inflating
     * `R.drawable.modern_toolbar_text_box_background`.
     */
    constructor(
        context: Context,
        @Px cornerRadiusPx: Float,
        @Px strokePx: Float,
        @Px blurStrokePx: Float
    ) : this(
        backgroundGradient = (context.getDrawable(R.drawable.modern_toolbar_text_box_background)?.mutate()
            as? GradientDrawable) ?: GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.TRANSPARENT)
            cornerRadius = cornerRadiusPx
        },
        cornerRadiusPx = cornerRadiusPx,
        strokePx = strokePx,
        blurStrokePx = blurStrokePx,
        colors = GlifGradientUtil.GRADIENT_COLOR_STOPS,
        positions = GlifGradientUtil.GRADIENT_STOP_ANGLES
    )

    init {
        rotationProperty = GlifGradientUtil.RotationProperty(
            hairlinePaint = rainbowBorderPaint,
            blurPaint = rainbowBorderBlurPaint,
            effectiveBounds = effectiveBounds,
            invalidate = ::invalidateSelf,
            startRotationDegrees = GLIF_STARTING_ROTATION_DEGREES,
            endRotationDegrees = GLIF_ENDING_ROTATION_DEGREES
        )
        val rotationAnimator = ObjectAnimator.ofFloat(
            this,
            rotationProperty,
            GLIF_STARTING_ROTATION_DEGREES,
            GLIF_ENDING_ROTATION_DEGREES
        )
        val blurAnimator = ObjectAnimator.ofPropertyValuesHolder(
            this,
            GlifGradientUtil.blurKeyframe(blurProperty, blurStrokePx)
        )
        animator = AnimatorSet().apply {
            playTogether(listOf(rotationAnimator, blurAnimator))
            interpolator = GlifGradientUtil.GLIF_ROTATION_INTERPOLATOR
            duration = GlifGradientUtil.GLIF_ROTATION_DURATION_MS
        }

        backgroundGradient.mutate()
    }

    /** Computes the effective drawing bounds by applying [insets] to [getBounds]. */
    private fun computeEffectiveBounds() {
        val b = bounds
        val computed = LocationBarBackgroundGeometry.computeEffectiveBounds(
            bounds = IntRectBounds(b.left, b.top, b.right, b.bottom),
            insetLeft = insets.left,
            insetTop = insets.top,
            insetRight = insets.right,
            insetBottom = insets.bottom
        )
        effectiveBounds.set(computed.left, computed.top, computed.right, computed.bottom)
    }

    override fun setBounds(left: Int, top: Int, right: Int, bottom: Int) {
        super.setBounds(left, top, right, bottom)
        computeEffectiveBounds()
        backgroundGradient.bounds = effectiveBounds
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        computeEffectiveBounds()

        val geom = LocationBarBackgroundGeometry.computeStrokeGeometry(
            effectiveBounds = IntRectBounds(
                effectiveBounds.left,
                effectiveBounds.top,
                effectiveBounds.right,
                effectiveBounds.bottom
            ),
            cornerRadiusPx = cornerRadiusPxInternal,
            strokePx = strokePx
        )

        outerPath.reset()
        tempRectF.set(geom.outer.left, geom.outer.top, geom.outer.right, geom.outer.bottom)
        outerPath.addRoundRect(
            tempRectF,
            geom.outer.cornerRadius,
            geom.outer.cornerRadius,
            Path.Direction.CW
        )

        hairlinePath.reset()
        tempRectF.set(geom.hairline.left, geom.hairline.top, geom.hairline.right, geom.hairline.bottom)
        hairlinePath.addRoundRect(
            tempRectF,
            geom.hairline.cornerRadius,
            geom.hairline.cornerRadius,
            Path.Direction.CW
        )

        rainbowBlurPath.reset()
        tempRectF.set(geom.blur.left, geom.blur.top, geom.blur.right, geom.blur.bottom)
        rainbowBlurPath.addRoundRect(
            tempRectF,
            geom.blur.cornerRadius,
            geom.blur.cornerRadius,
            Path.Direction.CW
        )

        // Rebuild SweepGradient centered on effectiveBounds when non-empty.
        if (!effectiveBounds.isEmpty) {
            val rainbowShader: Shader = SweepGradient(
                effectiveBounds.exactCenterX(),
                effectiveBounds.exactCenterY(),
                colors,
                positions
            )
            rainbowBorderPaint.shader = rainbowShader
            rainbowBorderBlurPaint.shader = rainbowShader
            rotationProperty.applyMatrix()
        }
    }

    override fun draw(canvas: Canvas) {
        backgroundGradient.draw(canvas)
        when (hairlineBehavior) {
            HairlineBehavior.RAINBOW -> {
                canvas.save()
                // Clip anything outside the outer border path so the BlurMaskFilter glow never bleeds out.
                canvas.clipPath(outerPath)
                canvas.drawPath(hairlinePath, rainbowBorderPaint)
                canvas.drawPath(rainbowBlurPath, rainbowBorderBlurPaint)
                canvas.restore()
            }
            HairlineBehavior.SOLID -> {
                canvas.drawPath(hairlinePath, standbyBorderPaint)
            }
            HairlineBehavior.NONE -> Unit
        }
    }

    /** Controls the opacity of the rainbow outline. */
    override fun setAlpha(alpha: Int) {
        rainbowBorderPaint.alpha = alpha
        invalidateSelf()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun setColorFilter(colorFilter: ColorFilter?) {
        rainbowBorderPaint.colorFilter = colorFilter
        rainbowBorderBlurPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    /** Sets the drawable insets in pixels and recomputes paths/shader. */
    fun setInsets(@Px left: Int, @Px top: Int, @Px right: Int, @Px bottom: Int) {
        if (insets.left == left && insets.top == top && insets.right == right && insets.bottom == bottom) {
            return
        }
        insets.set(left, top, right, bottom)
        computeEffectiveBounds()
        backgroundGradient.bounds = effectiveBounds
        onBoundsChange(bounds)
        invalidateSelf()
    }

    /** Sets the background fill color on the underlying [GradientDrawable]. */
    fun setBackgroundColor(@ColorInt color: Int) {
        if (backgroundColorArgb == color) return
        backgroundColorArgb = color
        backgroundGradient.setColor(color)
        invalidateSelf()
    }

    /** Sets the stroke color used for [HairlineBehavior.SOLID]. */
    fun setStandbyColor(@ColorInt color: Int) {
        if (standbyBorderPaint.color == color) return
        standbyBorderPaint.color = color
        invalidateSelf()
    }

    /** Returns the underlying [GradientDrawable]. */
    fun getBackgroundGradient(): GradientDrawable = backgroundGradient

    /**
     * Switches the active hairline mode. Starts the GLiF sweep-rotation + blur keyframe
     * animation when entering [HairlineBehavior.RAINBOW].
     */
    fun setHairlineBehavior(@HairlineBehavior hairlineBehavior: Int) {
        if (this.hairlineBehavior == hairlineBehavior) return
        this.hairlineBehavior = hairlineBehavior
        if (hairlineBehavior == HairlineBehavior.RAINBOW) {
            animator.start()
        } else if (animator.isRunning) {
            animator.cancel()
        }
        invalidateSelf()
    }

    /**
     * Updates the corner radius (in pixels) for both the background gradient and border paths.
     */
    fun setCornerRadius(@Px radius: Int) {
        setCornerRadius(radius.toFloat())
    }

    /** Float overload for smooth Compose focus/scroll radius animations without rounding jitter. */
    fun setCornerRadius(@Px radiusPx: Float) {
        if (cornerRadiusPxInternal == radiusPx) return
        backgroundGradient.cornerRadius = radiusPx
        cornerRadiusPxInternal = radiusPx
        onBoundsChange(bounds)
        invalidateSelf()
    }

    /** Cancels any running GLiF animation (safe to call from Compose `DisposableEffect`). */
    fun cancelAnimations() {
        if (animator.isRunning) {
            animator.cancel()
        }
    }

    /** Directly sets the GLiF rotation angle in degrees (used by continuous Compose rendering). */
    fun setRotationDegrees(degrees: Float) {
        rotationProperty.setValue(this, degrees)
    }

    /** Directly sets the blur stroke width in pixels (used by continuous Compose rendering). */
    fun setBlurStrokePx(@Px blurPx: Float) {
        blurProperty.setValue(this, blurPx)
    }

    @VisibleForTesting
    fun getEffectiveBoundsForTesting(): Rect = effectiveBounds

    @VisibleForTesting
    fun getCornerRadiusForTesting(): Float = cornerRadiusPxInternal

    @HairlineBehavior
    @VisibleForTesting
    fun getHairlineBehaviorForTesting(): Int = hairlineBehavior

    @VisibleForTesting
    fun getBlurPathForTesting(): Path = rainbowBlurPath

    @VisibleForTesting
    fun getOuterPathForTesting(): Path = outerPath

    @VisibleForTesting
    fun getHairlinePathForTesting(): Path = hairlinePath

    @VisibleForTesting
    fun getPaintForTesting(): Paint = rainbowBorderPaint

    @VisibleForTesting
    fun getBlurPaintForTesting(): Paint = rainbowBorderBlurPaint

    @VisibleForTesting
    fun getStandbyPaintForTesting(): Paint = standbyBorderPaint

    companion object {
        const val GLIF_STARTING_ROTATION_DEGREES =
            LocationBarBackgroundGeometry.GLIF_STARTING_ROTATION_DEGREES
        const val GLIF_ENDING_ROTATION_DEGREES =
            LocationBarBackgroundGeometry.GLIF_ENDING_ROTATION_DEGREES
    }
}

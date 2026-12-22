package com.gravity.browser.omnibox

import com.gravity.browser.toolbar.HairlineBehavior
import com.gravity.browser.toolbar.toDrawableBehavior
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationBarBackgroundDrawableTest {

    @Test
    fun computeEffectiveBounds_appliesInsetsCorrectly() {
        val bounds = IntRectBounds(left = 0, top = 0, right = 400, bottom = 100)
        val effective = LocationBarBackgroundGeometry.computeEffectiveBounds(
            bounds = bounds,
            insetLeft = 8,
            insetTop = 4,
            insetRight = 12,
            insetBottom = 6
        )
        assertEquals(8, effective.left)
        assertEquals(4, effective.top)
        assertEquals(388, effective.right)
        assertEquals(94, effective.bottom)
        assertEquals(380, effective.width)
        assertEquals(90, effective.height)
        assertEquals(198f, effective.centerX, 0.001f)
        assertEquals(49f, effective.centerY, 0.001f)
    }

    @Test
    fun computeStrokeGeometry_insetsHairlineByHalfStrokeAndBlurByFullStroke() {
        val effective = IntRectBounds(left = 10, top = 20, right = 310, bottom = 80)
        val geom = LocationBarBackgroundGeometry.computeStrokeGeometry(
            effectiveBounds = effective,
            cornerRadiusPx = 24f,
            strokePx = 4f
        )

        // Outer path matches effective bounds exactly
        assertEquals(10f, geom.outer.left, 0.001f)
        assertEquals(20f, geom.outer.top, 0.001f)
        assertEquals(310f, geom.outer.right, 0.001f)
        assertEquals(80f, geom.outer.bottom, 0.001f)
        assertEquals(24f, geom.outer.cornerRadius, 0.001f)

        // Hairline path inset by strokePx / 2 (2f)
        assertEquals(12f, geom.hairline.left, 0.001f)
        assertEquals(22f, geom.hairline.top, 0.001f)
        assertEquals(308f, geom.hairline.right, 0.001f)
        assertEquals(78f, geom.hairline.bottom, 0.001f)
        assertEquals(22f, geom.hairline.cornerRadius, 0.001f)

        // Rainbow blur path inset by full strokePx (4f)
        assertEquals(14f, geom.blur.left, 0.001f)
        assertEquals(24f, geom.blur.top, 0.001f)
        assertEquals(306f, geom.blur.right, 0.001f)
        assertEquals(76f, geom.blur.bottom, 0.001f)
        assertEquals(20f, geom.blur.cornerRadius, 0.001f)
    }

    @Test
    fun computeStrokeGeometry_clampsCornerRadiiAndNegativeStrokeToZero() {
        val effective = IntRectBounds(left = 0, top = 0, right = 100, bottom = 40)
        val tinyCorner = LocationBarBackgroundGeometry.computeStrokeGeometry(
            effectiveBounds = effective,
            cornerRadiusPx = 2f,
            strokePx = 6f
        )
        assertEquals(0f, tinyCorner.hairline.cornerRadius, 0.001f)
        assertEquals(0f, tinyCorner.blur.cornerRadius, 0.001f)

        val negativeStroke = LocationBarBackgroundGeometry.computeStrokeGeometry(
            effectiveBounds = effective,
            cornerRadiusPx = 12f,
            strokePx = -3f
        )
        assertEquals(0f, negativeStroke.hairline.left, 0.001f)
        assertEquals(12f, negativeStroke.hairline.cornerRadius, 0.001f)
    }

    @Test
    fun computeBlurStrokeForFraction_startsAndEndsAtEpsilonAndPeaksAtHalf() {
        val maxBlur = 12f
        val start = LocationBarBackgroundGeometry.computeBlurStrokeForFraction(0f, maxBlur)
        val quarter = LocationBarBackgroundGeometry.computeBlurStrokeForFraction(0.25f, maxBlur)
        val mid = LocationBarBackgroundGeometry.computeBlurStrokeForFraction(0.5f, maxBlur)
        val threeQuarter = LocationBarBackgroundGeometry.computeBlurStrokeForFraction(0.75f, maxBlur)
        val end = LocationBarBackgroundGeometry.computeBlurStrokeForFraction(1f, maxBlur)

        assertTrue(start > 0f)
        assertEquals(LocationBarBackgroundGeometry.EPSILON, start, 0.00001f)
        assertEquals(maxBlur, mid, 0.001f)
        assertEquals(quarter, threeQuarter, 0.001f)
        assertEquals(LocationBarBackgroundGeometry.EPSILON, end, 0.00001f)
        // Clamping outside [0, 1]
        assertEquals(
            LocationBarBackgroundGeometry.EPSILON,
            LocationBarBackgroundGeometry.computeBlurStrokeForFraction(-0.5f, maxBlur),
            0.00001f
        )
        assertEquals(
            LocationBarBackgroundGeometry.EPSILON,
            LocationBarBackgroundGeometry.computeBlurStrokeForFraction(1.5f, maxBlur),
            0.00001f
        )
    }

    @Test
    fun computeRotationDegrees_matchesChromiumGlifSweep() {
        assertEquals(300f, LocationBarBackgroundDrawable.GLIF_STARTING_ROTATION_DEGREES, 0.001f)
        assertEquals(450f, LocationBarBackgroundDrawable.GLIF_ENDING_ROTATION_DEGREES, 0.001f)
        assertEquals(300f, LocationBarBackgroundGeometry.computeRotationDegrees(0f), 0.001f)
        assertEquals(375f, LocationBarBackgroundGeometry.computeRotationDegrees(0.5f), 0.001f)
        assertEquals(450f, LocationBarBackgroundGeometry.computeRotationDegrees(1f), 0.001f)
        assertEquals(300f, LocationBarBackgroundGeometry.computeRotationDegrees(-1f), 0.001f)
        assertEquals(450f, LocationBarBackgroundGeometry.computeRotationDegrees(2f), 0.001f)
    }

    @Test
    fun hairlineBehaviorMapping_matchesChromiumIntDefConstants() {
        assertEquals(
            LocationBarBackgroundDrawable.HairlineBehavior.NONE,
            HairlineBehavior.NONE.toDrawableBehavior()
        )
        assertEquals(
            LocationBarBackgroundDrawable.HairlineBehavior.RAINBOW,
            HairlineBehavior.RAINBOW.toDrawableBehavior()
        )
        assertEquals(
            LocationBarBackgroundDrawable.HairlineBehavior.SOLID,
            HairlineBehavior.SOLID.toDrawableBehavior()
        )
        assertEquals(0, LocationBarBackgroundDrawable.HairlineBehavior.NONE)
        assertEquals(1, LocationBarBackgroundDrawable.HairlineBehavior.RAINBOW)
        assertEquals(2, LocationBarBackgroundDrawable.HairlineBehavior.SOLID)
    }
}

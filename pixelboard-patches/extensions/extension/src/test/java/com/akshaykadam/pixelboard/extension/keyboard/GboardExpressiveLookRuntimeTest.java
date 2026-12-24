package com.akshaykadam.pixelboard.extension.keyboard;

import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class GboardExpressiveLookRuntimeTest {

    @Test
    public void sunburstPeaksTouchTheRadius() {
        Assert.assertEquals(50f, GboardExpressiveLookRuntime.sunburstRadius(50f, 0), 0.001f);
        Assert.assertEquals(50f, GboardExpressiveLookRuntime.sunburstRadius(
                50f, 2 * Math.PI / GboardExpressiveLookRuntime.SUNBURST_WAVES), 0.001f);
    }

    @Test
    public void sunburstValleysAreGentle() {
        double valley = Math.PI / GboardExpressiveLookRuntime.SUNBURST_WAVES;
        float expected = 50f * (1 - 2 * GboardExpressiveLookRuntime.SUNBURST_DEPTH);
        Assert.assertEquals(expected, GboardExpressiveLookRuntime.sunburstRadius(50f, valley), 0.001f);
        Assert.assertTrue(expected > 44f);
    }

    @Test
    public void activeToolbarKeysMorphIntoFourLeafClover() {
        // Gboard marks the open menu key and the dictating mic key as activated.
        Assert.assertEquals(1f, GboardExpressiveLookRuntime.sunburstTargetCloverWeight(true), 0.0001f);
        Assert.assertEquals(0f, GboardExpressiveLookRuntime.sunburstTargetCloverWeight(false), 0.0001f);
        Assert.assertEquals(1f, GboardExpressiveLookRuntime.sunburstTargetScale(false, true), 0.0001f);
        Assert.assertEquals(50f,
                GboardExpressiveLookRuntime.cloverRadius(50f, Math.PI / 4, GboardExpressiveLookRuntime.CLOVER_DEPTH),
                0.001f);
        Assert.assertTrue(
                GboardExpressiveLookRuntime.cloverRadius(50f, 0, GboardExpressiveLookRuntime.CLOVER_DEPTH) < 45f);
    }

    @Test
    public void restingToolbarKeysStaySunbursts() {
        Assert.assertEquals(GboardExpressiveLookRuntime.SUNBURST_DEPTH,
                GboardExpressiveLookRuntime.sunburstTargetDepth(false, false), 0.0001f);
        Assert.assertEquals(1f, GboardExpressiveLookRuntime.sunburstTargetScale(false, false), 0.0001f);
    }

    @Test
    public void pressingSquishesTheShapeAndSoftensItTowardACircle() {
        float pressedDepth = GboardExpressiveLookRuntime.sunburstTargetDepth(true, false);
        Assert.assertTrue(pressedDepth > 0f);
        Assert.assertTrue(pressedDepth < GboardExpressiveLookRuntime.SUNBURST_DEPTH);
        Assert.assertTrue(GboardExpressiveLookRuntime.sunburstTargetScale(true, false) < 1f);
        Assert.assertTrue(GboardExpressiveLookRuntime.sunburstTargetScale(true, true) < 1f);
    }

    @Test
    public void flatDepthDrawsAPerfectCircle() {
        for (int i = 0; i < 24; i++) {
            double theta = 2 * Math.PI * i / 24;
            Assert.assertEquals(50f, GboardExpressiveLookRuntime.sunburstRadius(50f, theta, 0f), 0.001f);
        }
    }

    @Test
    public void toolbarTopSpacingOnlyAppliesToTheSunburstToolbarRow() {
        int spacing = GboardExpressiveLookRuntime.TOOLBAR_TOP_SPACING_DP;
        Assert.assertEquals(spacing, GboardExpressiveLookRuntime.toolbarTopSpacingDp(true, true));
        // Non-English candidate strips reuse the header without sunburst buttons and must keep the same top spacing.
        Assert.assertEquals(spacing, GboardExpressiveLookRuntime.toolbarTopSpacingDp(true, false, true));
        // Emoji / GIF headers reuse the same holder with neither sunburst keys nor candidates.
        Assert.assertEquals(0, GboardExpressiveLookRuntime.toolbarTopSpacingDp(true, false));
        Assert.assertEquals(0, GboardExpressiveLookRuntime.toolbarTopSpacingDp(true, false, false));
        // Emoji row shown above the toolbar.
        Assert.assertEquals(0, GboardExpressiveLookRuntime.toolbarTopSpacingDp(false, true));
        Assert.assertEquals(0, GboardExpressiveLookRuntime.toolbarTopSpacingDp(false, false, true));
    }

    @Test
    public void toolbarSideSpacingAndIconScaleApplyToSunburstToolbar() {
        Assert.assertEquals(
                GboardExpressiveLookRuntime.TOOLBAR_SIDE_SPACING_DP,
                GboardExpressiveLookRuntime.toolbarSideSpacingDp(true));
        Assert.assertEquals(0, GboardExpressiveLookRuntime.toolbarSideSpacingDp(false));
        Assert.assertTrue(GboardExpressiveLookRuntime.TOOLBAR_ACCESS_POINT_ICON_SCALE > 1.0f);
    }

    @Test
    public void keyboardEntrancePlaysOnlyForTheFirstViewInAWindow() {
        // Genuine window show: bounce on and system animations on.
        Assert.assertTrue(GboardExpressiveLookRuntime.shouldAnimateKeyboardEntrance(
                false, true, true));
        // Panel switch (?123 / ABC) inside an already-showing window must not
        // replay the slide, even with key bounce enabled (issue #293).
        Assert.assertFalse(GboardExpressiveLookRuntime.shouldAnimateKeyboardEntrance(
                true, true, true));
        Assert.assertFalse(GboardExpressiveLookRuntime.shouldAnimateKeyboardEntrance(
                false, false, true));
        Assert.assertFalse(GboardExpressiveLookRuntime.shouldAnimateKeyboardEntrance(
                false, true, false));
    }

    @Test
    public void headerTopSpacingNeverShrinksOnceApplied() {
        // Crossfade gaps during a panel switch momentarily compute 0 spacing;
        // the header must keep its height instead of resizing the IME (issue #293).
        Assert.assertEquals(24, GboardExpressiveLookRuntime.effectiveTopSpacingPx(0, 24));
        Assert.assertEquals(24, GboardExpressiveLookRuntime.effectiveTopSpacingPx(24, 24));
        Assert.assertEquals(24, GboardExpressiveLookRuntime.effectiveTopSpacingPx(24, 0));
        Assert.assertEquals(0, GboardExpressiveLookRuntime.effectiveTopSpacingPx(0, 0));
    }

    @Test
    public void headerSpacingIsAppliedWithoutATranslationAnimation() throws Exception {
        // Gboard resets the incoming header's height on every panel bind, so
        // re-applying the top spacing must happen instantly in pre-draw.
        // Animating it slid the toolbar on every switch and cancelling the
        // shared animator interrupted Gboard's crossfade (bounce + flash,
        // issue #293, confirmed on device).
        String source = new String(Files.readAllBytes(Path.of(
                "src/main/java/com/akshaykadam/pixelboard/extension/keyboard/"
                        + "GboardExpressiveLookRuntime.java")), StandardCharsets.UTF_8);

        Assert.assertFalse(source.contains("headerView.animate()"));
        Assert.assertFalse(source.contains("animateTopShift"));
        Assert.assertTrue(source.contains("effectiveTopSpacingPx"));
        // When spacing changes in pre-draw (panel bind), skip that draw so
        // the stock-height layout is never rendered for a frame.
        Assert.assertTrue(source.contains("return !layoutChanged;"));
    }

    @Test
    public void keyboardEntranceSlideSkipsViewsGboardHasTransformed() {
        Assert.assertTrue(GboardExpressiveLookRuntime.canSlideKeyboardEntrance(1f, 1f, 0f, 0f));
        // One-handed mode shrinks and shifts the keyboard view.
        Assert.assertFalse(GboardExpressiveLookRuntime.canSlideKeyboardEntrance(0.8f, 0.8f, 0f, 0f));
        Assert.assertFalse(GboardExpressiveLookRuntime.canSlideKeyboardEntrance(1f, 1f, 120f, 0f));
        Assert.assertFalse(GboardExpressiveLookRuntime.canSlideKeyboardEntrance(1f, 1f, 0f, 40f));
    }

    @Test
    public void headerSunburstIsFifteenPercentWiderAndFitsInsideTheKey() {
        Assert.assertEquals(36.8f, GboardExpressiveLookRuntime.sunburstDiameter(40, 1f, false), 0.001f);
        Assert.assertEquals(32f, GboardExpressiveLookRuntime.sunburstDiameter(40, 1f, true), 0.001f);
    }

    @Test
    public void headerSunburstStopsGrowingAboveTheStockCircleSize() {
        Assert.assertEquals(39.1f, GboardExpressiveLookRuntime.sunburstDiameter(60, 1f, false), 0.001f);
        Assert.assertEquals(78.2f, GboardExpressiveLookRuntime.sunburstDiameter(120, 2f, false), 0.001f);
        Assert.assertEquals(48f, GboardExpressiveLookRuntime.sunburstDiameter(60, 1f, true), 0.001f);
    }
}

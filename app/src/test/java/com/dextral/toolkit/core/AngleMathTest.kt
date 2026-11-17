package com.dextral.toolkit.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AngleMathTest {
    @Test fun normalizeWraps() {
        assertEquals(0.0, AngleMath.normalize360(360.0), 1e-9)
        assertEquals(350.0, AngleMath.normalize360(-10.0), 1e-9)
        assertEquals(10.0, AngleMath.normalize360(730.0), 1e-9)
    }

    @Test fun deltaTakesShortestArc() {
        assertEquals(2.0, AngleMath.delta(359.0, 1.0), 1e-9)
        assertEquals(-2.0, AngleMath.delta(1.0, 359.0), 1e-9)
        assertEquals(90.0, AngleMath.delta(0.0, 90.0), 1e-9)
    }

    @Test fun lowPassWrapsAroundNorth() {
        assertEquals(0.0, AngleMath.lowPassAngle(359.0, 1.0, 0.5), 1e-9)
        assertEquals(0.0, AngleMath.lowPassAngle(1.0, 359.0, 0.5), 1e-9)
        assertEquals(355.0, AngleMath.lowPassAngle(350.0, 360.0, 0.5), 1e-9)
    }

    @Test fun lowPassConvergesAndAlphaOneJumps() {
        var h = 0.0
        repeat(60) { h = AngleMath.lowPassAngle(h, 90.0, 0.2) }
        assertEquals(90.0, h, 0.01)
        assertEquals(45.0, AngleMath.lowPassAngle(10.0, 45.0, 1.0), 1e-9)
        assertEquals(5f, AngleMath.lowPass(0f, 10f, 0.5f), 1e-6f)
    }

    @Test fun declination() {
        assertEquals(5.0, AngleMath.toTrueNorth(355.0, 10.0), 1e-9)
        assertEquals(355.0, AngleMath.toTrueNorth(5.0, -10.0), 1e-9)
        assertEquals(100.0, AngleMath.toTrueNorth(100.0, 0.0), 1e-9)
    }

    @Test fun cardinals() {
        assertEquals("N", AngleMath.cardinal(0.0))
        assertEquals("N", AngleMath.cardinal(359.0))
        assertEquals("N", AngleMath.cardinal(22.4))
        assertEquals("NE", AngleMath.cardinal(22.6))
        assertEquals("E", AngleMath.cardinal(90.0))
        assertEquals("S", AngleMath.cardinal(180.0))
        assertEquals("W", AngleMath.cardinal(270.0))
        assertEquals("NW", AngleMath.cardinal(315.0))
    }

    @Test fun levelFlatAndTilted() {
        val (x, y) = LevelMath.surfaceTilt(0f, 0f, 9.81f)
        assertEquals(0.0, x, 1e-9); assertEquals(0.0, y, 1e-9)
        assertEquals(0.0, LevelMath.totalTilt(0f, 0f, 9.81f), 1e-9)
        val g = 9.81
        val ax = (g * Math.sin(Math.toRadians(30.0))).toFloat()
        val az = (g * Math.cos(Math.toRadians(30.0))).toFloat()
        assertEquals(30.0, LevelMath.surfaceTilt(ax, 0f, az).first, 0.01)
        assertEquals(30.0, LevelMath.totalTilt(ax, 0f, az), 0.01)
    }

    @Test fun barAngleZeroOnAnyEdge() {
        assertEquals(0.0, LevelMath.barAngle(0f, 9.81f), 1e-9)
        assertEquals(0.0, LevelMath.barAngle(9.81f, 0f), 1e-9)
        assertEquals(0.0, LevelMath.barAngle(0f, -9.81f), 1e-9)
        val g = 9.81
        val a = LevelMath.barAngle((g * Math.sin(Math.toRadians(10.0))).toFloat(), (g * Math.cos(Math.toRadians(10.0))).toFloat())
        assertEquals(10.0, a, 0.01)
    }

    @Test fun elevation() {
        assertEquals(90.0, LevelMath.elevation(0f, 9.81f, 0f), 1e-9)
        assertEquals(0.0, LevelMath.elevation(0f, 0f, 9.81f), 1e-9)
        assertEquals(-90.0, LevelMath.elevation(0f, -9.81f, 0f), 1e-9)
    }

    @Test fun levelToleranceAndBubble() {
        assertTrue(LevelMath.isLevel(0.4)); assertTrue(LevelMath.isLevel(-0.5)); assertFalse(LevelMath.isLevel(0.6))
        assertEquals(0.5, LevelMath.bubble(10.0, 20.0), 1e-9)
        assertEquals(-1.0, LevelMath.bubble(-45.0, 20.0), 1e-9)
    }

    @Test fun rulerPxMm() {
        assertEquals(25.4, RulerMath.pxToMm(160.0, 160.0), 1e-9)
        assertEquals(160.0, RulerMath.mmToPx(25.4, 160.0), 1e-9)
        assertEquals(85.6, RulerMath.pxToMm(RulerMath.mmToPx(85.6, 300.0), 300.0), 1e-9)
    }

    @Test fun rulerCalibrationScale() {
        val claimed = RulerMath.mmToPx(85.6, 300.0)
        assertEquals(0.9, RulerMath.calibrationScale(85.6, claimed * 0.9, 300.0), 1e-9)
        assertEquals(1.0, RulerMath.calibrationScale(85.6, claimed, 300.0), 1e-9)
    }

    @Test fun soundDb() {
        assertEquals(0.0, SoundMath.rmsToDb(0.0), 1e-9)          // silence clamps at 0
        assertEquals(87.0, SoundMath.rmsToDb(23170.0), 0.1)      // full-scale sine ~ -3 dBFS
        assertEquals(10.0, SoundMath.rms(shortArrayOf(10, -10, 10, -10), 4), 1e-9)
        assertEquals("Quiet", SoundMath.label(30.0))
        assertEquals("Very loud", SoundMath.label(90.0))
    }
}

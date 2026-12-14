package com.music.bitchord.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VinylGrooveMapperTest {

    @Test
    fun playableRadiusBoundariesAndTrackGrooveBoundariesAreExact() {
        val firstTrackStart = VinylGrooveMapper.calculateNeedleRadiusRatio(
            trackIndex = 0,
            totalTracks = 4,
            progress = 0f,
        )
        val firstTrackEnd = VinylGrooveMapper.calculateNeedleRadiusRatio(
            trackIndex = 0,
            totalTracks = 4,
            progress = 1f,
        )
        val secondTrackStart = VinylGrooveMapper.calculateNeedleRadiusRatio(
            trackIndex = 1,
            totalTracks = 4,
            progress = 0f,
        )
        val lastTrackEnd = VinylGrooveMapper.calculateNeedleRadiusRatio(
            trackIndex = 3,
            totalTracks = 4,
            progress = 1f,
        )

        assertEquals(VinylGrooveMapper.OUTER_RADIUS_RATIO, firstTrackStart, 0.000001f)
        assertEquals(firstTrackEnd, secondTrackStart, 0.000001f)
        assertEquals(VinylGrooveMapper.INNER_RADIUS_RATIO, lastTrackEnd, 0.000001f)
    }

    @Test
    fun touchOnGrooveBoundarySelectsTheNextTrackStart() {
        val side = VinylGrooveMapper.getSideInfo(trackIndex = 0, totalTracks = 4)
        val boundaryRadius = VinylGrooveMapper.calculateNeedleRadiusRatio(1, 4, 0f)

        val target = VinylGrooveMapper.resolveTouchToGroove(boundaryRadius, side)

        assertEquals(1, target.trackIndex)
        assertEquals(0f, target.progress, 0f)
    }

    @Test
    fun sideInfoPaginatesTwelveTracksAndKeepsShortFinalSide() {
        val firstSideLastTrack = VinylGrooveMapper.getSideInfo(trackIndex = 11, totalTracks = 25)
        val secondSideFirstTrack = VinylGrooveMapper.getSideInfo(trackIndex = 12, totalTracks = 25)
        val finalSide = VinylGrooveMapper.getSideInfo(trackIndex = 24, totalTracks = 25)

        assertEquals(0, firstSideLastTrack.sideIndex)
        assertEquals(11, firstSideLastTrack.trackIndexInSide)
        assertEquals(12, firstSideLastTrack.trackCount)
        assertEquals(1, secondSideFirstTrack.sideIndex)
        assertEquals(12, secondSideFirstTrack.firstTrackIndex)
        assertEquals(0, secondSideFirstTrack.trackIndexInSide)
        assertEquals(2, finalSide.sideIndex)
        assertEquals(24, finalSide.firstTrackIndex)
        assertEquals(1, finalSide.trackCount)
        assertEquals(0, finalSide.trackIndexInSide)
    }

    @Test
    fun touchNearStartOfGrooveSnapsToTrackStart() {
        val side = VinylGrooveMapper.getSideInfo(trackIndex = 0, totalTracks = 4)
        val radiusAtEightPercent = VinylGrooveMapper.calculateNeedleRadiusRatio(1, 4, 0.08f)
        val radiusJustPastEightPercent = VinylGrooveMapper.calculateNeedleRadiusRatio(1, 4, 0.081f)

        val recordRadius = 500f
        val snapped = VinylGrooveMapper.resolveTouchToGroove(
            touchRadius = radiusAtEightPercent * recordRadius,
            recordRadius = recordRadius,
            side = side,
        )
        val retained = VinylGrooveMapper.resolveTouchToGroove(
            touchRadius = radiusJustPastEightPercent * recordRadius,
            recordRadius = recordRadius,
            side = side,
        )

        assertEquals(1, snapped.trackIndex)
        assertEquals(0f, snapped.progress, 0f)
        assertEquals(
            VinylGrooveMapper.calculateNeedleRadiusRatio(1, 4, 0f),
            snapped.radiusRatio,
            0.000001f,
        )
        assertEquals(1, retained.trackIndex)
        assertEquals(0.081f, retained.progress, 0.00001f)
    }

    @Test
    fun calculatedNeedleRadiusRoundTripsToTrackAndLocalProgress() {
        val totalTracks = 17
        for (trackIndex in 0 until totalTracks) {
            val side = VinylGrooveMapper.getSideInfo(trackIndex, totalTracks)
            for (progress in listOf(0.1f, 0.25f, 0.5f, 0.75f, 0.9f)) {
                val radius = VinylGrooveMapper.calculateNeedleRadiusRatio(trackIndex, totalTracks, progress)
                val resolved = VinylGrooveMapper.resolveTouchToGroove(radius, side)

                assertEquals(trackIndex, resolved.trackIndex)
                assertEquals(progress, resolved.progress, 0.0001f)
                assertEquals(radius, resolved.radiusRatio, 0.00001f)
            }
        }
    }

    @Test
    fun radiusOutsidePlayableAreaClampsToOuterAndInnerGrooves() {
        val side = VinylGrooveMapper.getSideInfo(trackIndex = 0, totalTracks = 3)

        val outer = VinylGrooveMapper.resolveTouchToGroove(1f, side)
        val inner = VinylGrooveMapper.resolveTouchToGroove(0f, side)

        assertEquals(0, outer.trackIndex)
        assertEquals(0f, outer.progress, 0f)
        assertEquals(2, inner.trackIndex)
        assertEquals(1f, inner.progress, 0f)
        assertTrue(inner.radiusRatio >= VinylGrooveMapper.INNER_RADIUS_RATIO)
    }

    @Test
    fun tonearmAngleMovesAcrossPlayableGrooves() {
        val outerAngle = VinylGrooveMapper.calculateTonearmAngleDegrees(
            radiusRatio = VinylGrooveMapper.OUTER_RADIUS_RATIO,
            tonearmReachRatio = 1.5f,
            pivotToCenterDistanceRatio = 1.5f,
        )
        val innerAngle = VinylGrooveMapper.calculateTonearmAngleDegrees(
            radiusRatio = VinylGrooveMapper.INNER_RADIUS_RATIO,
            tonearmReachRatio = 1.5f,
            pivotToCenterDistanceRatio = 1.5f,
        )

        assertTrue(outerAngle < innerAngle)
        assertTrue(outerAngle.isFinite())
        assertTrue(innerAngle.isFinite())
    }
}

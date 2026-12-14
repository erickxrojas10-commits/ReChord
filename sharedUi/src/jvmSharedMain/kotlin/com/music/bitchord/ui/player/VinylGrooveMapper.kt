package com.music.bitchord.ui.player

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.roundToInt

object VinylGrooveMapper {
    const val DEFAULT_MAX_TRACKS_PER_SIDE = 12
    const val OUTER_RADIUS_RATIO = 0.952f
    const val INNER_RADIUS_RATIO = 0.565f
    const val GROOVE_START_SNAP_FRACTION = 0.08f

    data class SideInfo internal constructor(
        val sideIndex: Int,
        val firstTrackIndex: Int,
        val trackCount: Int,
        val trackIndexInSide: Int,
    )

    data class GrooveTarget(
        val trackIndex: Int,
        val progress: Float,
        val radiusRatio: Float,
    )

    fun getSideInfo(
        trackIndex: Int,
        totalTracks: Int,
        maxTracksPerSide: Int = DEFAULT_MAX_TRACKS_PER_SIDE,
    ): SideInfo {
        require(totalTracks > 0) { "totalTracks must be positive" }
        require(trackIndex in 0 until totalTracks) { "trackIndex must be within the queue" }
        require(maxTracksPerSide in 1..DEFAULT_MAX_TRACKS_PER_SIDE) {
            "maxTracksPerSide must be between 1 and $DEFAULT_MAX_TRACKS_PER_SIDE"
        }

        val sideIndex = trackIndex / maxTracksPerSide
        val firstTrackIndex = sideIndex * maxTracksPerSide
        val trackCount = minOf(maxTracksPerSide, totalTracks - firstTrackIndex)
        return SideInfo(
            sideIndex = sideIndex,
            firstTrackIndex = firstTrackIndex,
            trackCount = trackCount,
            trackIndexInSide = trackIndex - firstTrackIndex,
        )
    }

    fun calculateNeedleRadiusRatio(
        trackIndex: Int,
        totalTracks: Int,
        progress: Float,
        maxTracksPerSide: Int = DEFAULT_MAX_TRACKS_PER_SIDE,
    ): Float {
        require(progress.isFinite()) { "progress must be finite" }
        val side = getSideInfo(trackIndex, totalTracks, maxTracksPerSide)
        val boundedProgress = progress.coerceIn(0f, 1f)
        val grooveProgress = (side.trackIndexInSide + boundedProgress) / side.trackCount
        return OUTER_RADIUS_RATIO -
            (OUTER_RADIUS_RATIO - INNER_RADIUS_RATIO) * grooveProgress
    }

    fun resolveTouchToGroove(
        touchRadiusRatio: Float,
        side: SideInfo,
    ): GrooveTarget {
        require(touchRadiusRatio.isFinite()) { "touchRadiusRatio must be finite" }
        require(side.trackCount > 0) { "side must contain at least one track" }

        val radius = touchRadiusRatio.coerceIn(INNER_RADIUS_RATIO, OUTER_RADIUS_RATIO)
        val grooveWidth = (OUTER_RADIUS_RATIO - INNER_RADIUS_RATIO) / side.trackCount
        val rawGroovePosition = (OUTER_RADIUS_RATIO - radius) / grooveWidth
        val nearestBoundary = rawGroovePosition.roundToInt()
        val groovePosition = if (abs(rawGroovePosition - nearestBoundary) <= 0.00001f) {
            nearestBoundary.toFloat()
        } else {
            rawGroovePosition
        }
        val lastTrackPosition = side.trackCount.toFloat()

        val localTrackIndex: Int
        val rawProgress: Float
        if (groovePosition >= lastTrackPosition) {
            localTrackIndex = side.trackCount - 1
            rawProgress = 1f
        } else {
            localTrackIndex = groovePosition.toInt().coerceIn(0, side.trackCount - 1)
            rawProgress = (groovePosition - localTrackIndex).coerceIn(0f, 1f)
        }

        val progress = if (rawProgress <= GROOVE_START_SNAP_FRACTION) 0f else rawProgress
        val grooveProgress = (localTrackIndex + progress) / side.trackCount
        val resolvedRadius = OUTER_RADIUS_RATIO -
            (OUTER_RADIUS_RATIO - INNER_RADIUS_RATIO) * grooveProgress
        return GrooveTarget(
            trackIndex = side.firstTrackIndex + localTrackIndex,
            progress = progress,
            radiusRatio = resolvedRadius,
        )
    }

    fun resolveTouchToGroove(
        touchRadius: Float,
        recordRadius: Float,
        side: SideInfo,
    ): GrooveTarget {
        require(touchRadius.isFinite()) { "touchRadius must be finite" }
        require(recordRadius.isFinite() && recordRadius > 0f) {
            "recordRadius must be finite and positive"
        }
        return resolveTouchToGroove(touchRadius / recordRadius, side)
    }

    fun calculateTonearmAngleDegrees(
        radiusRatio: Float,
        tonearmReachRatio: Float,
        pivotToCenterDistanceRatio: Float,
        pivotToCenterAngleDegrees: Float = 0f,
    ): Float {
        require(radiusRatio.isFinite()) { "radiusRatio must be finite" }
        require(tonearmReachRatio.isFinite() && tonearmReachRatio > 0f) {
            "tonearmReachRatio must be finite and positive"
        }
        require(pivotToCenterDistanceRatio.isFinite() && pivotToCenterDistanceRatio > 0f) {
            "pivotToCenterDistanceRatio must be finite and positive"
        }
        require(pivotToCenterAngleDegrees.isFinite()) { "pivotToCenterAngleDegrees must be finite" }

        val radius = radiusRatio.coerceIn(INNER_RADIUS_RATIO, OUTER_RADIUS_RATIO)
        val cosine = (
            tonearmReachRatio * tonearmReachRatio +
                pivotToCenterDistanceRatio * pivotToCenterDistanceRatio -
                radius * radius
            ) / (2f * tonearmReachRatio * pivotToCenterDistanceRatio)
        val angleRadians = acos(cosine.coerceIn(-1f, 1f).toDouble())
        val angleDegrees = (angleRadians * 180.0 / PI).toFloat()
        return pivotToCenterAngleDegrees - angleDegrees
    }
}

package com.irodori.walk.track

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1本の彩色単位。startMeters はセッション内の累積歩行距離で、
 * ここから色相(=世界にどれだけ彩りを加えたか)が決まる。
 */
data class TrailSegment(
    val points: List<TrackPoint>,
    val startMeters: Double,
)

/**
 * 1セッション分の GPS 点列を、色を進めるための小さなセグメント列に分割する。
 * 純粋ロジック(Android 非依存)なので JVM 単体テストで検証できる。
 */
object TrailBuilder {

    /** この距離ごとに新しいセグメント(=次の色)に切り替える */
    const val SEGMENT_METERS = 120.0

    /** 点間がこれ以上離れていたら GPS 飛び・移動手段変更とみなし線を切る */
    const val GAP_METERS = 150.0
    const val GAP_MILLIS = 90_000L

    fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    /** points は 1 セッション分・時刻昇順であること */
    fun build(points: List<TrackPoint>): List<TrailSegment> {
        if (points.size < 2) return emptyList()

        val segments = mutableListOf<TrailSegment>()
        var current = mutableListOf(points.first())
        var segmentStartMeters = 0.0
        var cumulativeMeters = 0.0

        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val next = points[i]
            val step = haversineMeters(prev.lat, prev.lng, next.lat, next.lng)
            val isGap = step > GAP_METERS || next.timeMillis - prev.timeMillis > GAP_MILLIS

            if (isGap) {
                if (current.size >= 2) segments += TrailSegment(current, segmentStartMeters)
                current = mutableListOf(next)
                segmentStartMeters = cumulativeMeters
                continue
            }

            cumulativeMeters += step
            current += next

            if (cumulativeMeters - segmentStartMeters >= SEGMENT_METERS) {
                segments += TrailSegment(current, segmentStartMeters)
                // 境界点を共有して線を途切れさせない
                current = mutableListOf(next)
                segmentStartMeters = cumulativeMeters
            }
        }
        if (current.size >= 2) segments += TrailSegment(current, segmentStartMeters)
        return segments
    }
}

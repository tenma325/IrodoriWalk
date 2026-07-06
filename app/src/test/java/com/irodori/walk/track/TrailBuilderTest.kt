package com.irodori.walk.track

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrailBuilderTest {

    // 緯度 0.001° ≈ 111.2m を利用してテスト点列を作る
    private fun point(i: Int, latStep: Double, timeStepMs: Long = 10_000L) =
        TrackPoint(sessionId = 1L, lat = 35.0 + i * latStep, lng = 139.0, timeMillis = i * timeStepMs)

    @Test
    fun haversine_knownDistance() {
        // 緯度差 0.001° はおよそ 111.2m
        val d = TrailBuilder.haversineMeters(35.0, 139.0, 35.001, 139.0)
        assertEquals(111.2, d, 1.0)
    }

    @Test
    fun build_emptyAndSinglePoint_returnsNoSegments() {
        assertTrue(TrailBuilder.build(emptyList()).isEmpty())
        assertTrue(TrailBuilder.build(listOf(point(0, 0.0))).isEmpty())
    }

    @Test
    fun build_splitsByDistance() {
        // 約 55.6m 間隔 × 10点 = 約 500m → 120m ごとに切って 4 セグメント前後になる
        val points = (0 until 10).map { point(it, 0.0005) }
        val segments = TrailBuilder.build(points)

        assertTrue("expected multiple segments, got ${segments.size}", segments.size in 3..5)
        // startMeters は単調増加
        val starts = segments.map { it.startMeters }
        assertEquals(starts, starts.sorted())
        // 隣接セグメントは境界点を共有する(線が途切れない)
        for (i in 1 until segments.size) {
            assertEquals(segments[i - 1].points.last(), segments[i].points.first())
        }
    }

    @Test
    fun build_breaksLineOnGpsJump() {
        // 前半 4 点は 55.6m 間隔、その後 0.01°(約1112m)ジャンプ、後半 4 点
        val first = (0 until 4).map { point(it, 0.0005) }
        val jumped = (0 until 4).map {
            TrackPoint(sessionId = 1L, lat = 35.1 + it * 0.0005, lng = 139.0, timeMillis = 100_000L + it * 10_000L)
        }
        val segments = TrailBuilder.build(first + jumped)

        // ジャンプ点をまたぐセグメントが存在しない
        for (seg in segments) {
            for (i in 1 until seg.points.size) {
                val step = TrailBuilder.haversineMeters(
                    seg.points[i - 1].lat, seg.points[i - 1].lng,
                    seg.points[i].lat, seg.points[i].lng,
                )
                assertTrue("segment contains a jump of ${step}m", step <= TrailBuilder.GAP_METERS)
            }
        }
    }

    @Test
    fun build_breaksLineOnLongPause() {
        // 4点目と5点目の間に GAP_MILLIS 超の停止
        val before = (0 until 4).map { point(it, 0.0005) }
        val after = (4 until 8).map {
            TrackPoint(sessionId = 1L, lat = 35.0 + it * 0.0005, lng = 139.0, timeMillis = it * 10_000L + 200_000L)
        }
        val segments = TrailBuilder.build(before + after)
        for (seg in segments) {
            for (i in 1 until seg.points.size) {
                assertTrue(seg.points[i].timeMillis - seg.points[i - 1].timeMillis <= TrailBuilder.GAP_MILLIS)
            }
        }
    }
}

package com.irodori.walk.ui

import android.content.Context
import android.content.Intent
import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.irodori.walk.R
import com.irodori.walk.track.LocationTrackingService
import com.irodori.walk.track.TrailSegment
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.plugins.annotation.LineManager
import org.maplibre.android.plugins.annotation.LineOptions

/** 2km 歩くと色相が一周する */
private const val METERS_PER_HUE_CYCLE = 2_000.0

private val DEFAULT_CENTER = LatLng(35.681236, 139.767125) // 東京駅

private fun trailColorHex(startMeters: Double, theme: MapColorTheme): String {
    val hue = ((startMeters / METERS_PER_HUE_CYCLE) * 360.0 % 360.0).toFloat()
    val (saturation, value) = when (theme) {
        MapColorTheme.CLASSIC -> 0.80f to 0.90f
        MapColorTheme.PASTEL -> 0.32f to 1.00f
    }
    val rgb = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
    return String.format("#%06X", 0xFFFFFF and rgb)
}

@RawRes
private fun styleRes(theme: MapColorTheme): Int = when (theme) {
    MapColorTheme.CLASSIC -> R.raw.map_style_grayscale
    MapColorTheme.PASTEL -> R.raw.map_style_pastel
}

private fun loadStyleJson(context: Context, @RawRes res: Int): String =
    context.resources.openRawResource(res).bufferedReader().use { it.readText() }

@Composable
fun MapScreen(viewModel: TrackViewModel = viewModel()) {
    val context = LocalContext.current
    val trails by viewModel.trails.collectAsState()
    val theme by viewModel.theme.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context)
    }

    // MapView のライフサイクルを Compose に接続する
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    var lineManager by remember { mutableStateOf<LineManager?>(null) }
    var centeredOnTrail by remember { mutableStateOf(false) }

    // 初期カメラ位置(記録があれば後続の Effect が上書きする)
    LaunchedEffect(Unit) {
        mapView.getMapAsync { map ->
            map.cameraPosition =
                CameraPosition.Builder().target(DEFAULT_CENTER).zoom(13.0).build()
        }
    }

    // テーマ変更でスタイルを再読込し、線描画マネージャを作り直す
    LaunchedEffect(theme) {
        val json = loadStyleJson(context, styleRes(theme))
        mapView.getMapAsync { map ->
            map.setStyle(Style.Builder().fromJson(json)) { style ->
                lineManager?.onDestroy()
                lineManager = LineManager(mapView, map, style)
            }
        }
    }

    // 軌跡・テーマ・マネージャのいずれかが変わったら彩りを描き直す
    LaunchedEffect(trails, theme, lineManager) {
        val manager = lineManager ?: return@LaunchedEffect
        manager.deleteAll()
        trails.forEach { segment -> drawSegment(manager, segment, theme) }
    }

    // 最後に彩った場所から再開する(初回のみ)
    LaunchedEffect(trails.isNotEmpty()) {
        if (centeredOnTrail) return@LaunchedEffect
        val last = trails.lastOrNull()?.points?.lastOrNull() ?: return@LaunchedEffect
        centeredOnTrail = true
        mapView.getMapAsync { map ->
            map.cameraPosition =
                CameraPosition.Builder().target(LatLng(last.lat, last.lng)).zoom(15.0).build()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

        Row(
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(8.dp),
        ) {
            FilterChip(
                selected = theme == MapColorTheme.CLASSIC,
                onClick = { viewModel.setTheme(MapColorTheme.CLASSIC) },
                label = { Text(stringResource(R.string.theme_classic)) },
                modifier = Modifier.padding(end = 8.dp),
            )
            FilterChip(
                selected = theme == MapColorTheme.PASTEL,
                onClick = { viewModel.setTheme(MapColorTheme.PASTEL) },
                label = { Text(stringResource(R.string.theme_pastel)) },
            )
        }

        ExtendedFloatingActionButton(
            onClick = {
                val intent = Intent(context, LocationTrackingService::class.java)
                if (isRecording) context.stopService(intent)
                else context.startForegroundService(intent)
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp),
        ) {
            Text(
                stringResource(
                    if (isRecording) R.string.stop_recording else R.string.start_recording,
                ),
            )
        }
    }
}

private fun drawSegment(manager: LineManager, segment: TrailSegment, theme: MapColorTheme) {
    val latLngs = segment.points.map { LatLng(it.lat, it.lng) }
    val colorHex = trailColorHex(segment.startMeters, theme)
    when (theme) {
        MapColorTheme.CLASSIC -> {
            manager.create(
                LineOptions()
                    .withLatLngs(latLngs)
                    .withLineColor(colorHex)
                    .withLineWidth(5f)
                    .withLineJoin("round"),
            )
        }
        MapColorTheme.PASTEL -> {
            // 水彩風: 太い滲み + 細い芯の二重ストローク
            manager.create(
                LineOptions()
                    .withLatLngs(latLngs)
                    .withLineColor(colorHex)
                    .withLineOpacity(0.30f)
                    .withLineWidth(12f)
                    .withLineJoin("round"),
            )
            manager.create(
                LineOptions()
                    .withLatLngs(latLngs)
                    .withLineColor(colorHex)
                    .withLineOpacity(0.75f)
                    .withLineWidth(4f)
                    .withLineJoin("round"),
            )
        }
    }
}

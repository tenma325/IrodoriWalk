package com.irodori.walk.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.irodori.walk.track.LocationTrackingService
import com.irodori.walk.track.TrackDatabase
import com.irodori.walk.track.TrailBuilder
import com.irodori.walk.track.TrailSegment
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrackViewModel(app: Application) : AndroidViewModel(app) {

    /** 全セッションの彩色セグメント。startMeters はセッション内累積距離 */
    val trails: StateFlow<List<TrailSegment>> =
        TrackDatabase.get(app).dao().observeAll()
            .map { points ->
                points.groupBy { it.sessionId }
                    .values
                    .flatMap { session -> TrailBuilder.build(session.sortedBy { it.timeMillis }) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val theme: StateFlow<MapColorTheme> =
        ThemeSetting.flow(app)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MapColorTheme.CLASSIC)

    val isRecording: StateFlow<Boolean> = LocationTrackingService.isRunning

    fun setTheme(theme: MapColorTheme) {
        viewModelScope.launch { ThemeSetting.set(getApplication(), theme) }
    }
}

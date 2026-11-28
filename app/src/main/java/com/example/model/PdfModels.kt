package com.example.model

import androidx.annotation.StringRes
import com.example.R

data class RecentDocument(
    val uri: String,
    val title: String,
    val lastPage: Int,
    val totalPages: Int,
    val lastOpenedAt: Long,
    val thumbnailPath: String? = null
) {
    val progressFraction: Float
        get() = if (totalPages <= 0) 0f else ((lastPage + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

enum class ReadingMode(@StringRes val labelRes: Int) {
    NORMAL(R.string.mode_normal),
    NIGHT_INVERT(R.string.mode_night_invert),
    WARM_SEPIA(R.string.mode_warm_sepia);

    companion object {
        fun fromName(name: String?): ReadingMode =
            entries.firstOrNull { it.name == name } ?: NORMAL
    }
}

enum class ZoomMode(@StringRes val labelRes: Int, val scaleMultiplier: Float) {
    FIT_PAGE(R.string.zoom_fit_page, 1.0f),
    FIT_WIDTH(R.string.zoom_fit_width, 1.0f),
    ZOOM_125(R.string.zoom_125, 1.25f),
    ZOOM_150(R.string.zoom_150, 1.50f),
    ZOOM_200(R.string.zoom_200, 2.00f);

    val isScrollable: Boolean
        get() = this != FIT_PAGE

    companion object {
        fun fromName(name: String?): ZoomMode =
            entries.firstOrNull { it.name == name } ?: FIT_PAGE
    }
}

enum class AutoTurnInterval(@StringRes val labelRes: Int, val seconds: Int) {
    OFF(R.string.auto_turn_off, 0),
    SEC_10(R.string.auto_turn_10s, 10),
    SEC_20(R.string.auto_turn_20s, 20),
    SEC_30(R.string.auto_turn_30s, 30);

    val isEnabled: Boolean
        get() = seconds > 0

    companion object {
        fun fromName(name: String?): AutoTurnInterval =
            entries.firstOrNull { it.name == name } ?: OFF
    }
}

data class ReaderSettings(
    val readingMode: ReadingMode = ReadingMode.NORMAL,
    val zoomMode: ZoomMode = ZoomMode.FIT_PAGE,
    val autoTurnInterval: AutoTurnInterval = AutoTurnInterval.OFF
)

sealed interface AppScreen {
    data object Home : AppScreen
    data object Reader : AppScreen
}

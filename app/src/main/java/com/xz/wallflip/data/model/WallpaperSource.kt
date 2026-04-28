package com.xz.wallflip.data.model

import android.net.Uri

sealed class WallpaperSource {
    data class LocalImage(val uri: Uri) : WallpaperSource()

    data class NetworkImage(val url: String) : WallpaperSource()

    data class SolidColor(val color: Int) : WallpaperSource()
}

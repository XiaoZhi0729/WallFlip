package com.xz.wallflip.domain.livewallpaper

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayableVideoWallpaperTest {
    @Test
    fun localImageWithVideoFieldsIsPlayableVideoWallpaper() {
        assertTrue(
            hasPlayableVideoWallpaperFields(
                isVideoWallpaper = true,
                livePhotoEnabled = true,
                livePhotoVideoFileName = "video.mp4"
            )
        )
    }

    @Test
    fun livePhotoIsNotPlayableVideoWallpaper() {
        assertFalse(
            hasPlayableVideoWallpaperFields(
                isVideoWallpaper = false,
                livePhotoEnabled = true,
                livePhotoVideoFileName = "live-photo.mp4"
            )
        )
    }

    @Test
    fun videoFlagWithoutVideoFileIsNotPlayableVideoWallpaper() {
        assertFalse(
            hasPlayableVideoWallpaperFields(
                isVideoWallpaper = true,
                livePhotoEnabled = true,
                livePhotoVideoFileName = null
            )
        )
    }
}

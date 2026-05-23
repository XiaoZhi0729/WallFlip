package com.xz.wallflip.navigation.transition.zoom

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Rect

class ZoomNavTransitionState {
    val sharedElements = mutableStateMapOf<String, @Composable () -> Unit>()
    val hiddenElementKeys = mutableStateListOf<String>()

    val sharedElementRects = mutableStateMapOf<String, Rect>()
    val sharedElementCorners = mutableMapOf<String, Float>() 

    fun registerSharedElement(key: String, content: @Composable () -> Unit) {
        sharedElements[key] = content
    }

    fun unregisterSharedElement(key: String) {
        sharedElements.remove(key)
        sharedElementRects.remove(key)
        sharedElementCorners.remove(key)
    }
}
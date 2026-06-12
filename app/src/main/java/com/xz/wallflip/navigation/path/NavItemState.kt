package com.xz.wallflip.navigation.path

import com.xz.wallflip.navigation.back.MutableBackTransformation
import com.xz.wallflip.navigation.transition.NavTransition
import com.xz.wallflip.navigation.transition.NavTransitionType

class NavItemState<T : Any>(
    val key: Int,
    val item: T,
    val transition: NavTransition,
    var sharedElementKey: String? = null,
    val transitionType: NavTransitionType
) {
    val backTransformation = MutableBackTransformation()
}
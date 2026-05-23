package pulsus.navigation.path

import pulsus.navigation.back.MutableBackTransformation
import pulsus.navigation.transition.NavTransition
import pulsus.navigation.transition.NavTransitionType

class NavItemState<T : Any>(
    val key: Int,
    val item: T,
    val transition: NavTransition,
    val sharedElementKey: String? = null,
    val transitionType: NavTransitionType
) {
    val backTransformation = MutableBackTransformation()
}
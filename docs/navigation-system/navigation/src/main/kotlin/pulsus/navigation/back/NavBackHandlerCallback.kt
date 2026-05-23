package pulsus.navigation.back

import androidx.activity.BackEventCompat

interface NavBackHandlerCallback {
    fun onBackStarted(event: BackEventCompat)
    fun onBackProgressed(event: BackEventCompat)
    fun onBackCancelled()
    fun onBackInvoked()
}
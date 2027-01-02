package com.riangle.nimbra.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDate
import kotlinx.coroutines.delay

/** The day it is, for what is said from it ("Yesterday", the lists' groups): everything is drawn again once it changes. */
val LocalToday = staticCompositionLocalOf<LocalDate> { LocalDate.now() }

/** Today, followed while the app is in front: past midnight, or after the phone's clock or time zone is changed. */
@Composable
fun rememberToday(): State<LocalDate> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(LocalDate.now(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDate.now()
                delay(30_000)
            }
        }
    }
}

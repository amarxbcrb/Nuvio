package com.nuvio.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nuvio.app.features.settings.AppIconOption
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.app_brand_name
import org.jetbrains.compose.resources.stringResource

/**
 * The animated Nuvio logo played once when the app opens (same animation as Nuvio upstream), over
 * a dark screen that fades away when it ends. The app loads underneath meanwhile.
 */
@Composable
internal fun LaunchIntroOverlay(
    visible: Boolean,
    icon: AppIconOption,
    onReady: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.EnterTransition.None,
        exit = fadeOut(tween(350)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                // Touches stay on the intro instead of reaching the screen below.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            contentAlignment = Alignment.Center,
        ) {
            LaunchAnimation(icon = icon, onReady = onReady, onFinished = onFinished)
        }
    }
}

internal fun launchAnimationPath(icon: AppIconOption): String =
    if (icon == AppIconOption.ORIGINAL) "files/splash.json" else "files/splash_${icon.key}.json"

/**
 * The animation's file is read as soon as the app process starts (before the first screen is
 * built), so the system splash only lasts as long as the system itself needs.
 */
internal object LaunchAnimationPreload {
    private val loads = mutableMapOf<String, kotlinx.coroutines.Deferred<String>>()

    fun start(path: String, scope: kotlinx.coroutines.CoroutineScope) {
        // Called on the main thread only, like json().
        if (loads[path] == null) {
            loads[path] = scope.async(kotlinx.coroutines.Dispatchers.Default) { Res.readBytes(path).decodeToString() }
        }
    }

    suspend fun json(path: String): String {
        val load = loads[path] ?: return Res.readBytes(path).decodeToString()
        return load.await()
    }
}

@Composable
internal fun LaunchAnimation(icon: AppIconOption, onReady: () -> Unit, onFinished: () -> Unit) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    val currentOnReady by rememberUpdatedState(onReady)
    val animationPath = launchAnimationPath(icon)
    val result = rememberLottieComposition(cache = null) {
        LottieCompositionSpec.JsonString(LaunchAnimationPreload.json(animationPath))
    }
    val progress = remember { Animatable(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(result.isComplete, lifecycle) {
        if (!result.isComplete) return@LaunchedEffect
        // The animation is read: the system splash can go, the logo takes over from its first frame.
        currentOnReady()
        result.value?.let { animation ->
            lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
            withFrameNanos { }
            progress.animateTo(1f, tween(animation.duration.inWholeMilliseconds.toInt(), easing = LinearEasing))
        }
        currentOnFinished()
    }

    val composition = result.value ?: return
    Image(
        painter = rememberLottiePainter(composition, progress = { progress.value }),
        contentDescription = stringResource(Res.string.app_brand_name),
        modifier = Modifier.size(220.dp),
    )
}

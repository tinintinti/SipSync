package com.example.sipsync.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith

// No swiping anywhere: pages fade and gently scale in place.
private val Decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val Accelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/** A new page opens: it fades in and grows from slightly smaller; the old one fades out. */
fun forwardTransform(): ContentTransform =
    (fadeIn(tween(300, 90, Decelerate)) +
        scaleIn(tween(380, 90, Decelerate), initialScale = 0.94f)) togetherWith
        fadeOut(tween(100, easing = Accelerate))

/** Going back: the page underneath fades in while the top one shrinks away and fades out. */
fun backwardTransform(): ContentTransform =
    fadeIn(tween(260, 60, Decelerate)) togetherWith
        (fadeOut(tween(160, easing = Accelerate)) +
            scaleOut(tween(220, easing = Accelerate), targetScale = 0.94f))

/** Bottom tabs: a quick cross-fade, nothing moves. */
@Suppress("UNUSED_PARAMETER")
fun tabTransform(forward: Boolean): ContentTransform =
    fadeIn(tween(220, 60, Decelerate)) togetherWith fadeOut(tween(110, easing = Accelerate))

/** Big changes (splash to login, login to the app): the new screen blooms in from slightly smaller. */
fun fadeThroughTransform(): ContentTransform =
    (fadeIn(tween(420, 110, Decelerate)) +
        scaleIn(tween(520, 110, Decelerate), initialScale = 0.92f)) togetherWith
        (fadeOut(tween(140, easing = Accelerate)) +
            scaleOut(tween(220, easing = Accelerate), targetScale = 1.04f))
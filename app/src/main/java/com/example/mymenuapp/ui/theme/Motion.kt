package com.example.mymenuapp.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

val SpatialFastSpring: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f)
val SpatialStandardSpring: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 700f)
val EffectsSpring: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 1600f)
val ExpressiveSpring: SpringSpec<Float> = spring(dampingRatio = 0.6f, stiffness = 800f)

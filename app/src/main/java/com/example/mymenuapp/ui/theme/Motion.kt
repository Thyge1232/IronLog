package com.example.mymenuapp.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

val SpatialFastSpring: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f)

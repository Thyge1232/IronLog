package com.example.mymenuapp.ui.screens.training.analytics

enum class AiCoachingFocus(val description: String, val specificQuestion: String) {
    STRENGTH(
        "Maximal strength (1RM). Focus on specificity and CNS recovery.",
        "What adjustments will optimize my 1RM progression over the next 4 weeks?"
    ),
    HYPERTROPHY(
        "Muscle growth. Focus on volume, progressive overload, and mind-muscle connection.",
        "Is my volume distribution optimal for hypertrophy? Which muscle groups need more focus?"
    ),
    PLATEAU_BREAKER(
        "Identify bottlenecks. Am I overreached, undertrained, or technically limited?",
        "What is the most likely cause of my stagnation, and how do I break through it?"
    ),
    RECOVERY(
        "Recovery & fatigue management. Analyze RPE trends and sleep/stress data.",
        "Is my recovery adequate for my training load? When should I deload?"
    )
}
package com.mochaive.voteit.navigation

import androidx.navigation3.runtime.NavKey

fun startRoute(hasSession: Boolean, profileComplete: Boolean): NavKey = when {
    !hasSession -> Routes.Login
    !profileComplete -> Routes.ProfileSetup
    else -> Routes.Feed()
}

fun stackAfterTab(stack: List<NavKey>, tab: NavKey): List<NavKey> =
    if (stack.lastOrNull()?.let { it::class == tab::class } == true) stack else listOf(tab)

fun stackAfterBack(stack: List<NavKey>): List<NavKey>? = when (stack.lastOrNull()) {
    is Routes.Result -> stack.dropLast(1)
    Routes.Question, Routes.Profile -> listOf(Routes.Feed())
    else -> null
}

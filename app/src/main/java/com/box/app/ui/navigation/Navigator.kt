package com.box.app.ui.navigation

import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey

class Navigator<T : NavKey>(
    val backStack: NavBackStack
) {
    fun push(key: T) {
        backStack.add(key)
    }

    fun pop() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun current(): T? = backStack.lastOrNull() as? T

    fun backStackSize(): Int = backStack.size
}

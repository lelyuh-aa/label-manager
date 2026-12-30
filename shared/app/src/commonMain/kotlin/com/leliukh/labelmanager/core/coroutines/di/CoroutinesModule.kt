package com.leliukh.labelmanager.core.coroutines.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create

/**
 * Marks the [CoroutineScope] that lives as long as the app, for work no screen owns. It is bound
 * with the qualifier `named<ApplicationScope>()` and injected with `@Qualifier(ApplicationScope::class)`.
 */
internal annotation class ApplicationScope

/**
 * App-wide coroutine bindings: the [ApplicationScope] scope, qualified with `named<ApplicationScope>()`.
 */
internal val coroutinesModule = module {
    single(named<ApplicationScope>()) { create(::buildApplicationScope) }
}

private fun buildApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

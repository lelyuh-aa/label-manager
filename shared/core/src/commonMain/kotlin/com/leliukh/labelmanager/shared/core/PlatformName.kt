package com.leliukh.labelmanager.shared.core

/**
 * The name of the platform the code runs on.
 *
 * It proves that shared code builds and runs on every target, until real shared code takes its place.
 */
public expect fun platformName(): String

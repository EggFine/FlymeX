package com.eggfine.flymex

/**
 * For the wheel of a mouse: after it a test in a browser waits forever, while a real page comes to rest. Also for a test
 * that compares two runs. A browser only waits for the one run that a test returns, so every other test has to return its own.
 */
@OptIn(ExperimentalMultiplatform::class)
@OptionalExpectation
expect annotation class IgnoreOnWeb()

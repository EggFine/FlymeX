package com.eggfine.flymex

/**
 * For the wheel of a mouse: Compose for a native Mac app reads its way from the event of the system, which a test does not have,
 * so there the wheel never turns. The same test runs with Java on a Mac.
 */
@OptIn(ExperimentalMultiplatform::class)
@OptionalExpectation
expect annotation class IgnoreOnMac()

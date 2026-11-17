package com.dextral.toolkit.ads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialPolicyTest {
    private val policy = InterstitialPolicy(minActions = 3, minIntervalMs = 240_000L)

    @Test fun notBeforeEnoughSwitches() = assertFalse(policy.canShow(2, 0L, 1_000_000L))
    @Test fun firstAdAfterEnoughSwitches() = assertTrue(policy.canShow(3, 0L, 1_000_000L))
    @Test fun respectsMinimumInterval() {
        assertFalse(policy.canShow(10, 1_000_000L, 1_100_000L))
        assertTrue(policy.canShow(10, 1_000_000L, 1_240_000L))
    }
}

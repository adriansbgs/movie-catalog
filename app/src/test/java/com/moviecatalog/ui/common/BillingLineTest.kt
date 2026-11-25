package com.moviecatalog.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class BillingLineTest {
    @Test fun billingParts_skipsNullAndBlank_noDoubleSeparator() {
        assertEquals("2024 · ★ 7.8", billingParts("2024", null, "", "★ 7.8"))
    }
}

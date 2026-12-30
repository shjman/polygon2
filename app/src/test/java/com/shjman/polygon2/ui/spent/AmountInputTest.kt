package com.shjman.polygon2.ui.spent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountInputTest {

    @Test
    fun fractionIsDropped() {
        assertEquals(12, wholeAmount("12,50"))
        assertEquals(12, wholeAmount("12.99"))
        assertEquals(125, wholeAmount("125"))
        assertEquals(0, wholeAmount(",5"))
        assertEquals(0, wholeAmount(""))
    }

    @Test
    fun onlyDigitsAndOneSeparatorAreAccepted() {
        assertTrue(isAcceptableAmountInput("12,"))
        assertTrue(isAcceptableAmountInput("12.50"))
        assertFalse(isAcceptableAmountInput("12,5."))
        assertFalse(isAcceptableAmountInput("-5"))
        assertFalse(isAcceptableAmountInput("1 000"))
        assertFalse(isAcceptableAmountInput("12345678"))
    }
}

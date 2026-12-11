package com.vanillanahida.hoyogetnext

import com.vanillanahida.hoyogetnext.ui.components.style.loginDialogBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginDialogBoundsTest {
    @Test
    fun keyboardDoesNotMoveAFormThatAlreadyFits() {
        val closed = bounds(0)
        val open = bounds(300)
        assertEquals(closed.topFor(300), open.topFor(300))
    }

    @Test
    fun tallFormScrollsWithoutMovingMoreThanTheLiftLimit() {
        val closed = bounds(0)
        val open = bounds(400)
        val measuredHeight = minOf(600, open.maxHeight)
        assertTrue(measuredHeight < 600)
        assertEquals(32, closed.anchor - open.topFor(measuredHeight))
        assertTrue(open.topFor(measuredHeight) + measuredHeight <= 800 - 400)
    }

    @Test
    fun closingKeyboardReturnsMonotonicallyToTheSameAnchor() {
        var previousTop = 0
        for (ime in 400 downTo 0) {
            val current = bounds(ime)
            val top = current.topFor(minOf(500, current.maxHeight))
            assertTrue(top >= previousTop)
            assertTrue(top in current.anchor - 32..current.anchor)
            previousTop = top
        }
        assertEquals(bounds(0).anchor, previousTop)
    }

    @Test
    fun landscapeAndLargeTextStayAboveKeyboard() {
        val current = loginDialogBounds(360, 40, 24, 210, 64, 32)
        val measuredHeight = minOf(500, current.maxHeight)
        val top = current.topFor(measuredHeight)
        assertTrue(top >= 40)
        assertTrue(top + measuredHeight <= 150)
        assertTrue(current.anchor - top <= 32)
    }

    @Test
    fun temporaryZeroSizeDuringWindowChangesDoesNotProduceInvalidConstraints() {
        val current = loginDialogBounds(0, 40, 24, 300, 64, 32)
        assertEquals(0, current.maxHeight)
        assertEquals(0, current.topFor(0))
    }

    private fun bounds(ime: Int) = loginDialogBounds(800, 40, 24, ime, 64, 32)
}

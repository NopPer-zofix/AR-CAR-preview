package com.driveview.ar.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class BackStackTest {
    @Test
    fun `signing in removes login from the stack`() {
        val stack = mutableListOf<NavKey>(Login)
        stack.replaceAll(Search)
        assertEquals(listOf(Search), stack)
    }

    @Test
    fun `repeated taps open and close a screen only once`() {
        val stack = mutableListOf<NavKey>(Search, Listings)
        repeat(2) { stack.open(CarDetail("1")) }
        assertEquals(listOf(Search, Listings, CarDetail("1")), stack)

        repeat(3) { stack.close(CarDetail("1")) }
        assertEquals(listOf(Search, Listings), stack)
    }

    @Test
    fun `tabs always return to search`() {
        val stack = mutableListOf<NavKey>(Search)
        stack.openTab(Listings)
        stack.add(CarDetail("1"))
        stack.openTab(Recognition)
        assertEquals(listOf(Search, Recognition), stack)

        stack.openTab(Search)
        assertEquals(listOf(Search), stack)
    }
}

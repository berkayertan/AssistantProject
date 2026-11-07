package com.careerassistant.feature.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class GreetingTest {

    @Test
    fun `greeting follows the time of day`() {
        assertEquals(Greeting.Evening, Greeting.at(LocalTime.of(4, 59)))
        assertEquals(Greeting.Morning, Greeting.at(LocalTime.of(5, 0)))
        assertEquals(Greeting.Morning, Greeting.at(LocalTime.of(11, 59)))
        assertEquals(Greeting.Afternoon, Greeting.at(LocalTime.of(12, 0)))
        assertEquals(Greeting.Afternoon, Greeting.at(LocalTime.of(17, 59)))
        assertEquals(Greeting.Evening, Greeting.at(LocalTime.of(18, 0)))
        assertEquals(Greeting.Evening, Greeting.at(LocalTime.MIDNIGHT))
    }
}

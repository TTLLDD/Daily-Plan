package com.example.todayvoiceplan

import com.example.todayvoiceplan.data.PlanConverters
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PlanConvertersTest {
    private val converters = PlanConverters()

    @Test
    fun dateAndTimeTypesRoundTripUsingIsoValues() {
        val date = LocalDate.of(2026, 5, 27)
        val time = LocalTime.of(15, 30)
        val dateTime = LocalDateTime.of(date, time)

        assertEquals(date, converters.stringToLocalDate(converters.localDateToString(date)))
        assertEquals(time, converters.stringToLocalTime(converters.localTimeToString(time)))
        assertEquals(dateTime, converters.stringToLocalDateTime(converters.localDateTimeToString(dateTime)))
    }
}


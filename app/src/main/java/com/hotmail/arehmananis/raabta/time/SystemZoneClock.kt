package com.hotmail.arehmananis.raabta.time

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * The system clock, but the zone is looked up on every call. Singletons live for the whole process, and a
 * clock that captured the zone at injection would keep the old zone after the owner travels.
 */
class SystemZoneClock(private val currentZone: () -> ZoneId = ZoneId::systemDefault) : Clock() {
    override fun getZone(): ZoneId = currentZone()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}

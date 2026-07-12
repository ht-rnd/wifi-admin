package com.luv2code.ht.wifiadmin.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Clock;
import java.time.Instant;

import static java.time.Clock.fixed;
import static java.time.Clock.systemDefaultZone;
import static java.time.ZoneOffset.UTC;

@NoArgsConstructor(access= AccessLevel.PRIVATE)
public final class ClockUtil {

    private static Clock systemClock = systemDefaultZone();

    public static void useFixedClockAt(Instant instant) {
        systemClock = fixed(instant, UTC);
    }

    public static void resetClock() {
        systemClock = systemDefaultZone();
    }

    public static Clock getClock() {
        return systemClock;
    }
}

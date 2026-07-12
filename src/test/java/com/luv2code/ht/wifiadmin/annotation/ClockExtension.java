package com.luv2code.ht.wifiadmin.annotation;

import com.luv2code.ht.wifiadmin.util.ClockUtil;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.lang.reflect.Method;
import java.time.Instant;

public class ClockExtension implements BeforeEachCallback, AfterEachCallback {

    @Override
    public void beforeEach(ExtensionContext context) {
        Method testMethod = context.getRequiredTestMethod();
        Clock clock = testMethod.getAnnotation(Clock.class);

        if (clock != null) {
            Instant fixedInstant = Instant.parse(clock.value());
            ClockUtil.useFixedClockAt(fixedInstant);
        }
    }

    @Override
    public void afterEach(ExtensionContext context) {
        ClockUtil.resetClock();
    }

    public static void setClockAt(String time) {
        Instant fixedInstant = Instant.parse(time);
        ClockUtil.useFixedClockAt(fixedInstant);
    }
}
package com.softwares.bannari.whatstouch.stats;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Locale;

public class StatsPayloadTest {
    @Test
    public void sendsOnlyTheEventAndTheAppVersion() {
        assertEquals("{\"type\":\"track\",\"payload\":{\"name\":\"app_open\",\"properties\":{\"platform\":\"android\","
                        + "\"app_version\":\"1.3.1\",\"__timestamp\":\"2026-12-22T00:00:00.000Z\"}}}",
                StatsPayload.track("app_open", null, "1.3.1", 1_797_897_600_000L));
    }

    @Test
    public void timeIsReadableByTheServerInEveryLanguage() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"));
            assertEquals("{\"type\":\"track\",\"payload\":{\"name\":\"screen\",\"properties\":{\"platform\":\"android\","
                            + "\"app_version\":\"1\",\"value\":\"a\\\"b\",\"__timestamp\":\"1970-01-01T00:00:00.000Z\"}}}",
                    StatsPayload.track("screen", "a\"b", "1", 0L));
        } finally {
            Locale.setDefault(before);
        }
    }
}

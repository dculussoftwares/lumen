package com.softwares.bannari.whatstouch;

import static org.junit.Assert.assertEquals;

import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.TimeLeft;
import com.softwares.bannari.whatstouch.models.MediaType;

import org.junit.Test;

public class TimeLeftTest {
    private static final long MIN = 60_000L;
    private static final long HOUR = 60 * MIN;

    @Test
    public void expiredOrNearlyExpiredIsAnyMoment() {
        assertEquals(TimeLeft.Kind.ANY_MOMENT, TimeLeft.of(-5 * HOUR).kind);
        assertEquals(TimeLeft.Kind.ANY_MOMENT, TimeLeft.of(30_000L).kind);
    }

    @Test
    public void underAnHourIsMinutesRoundedToFive() {
        TimeLeft.Bucket b = TimeLeft.of(42 * MIN);
        assertEquals(TimeLeft.Kind.MINUTES, b.kind);
        assertEquals(40, b.minutes);
        assertEquals(5, TimeLeft.of(2 * MIN).minutes);
    }

    @Test
    public void underThreeHoursShowsHoursAndMinutes() {
        TimeLeft.Bucket b = TimeLeft.of(HOUR + 12 * MIN);
        assertEquals(TimeLeft.Kind.HOURS_MINUTES, b.kind);
        assertEquals(1, b.hours);
        assertEquals(10, b.minutes);
        b = TimeLeft.of(2 * HOUR + 40 * MIN);
        assertEquals(2, b.hours);
        assertEquals(40, b.minutes);
    }

    @Test
    public void roundingNeverShowsSixtyMinutes() {
        TimeLeft.Bucket b = TimeLeft.of(HOUR + 58 * MIN);
        assertEquals(2, b.hours);
        assertEquals(0, b.minutes);
        b = TimeLeft.of(58 * MIN);
        assertEquals(TimeLeft.Kind.HOURS_MINUTES, b.kind);
        assertEquals(1, b.hours);
    }

    @Test
    public void threeHoursOrMoreIsWholeHours() {
        TimeLeft.Bucket b = TimeLeft.of(9 * HOUR + 10 * MIN);
        assertEquals(TimeLeft.Kind.HOURS, b.kind);
        assertEquals(9, b.hours);
        assertEquals(TimeLeft.Kind.HOURS, TimeLeft.of(StatusItem.URGENT_MS).kind);
    }

    @Test
    public void statusExpiresADayAfterItsFileTime() {
        StatusItem item = new StatusItem("file:///x.jpg", "x.jpg", MediaType.PHOTO, 1_000_000L, 10, null);
        assertEquals(1_000_000L + 24 * HOUR, item.expiresAtMs());
        assertEquals(24 * HOUR - 5 * MIN, item.timeLeftMs(1_000_000L + 5 * MIN));
    }

    @Test
    public void clockFormatsMinutesAndSeconds() {
        assertEquals("0:30", TimeLeft.clock(30_000));
        assertEquals("1:05", TimeLeft.clock(65_400));
        assertEquals("2:00", TimeLeft.clock(120_000));
    }
}

package com.softwares.bannari.whatstouch.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ReviewPromptTest {
    private static final long DAY = 24L * 60 * 60 * 1000;

    @Test
    public void asksOnlyAfterSavesAndNotTooOften() {
        long now = 100 * DAY;
        assertTrue(ReviewPrompt.due(5, 3, 0, now));
        assertFalse(ReviewPrompt.due(4, 3, 0, now));
        assertFalse(ReviewPrompt.due(5, 2, 0, now));
        assertFalse(ReviewPrompt.due(50, 30, now - 59 * DAY, now));
        assertTrue(ReviewPrompt.due(50, 30, now - 60 * DAY, now));
    }
}

package com.softwares.bannari.whatstouch.tasks;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StatsWorkerTest {
    @Test
    public void triesAgainOnlyWhenItCanHelp() {
        for (int code : new int[]{302, 408, 429, 500, 503}) assertTrue(String.valueOf(code), StatsWorker.shouldRetry(code));
        for (int code : new int[]{200, 202, 400, 401, 404}) assertFalse(String.valueOf(code), StatsWorker.shouldRetry(code));
    }
}

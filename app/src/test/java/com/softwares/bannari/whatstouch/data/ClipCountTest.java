package com.softwares.bannari.whatstouch.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ClipCountTest {
    @Test
    public void tailUnderASecondIsNotItsOwnClip() {
        assertEquals(1, ClipMaker.clipCount(30_200, 30_000));
        assertEquals(2, ClipMaker.clipCount(31_000, 30_000));
    }

    @Test
    public void shortAndUnknownVideos() {
        assertEquals(1, ClipMaker.clipCount(500, 30_000));
        assertEquals(0, ClipMaker.clipCount(0, 30_000));
    }
}

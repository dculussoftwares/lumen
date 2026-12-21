package com.softwares.bannari.whatstouch.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AppLanguageTest {
    @Test
    public void onlyTamilAndEnglishAreOffered() {
        assertEquals("ta", AppLanguage.supported("ta"));
        assertEquals("en", AppLanguage.supported("en"));
        assertEquals("en", AppLanguage.supported("hi"));
    }
}

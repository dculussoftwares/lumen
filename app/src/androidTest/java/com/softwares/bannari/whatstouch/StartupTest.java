package com.softwares.bannari.whatstouch;

import static org.junit.Assert.assertFalse;

import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.softwares.bannari.whatstouch.onboarding.IntroActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class StartupTest {
    @Test
    public void firstScreenOpens() {
        // The welcome screen skips itself once setup is done.
        InstrumentationRegistry.getInstrumentation().getTargetContext().getSharedPreferences("myPrefs", 0)
                .edit().clear().commit();
        try (ActivityScenario<IntroActivity> s = ActivityScenario.launch(IntroActivity.class)) {
            s.onActivity(a -> assertFalse(a.isDestroyed()));
        }
    }

    /** Every tab, then a rebuild as after rotation or a theme change. */
    @Test
    public void everyTabOpensAndSurvivesRecreation() {
        Intent start = new Intent(InstrumentationRegistry.getInstrumentation().getTargetContext(), MainActivity.class);
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(start)) {
            for (int tab : new int[]{MainActivity.TAB_KEPT, MainActivity.TAB_STUDIO, MainActivity.TAB_YOU, MainActivity.TAB_TODAY}) {
                s.onActivity(a -> a.openTab(tab));
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                s.recreate();
            }
            s.onActivity(a -> assertFalse(a.isDestroyed()));
        }
    }
}

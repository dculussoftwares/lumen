package com.softwares.bannari.whatstouch.onboarding;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.AppLanguage;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.helpers.DarkScreen;
import com.softwares.bannari.whatstouch.helpers.HandlesInsets;
import com.softwares.bannari.whatstouch.ui.FoldersActivity;
import com.softwares.bannari.whatstouch.ui.UiBits;

/**
 * The launcher activity. First run shows the Welcome screen; after that it just forwards to Today.
 * (The class name stays because the manifest and the Play listing point at it.)
 */
public class IntroActivity extends AppCompatActivity implements HandlesInsets, DarkScreen {
    private static final String PREFS = "myPrefs";
    private static final String KEY = "isIntroOpened";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppLanguage.migrate(new LumenPrefs(this));
        if (introDone()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        setTheme(R.style.Theme_WhatsTouch);
        setContentView(R.layout.activity_welcome);
        FirebaseAnalytics.getInstance(this).logEvent("welcome_shown", new Bundle());

        final View root = findViewById(R.id.welcome_root);
        final View scroll = findViewById(R.id.welcome_scroll);
        final View bottom = findViewById(R.id.welcome_bottom);
        UiBits.limitWidth(findViewById(R.id.welcome_content));
        UiBits.limitWidth(bottom);
        final int bottomPad = bottom.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, w) -> {
            Insets bars = w.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            scroll.setPadding(bars.left, bars.top, bars.right, 0);
            bottom.setPadding(bottom.getPaddingLeft() + 0, bottom.getPaddingTop(), bottom.getPaddingRight(), bottomPad + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        fillStep(R.id.step1, 1, R.string.welcome_step1_title, R.string.welcome_step1_body);
        fillStep(R.id.step2, 2, R.string.welcome_step2_title, R.string.welcome_step2_body);
        fillStep(R.id.step3, 3, R.string.welcome_step3_title, R.string.welcome_step3_body);

        findViewById(R.id.welcome_connect).setOnClickListener(v -> {
            markDone();
            startActivity(new Intent(this, FoldersActivity.class).putExtra(FoldersActivity.EXTRA_ONBOARDING, true));
            finish();
        });
    }

    private void fillStep(int id, int number, int title, int body) {
        View step = findViewById(id);
        ((android.widget.TextView) step.findViewById(R.id.step_number)).setText(String.valueOf(number));
        ((android.widget.TextView) step.findViewById(R.id.step_title)).setText(title);
        ((android.widget.TextView) step.findViewById(R.id.step_body)).setText(body);
    }

    private boolean introDone() {
        return getApplicationContext().getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY, false);
    }

    private void markDone() {
        SharedPreferences.Editor e = getApplicationContext().getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        e.putBoolean(KEY, true).apply();
    }
}

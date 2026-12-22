package com.softwares.bannari.whatstouch.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.helpers.HandlesInsets;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** "Status folders": what is found, connected or missing, plus a picker that opens in the right place. */
public class FoldersActivity extends AppCompatActivity implements HandlesInsets, FolderConnector.Callback {
    /** First run: after connecting, go straight to Today. */
    public static final String EXTRA_ONBOARDING = "onboarding";

    private FolderConnector connector;
    private final Map<WhatsappType, Integer> counts = new EnumMap<>(WhatsappType.class);
    private final Set<WhatsappType> missing = EnumSet.noneOf(WhatsappType.class);
    private LinearLayout rows;
    private View alert;
    private TextView alertText, crumb;
    private boolean onboarding;
    private int loadToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Must be created here: the activity has no Context yet during field initialisation.
        connector = new FolderConnector(this, this, this);
        setContentView(R.layout.activity_folders);
        onboarding = getIntent().getBooleanExtra(EXTRA_ONBOARDING, false);
        rows = findViewById(R.id.folders_rows);
        alert = findViewById(R.id.folders_alert);
        alertText = findViewById(R.id.folders_alert_text);
        crumb = findViewById(R.id.folders_crumb);
        UiBits.limitWidth(findViewById(R.id.folders_content));
        UiBits.limitWidth(findViewById(R.id.folders_bottom));

        final View root = findViewById(R.id.folders_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, w) -> {
            Insets bars = w.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        // During first run there is nothing behind this screen: Back goes to Today, not out of the app.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(onboarding) {
            @Override
            public void handleOnBackPressed() {
                openMain();
            }
        });
        findViewById(R.id.folders_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        findViewById(R.id.folders_open_picker).setOnClickListener(v -> {
            if (!StatusRepository.isInstalled(this, WhatsappType.NormalWhatsapp)
                    && !StatusRepository.isInstalled(this, WhatsappType.BusinessWhatsapp)) {
                Toast.makeText(this, R.string.folders_install_first, Toast.LENGTH_LONG).show();
            } else {
                connector.connect(nextToConnect());
            }
        });
        findViewById(R.id.folders_disconnect).setOnClickListener(v -> askDisconnect());
        boolean businessOnly = !StatusRepository.isInstalled(this, WhatsappType.NormalWhatsapp)
                && StatusRepository.isInstalled(this, WhatsappType.BusinessWhatsapp);
        crumb.setText(businessOnly
                ? getString(R.string.folders_picker_crumb_business, WhatsappType.BusinessWhatsapp.getPackageName())
                : getString(R.string.folders_picker_crumb, WhatsappType.NormalWhatsapp.getPackageName()));
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private WhatsappType nextToConnect() {
        for (WhatsappType t : new WhatsappType[]{WhatsappType.NormalWhatsapp, WhatsappType.BusinessWhatsapp}) {
            if (StatusRepository.isInstalled(this, t) && (!StatusRepository.isConnected(this, t) || missing.contains(t))) return t;
        }
        return WhatsappType.NormalWhatsapp;
    }

    private void refresh() {
        render();
        final int token = ++loadToken;
        Bg.load(() -> {
            Map<WhatsappType, Integer> result = new EnumMap<>(WhatsappType.class);
            for (WhatsappType t : WhatsappType.values()) {
                if (!StatusRepository.isConnected(this, t)) continue;
                // -1: connected on paper, but the folder is gone.
                result.put(t, StatusRepository.isFolderMissing(this, t) ? -1 : StatusRepository.load(this, t).size());
            }
            return result;
        }, result -> {
            if (result == null || token != loadToken || isFinishing()) return;
            counts.clear();
            counts.putAll(result);
            missing.clear();
            for (Map.Entry<WhatsappType, Integer> e : result.entrySet()) if (e.getValue() < 0) missing.add(e.getKey());
            render();
        });
    }

    private void render() {
        rows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (WhatsappType t : WhatsappType.values()) {
            View row = inflater.inflate(R.layout.row_folder, rows, false);
            TextView title = row.findViewById(R.id.folder_title);
            TextView sub = row.findViewById(R.id.folder_subtitle);
            View on = row.findViewById(R.id.folder_on);
            TextView action = row.findViewById(R.id.folder_action);
            title.setText(titleOf(t));
            boolean connected = StatusRepository.isConnected(this, t);
            boolean installed = StatusRepository.isInstalled(this, t);
            if (connected && !missing.contains(t)) {
                Integer n = counts.get(t);
                sub.setText(n == null ? getString(R.string.folder_connected_counting)
                        : n == 1 ? getString(R.string.folder_connected_one) : getString(R.string.folder_connected_count, n));
                on.setVisibility(View.VISIBLE);
            } else if (connected || StatusRepository.wasConnectedBefore(this, t)) {
                sub.setText(R.string.folder_reset);
                action.setText(R.string.folder_reconnect);
                action.setVisibility(View.VISIBLE);
            } else if (t == WhatsappType.DualWhatsapp) {
                sub.setText(R.string.folder_dual_optional);
                action.setText(R.string.folder_connect);
                action.setVisibility(View.VISIBLE);
            } else if (installed) {
                sub.setText(R.string.folder_found);
                action.setText(R.string.folder_connect);
                action.setVisibility(View.VISIBLE);
            } else {
                sub.setText(R.string.folder_missing);
            }
            action.setOnClickListener(v -> connector.connect(t));
            rows.addView(row);
        }
        boolean picked = false;
        for (WhatsappType t : WhatsappType.values()) picked |= StatusRepository.storedTree(this, t) != null;
        findViewById(R.id.folders_disconnect).setVisibility(picked ? View.VISIBLE : View.GONE);
    }

    private String titleOf(WhatsappType t) {
        switch (t) {
            case BusinessWhatsapp: return getString(R.string.folder_business);
            case DualWhatsapp: return getString(R.string.folder_dual);
            default: return getString(R.string.folder_whatsapp);
        }
    }

    private void askDisconnect() {
        final List<WhatsappType> connected = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (WhatsappType t : WhatsappType.values()) {
            if (StatusRepository.storedTree(this, t) != null) {
                connected.add(t);
                names.add(titleOf(t));
            }
        }
        if (connected.isEmpty()) {
            Toast.makeText(this, R.string.folders_none_connected, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.folders_disconnect_title)
                .setItems(names.toArray(new String[0]), (d, which) -> {
                    StatusRepository.disconnect(this, connected.get(which));
                    Toast.makeText(this, R.string.folders_disconnected, Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------------ FolderConnector.Callback

    @Override
    public void onConnected(@NonNull WhatsappType type) {
        alert.setVisibility(View.GONE);
        missing.remove(type);
        if (onboarding) {
            openMain();
        } else {
            refresh();
        }
    }

    @Override
    public void onWrongFolder(@NonNull WhatsappType type) {
        alertText.setText(androidx.core.text.HtmlCompat.fromHtml("<b>" + getString(R.string.folders_wrong_title) + "</b> "
                + getString(R.string.folders_wrong_body), androidx.core.text.HtmlCompat.FROM_HTML_MODE_COMPACT));
        alert.setVisibility(View.VISIBLE);
        // It sits below the fold on small phones.
        ScrollView scroll = findViewById(R.id.folders_scroll);
        scroll.post(() -> scroll.smoothScrollTo(0, alert.getBottom()));
        alert.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_ANNOUNCEMENT);
    }

    @Override
    public void onPickerError() {
        Toast.makeText(this, R.string.folders_picker_error, Toast.LENGTH_LONG).show();
    }
}

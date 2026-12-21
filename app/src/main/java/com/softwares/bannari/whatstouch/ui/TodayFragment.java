package com.softwares.bannari.whatstouch.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.softwares.bannari.whatstouch.notify.Notifications;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.LegacyImporter;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.data.TimeLeft;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.tasks.BackgroundWork;
import com.softwares.bannari.whatstouch.utils.Bg;
import com.softwares.bannari.whatstouch.view.RingView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Today: what is about to vanish first, then the rest of what this phone has downloaded. */
public class TodayFragment extends Fragment implements FolderConnector.Callback, TileAdapter.Listener {
    private static final int LIST_ROWS = 3;
    private static final int STRIP_MAX = 12;
    private static final int MAX_CONTENT_DP = 600;

    /** Everything one render needs, built off the main thread. */
    private static final class Snapshot {
        final Map<WhatsappType, List<StatusItem>> byType = new EnumMap<>(WhatsappType.class);
        final List<WhatsappType> tabs = new ArrayList<>();
        WhatsappType reconnect;
        /** Built quickly: auto-save or video lengths still need a second, slower pass. */
        boolean partial;
    }

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted && Notifications.canPost(requireContext())) enableAlert();
                else showNotificationsBlocked();
            });

    private LumenPrefs prefs;
    private Snapshot snapshot;
    private WhatsappType selected;
    private boolean loadedOnce;
    private int loadToken;

    /** Keeps the "time left" labels honest while the screen stays open. */
    private final Runnable minuteTick = new Runnable() {
        @Override
        public void run() {
            if (getView() == null) return;
            if (!isHidden()) render();
            getView().postDelayed(this, 60_000);
        }
    };

    private SwipeRefreshLayout refresh;
    private View reconnect, hero, listCard, later, empty, away, alertOff, loading;
    private TextView reconnectTitle, heroEyebrow, heroNumber, heroText, seeAll, autoSaveState, emptyTitle, emptyBody, awayCount, awayBody;
    private MaterialButton heroKeepAll, emptyButton;
    private RingView ring;
    private LinearLayout tabs, rows;
    private RecyclerView strip;
    private TileAdapter stripAdapter;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        connectorHolder = new FolderConnector(this, requireContext(), this);
        prefs = new LumenPrefs(requireContext());
        String last = prefs.lastTab();
        if (last != null) {
            try {
                selected = WhatsappType.valueOf(last);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_today, container, false);
    }

    private FolderConnector connector() {
        return connectorHolder;
    }

    private FolderConnector connectorHolder;

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        refresh = v.findViewById(R.id.today_refresh);
        reconnect = v.findViewById(R.id.today_reconnect);
        reconnectTitle = v.findViewById(R.id.today_reconnect_title);
        tabs = v.findViewById(R.id.today_tabs);
        hero = v.findViewById(R.id.today_hero);
        heroEyebrow = v.findViewById(R.id.hero_eyebrow);
        heroNumber = v.findViewById(R.id.hero_number);
        heroText = v.findViewById(R.id.hero_text);
        heroKeepAll = v.findViewById(R.id.hero_keep_all);
        ring = v.findViewById(R.id.hero_ring);
        listCard = v.findViewById(R.id.today_list_card);
        rows = v.findViewById(R.id.today_rows);
        seeAll = v.findViewById(R.id.today_see_all);
        later = v.findViewById(R.id.today_later);
        autoSaveState = v.findViewById(R.id.today_autosave_state);
        strip = v.findViewById(R.id.today_strip);
        empty = v.findViewById(R.id.today_empty);
        emptyTitle = v.findViewById(R.id.empty_title);
        emptyBody = v.findViewById(R.id.empty_body);
        emptyButton = v.findViewById(R.id.empty_button);
        away = v.findViewById(R.id.today_away);
        awayCount = v.findViewById(R.id.away_count);
        awayBody = v.findViewById(R.id.away_body);
        alertOff = v.findViewById(R.id.today_alert_off);
        loading = v.findViewById(R.id.today_loading);

        // Tablets and unfolded foldables: keep the column readable instead of stretching it.
        int extraDp = getResources().getConfiguration().screenWidthDp - MAX_CONTENT_DP;
        if (extraDp > 0) {
            View content = v.findViewById(R.id.today_content);
            int side = (int) (extraDp / 2f * getResources().getDisplayMetrics().density);
            content.setPadding(side, content.getPaddingTop(), side, content.getPaddingBottom());
        }

        refresh.setColorSchemeResources(R.color.lumen_hero);
        refresh.setProgressBackgroundColorSchemeResource(R.color.lumen_card);
        refresh.setOnRefreshListener(this::reload);

        int tile = (int) (76 * getResources().getDisplayMetrics().density);
        stripAdapter = new TileAdapter(tile, this);
        strip.setAdapter(stripAdapter);
        strip.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull android.graphics.Rect out, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                out.right = (int) (10 * getResources().getDisplayMetrics().density);
            }
        });

        v.findViewById(R.id.today_select).setOnClickListener(x -> openSelect(true));
        seeAll.setOnClickListener(x -> openSelect(false));
        away.setOnClickListener(x -> {
            prefs.clearAway();
            away.setVisibility(View.GONE);
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openTab(MainActivity.TAB_KEPT);
        });
        v.findViewById(R.id.alert_turn_on).setOnClickListener(x -> turnOnAlert());
        reconnect.setVisibility(View.GONE);
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
        if (getView() != null) getView().postDelayed(minuteTick, 60_000);
    }

    @Override
    public void onPause() {
        if (getView() != null) getView().removeCallbacks(minuteTick);
        super.onPause();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) reload();
    }

    // ------------------------------------------------------------------ loading

    private void reload() {
        if (!isAdded() || isHidden()) {
            if (refresh != null) refresh.setRefreshing(false);
            return;
        }
        final Context app = requireContext().getApplicationContext();
        if (!loadedOnce) loading.setVisibility(View.VISIBLE);
        final int token = ++loadToken;
        // Show the list first; copying (auto-save) and reading video lengths can take a while.
        Bg.load(() -> buildSnapshot(app, false), quick -> {
            if (token != loadToken || !show(quick) || quick == null || !quick.partial) return;
            Bg.load(() -> buildSnapshot(app, true), full -> {
                if (token == loadToken && full != null) show(full);
            });
        });
    }

    private static Snapshot buildSnapshot(Context app, boolean full) {
        LegacyImporter.importOnce(app);
        Snapshot s = new Snapshot();
        for (WhatsappType t : WhatsappType.values()) {
            boolean connected = StatusRepository.isConnected(app, t);
            boolean installed = StatusRepository.isInstalled(app, t);
            boolean missing = connected && StatusRepository.isFolderMissing(app, t);
            if (connected && !missing) {
                List<StatusItem> list = StatusRepository.load(app, t);
                if (new LumenPrefs(app).autoSave()) {
                    List<StatusItem> fresh = new ArrayList<>();
                    for (StatusItem i : list) if (!i.kept) fresh.add(i);
                    if (!fresh.isEmpty()) {
                        if (full) {
                            KeepManager.keepAll(app, fresh, KeptStore.ORIGIN_AUTO);
                            KeptStore.get(app).annotate(list);
                        } else {
                            s.partial = true;
                        }
                    }
                }
                if (full) StatusRepository.hydrateDurations(app, list);
                else if (!StatusRepository.fillKnownDurations(list)) s.partial = true;
                s.byType.put(t, list);
                s.tabs.add(t);
            } else if (!missing && t != WhatsappType.DualWhatsapp && installed) {
                s.tabs.add(t);
            } else if ((missing || StatusRepository.wasConnectedBefore(app, t)) && s.reconnect == null) {
                s.reconnect = t;
                s.tabs.add(t);
            }
            if ((missing || !connected && StatusRepository.wasConnectedBefore(app, t)) && s.reconnect == null) s.reconnect = t;
        }
        return s;
    }

    /** False when the screen is gone and the result was dropped. */
    private boolean show(Snapshot s) {
        if (!isAdded() || getView() == null) return false;
        refresh.setRefreshing(false);
        loading.setVisibility(View.GONE);
        loadedOnce = true;
        if (s != null) {
            snapshot = s;
            render();
        }
        return true;
    }

    // ------------------------------------------------------------------ render

    private void render() {
        final Snapshot s = snapshot;
        if (s == null || !isAdded()) return;
        if (selected == null || !s.tabs.contains(selected)) selected = s.tabs.isEmpty() ? WhatsappType.NormalWhatsapp : s.tabs.get(0);

        renderReconnect(s);
        renderTabs(s);
        List<StatusItem> list = s.byType.get(selected);

        hero.setVisibility(View.GONE);
        listCard.setVisibility(View.GONE);
        later.setVisibility(View.GONE);
        empty.setVisibility(View.GONE);

        if (list == null) {
            renderNotConnected(s);
        } else if (list.isEmpty()) {
            renderEmpty();
        } else {
            renderHero(list);
            renderList(list);
        }

        int awayN = prefs.awayCount();
        away.setVisibility(awayN > 0 ? View.VISIBLE : View.GONE);
        if (awayN > 0) {
            awayCount.setText(String.valueOf(awayN));
            awayBody.setText(getString(R.string.away_body, UiBits.size(requireContext(), prefs.awayBytes())));
        }
        boolean alerting = prefs.expiringAlert() && Notifications.canPost(requireContext());
        alertOff.setVisibility(!alerting && !s.byType.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void renderReconnect(Snapshot s) {
        if (s.reconnect == null) {
            reconnect.setVisibility(View.GONE);
            return;
        }
        reconnect.setVisibility(View.VISIBLE);
        reconnectTitle.setText(getString(R.string.reconnect_title, sourceName(s.reconnect)));
        final WhatsappType t = s.reconnect;
        reconnect.findViewById(R.id.today_reconnect_button).setOnClickListener(v -> connector().connect(t));
    }

    private void renderTabs(Snapshot s) {
        tabs.removeAllViews();
        tabs.setVisibility(s.tabs.isEmpty() ? View.GONE : View.VISIBLE);
        for (final WhatsappType t : s.tabs) {
            List<StatusItem> list = s.byType.get(t);
            TextView tab = new TextView(requireContext());
            boolean on = t == selected;
            tab.setText(list == null ? tabName(t) : tabName(t) + "  " + list.size());
            tab.setGravity(Gravity.CENTER);
            tab.setTextSize(13);
            tab.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.jakarta_bold));
            tab.setTextColor(ContextCompat.getColor(requireContext(), on ? R.color.lumen_on_ink : R.color.lumen_muted));
            tab.setBackgroundResource(on ? R.drawable.bg_tab_selected : 0);
            tab.setSelected(on);
            tab.setMinHeight((int) (48 * getResources().getDisplayMetrics().density));
            tab.setOnClickListener(v -> {
                selected = t;
                prefs.setLastTab(t.toString());
                render();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            lp.setMarginStart(on || tabs.getChildCount() == 0 ? 0 : (int) (4 * getResources().getDisplayMetrics().density));
            tabs.addView(tab, lp);
        }
    }

    private void renderHero(List<StatusItem> list) {
        long now = System.currentTimeMillis();
        List<StatusItem> unkept = new ArrayList<>();
        List<StatusItem> urgent = new ArrayList<>();
        for (StatusItem i : list) {
            if (i.kept) continue;
            unkept.add(i);
            if (i.isUrgent(now)) urgent.add(i);
        }
        hero.setVisibility(View.VISIBLE);
        final List<StatusItem> toKeep;
        if (!urgent.isEmpty()) {
            toKeep = urgent;
            heroEyebrow.setText(R.string.hero_attention);
            heroNumber.setText(String.valueOf(urgent.size()));
            heroText.setText(getResources().getQuantityString(R.plurals.hero_vanish, urgent.size()) + "\n" + nextText(urgent, now));
            ring.setProgress(urgent.size() / (float) list.size());
        } else if (!unkept.isEmpty()) {
            toKeep = unkept;
            heroEyebrow.setText(R.string.hero_clear);
            heroNumber.setText(String.valueOf(unkept.size()));
            heroText.setText(getString(R.string.hero_not_urgent) + "\n" + nextText(unkept, now));
            ring.setProgress(unkept.size() / (float) list.size());
        } else {
            toKeep = Collections.emptyList();
            heroEyebrow.setText(R.string.hero_safe);
            heroNumber.setText(String.valueOf(list.size()));
            heroText.setText(R.string.hero_all_kept);
            ring.setProgress(1f);
        }
        heroKeepAll.setVisibility(toKeep.isEmpty() ? View.GONE : View.VISIBLE);
        heroKeepAll.setText(getString(R.string.hero_keep_all, toKeep.size()));
        heroKeepAll.setOnClickListener(v -> keep(new ArrayList<>(toKeep)));
    }

    private String nextText(List<StatusItem> items, long now) {
        long soonest = Long.MAX_VALUE;
        for (StatusItem i : items) soonest = Math.min(soonest, i.timeLeftMs(now));
        String label = TimeLeft.label(requireContext(), soonest).replaceFirst("^~", "");
        return getString(R.string.hero_next, label);
    }

    private void renderList(List<StatusItem> list) {
        // Unkept first, soonest to vanish first; kept ones only fill the gaps.
        List<StatusItem> ordered = new ArrayList<>();
        for (StatusItem i : list) if (!i.kept) ordered.add(i);
        for (StatusItem i : list) if (i.kept) ordered.add(i);

        listCard.setVisibility(View.VISIBLE);
        seeAll.setText(getString(R.string.see_all, list.size()));
        rows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int shown = Math.min(LIST_ROWS, ordered.size());
        for (int i = 0; i < shown; i++) rows.addView(buildRow(inflater, ordered.get(i), list));

        List<StatusItem> rest = new ArrayList<>(ordered.subList(shown, Math.min(ordered.size(), shown + STRIP_MAX)));
        later.setVisibility(rest.isEmpty() ? View.GONE : View.VISIBLE);
        stripAdapter.setItems(rest);
        boolean auto = prefs.autoSave();
        autoSaveState.setText(auto ? R.string.auto_save_on : R.string.auto_save_off);
        autoSaveState.setCompoundDrawablesWithIntrinsicBounds(auto ? R.drawable.dot_green : R.drawable.dot_muted, 0, 0, 0);
        autoSaveState.setTextColor(ContextCompat.getColor(requireContext(), auto ? R.color.lumen_action : R.color.lumen_muted));
        strip.setTag(list);
    }

    private View buildRow(LayoutInflater inflater, final StatusItem item, final List<StatusItem> all) {
        View row = inflater.inflate(R.layout.row_status, rows, false);
        Context c = requireContext();
        View image = row.findViewById(R.id.row_image);
        image.setClipToOutline(true); // the XML attribute only works from Android 12
        UiBits.thumb((ImageView) image, item);
        row.findViewById(R.id.row_video_badge).setVisibility(item.isVideo() ? View.VISIBLE : View.GONE);
        ((TextView) row.findViewById(R.id.row_title)).setText(UiBits.title(c, item));
        ((TextView) row.findViewById(R.id.row_sub)).setText(UiBits.sub(c, item));
        TextView pill = row.findViewById(R.id.row_pill);
        ImageButton keep = row.findViewById(R.id.row_keep);
        long now = System.currentTimeMillis();
        if (item.kept) {
            pill.setText(R.string.kept_pill);
            pill.setBackgroundResource(R.drawable.bg_pill_soft);
            pill.setTextColor(ContextCompat.getColor(c, R.color.lumen_action));
            pill.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check_small, 0, 0, 0);
            keep.setVisibility(View.GONE);
        } else {
            boolean urgent = item.isUrgent(now);
            pill.setText(TimeLeft.label(c, item.timeLeftMs(now)));
            pill.setBackgroundResource(urgent ? R.drawable.bg_pill_alert : R.drawable.bg_pill_neutral);
            pill.setTextColor(ContextCompat.getColor(c, urgent ? R.color.lumen_alert : R.color.lumen_muted));
            pill.setCompoundDrawables(null, null, null, null);
            keep.setVisibility(View.VISIBLE);
            keep.setOnClickListener(v -> keep(Collections.singletonList(item)));
        }
        row.setContentDescription(UiBits.title(c, item) + ", " + (item.kept ? getString(R.string.kept_state) : TimeLeft.label(c, item.timeLeftMs(now))));
        row.setOnClickListener(v -> ViewerActivity.open(requireActivity(), all, all.indexOf(item)));
        return row;
    }

    private void renderEmpty() {
        empty.setVisibility(View.VISIBLE);
        emptyTitle.setText(R.string.empty_title);
        emptyBody.setText(R.string.empty_body);
        final WhatsappType t = selected;
        emptyButton.setText(t == WhatsappType.BusinessWhatsapp ? R.string.open_whatsapp_business : R.string.open_whatsapp);
        emptyButton.setOnClickListener(v -> openWhatsapp(t));
    }

    private void renderNotConnected(Snapshot s) {
        empty.setVisibility(View.VISIBLE);
        boolean any = !s.byType.isEmpty();
        final WhatsappType t = selected;
        if (any) {
            emptyTitle.setText(getString(R.string.source_not_connected_title, sourceName(t)));
            emptyBody.setText(R.string.source_not_connected_body);
        } else {
            emptyTitle.setText(R.string.not_connected_title);
            emptyBody.setText(R.string.not_connected_body);
        }
        emptyButton.setText(R.string.folder_connect);
        emptyButton.setOnClickListener(v -> {
            if (any || s.tabs.isEmpty()) {
                connector().connect(t);
            } else {
                startActivity(new Intent(requireContext(), FoldersActivity.class));
            }
        });
    }

    // ------------------------------------------------------------------ actions

    private void keep(final List<StatusItem> items) {
        final Context app = requireContext().getApplicationContext();
        Bg.load(() -> KeepManager.keepAll(app, items, KeptStore.ORIGIN_MANUAL), r -> {
            if (!isAdded() || getView() == null || r == null) return;
            reload();
            View root = getView();
            String msg;
            if (r.kept == 0 && r.skipped > 0) msg = getString(R.string.kept_snack_none);
            else if (r.noSpace) msg = getString(R.string.studio_no_space);
            else if (r.failed > 0 && r.kept == 0) msg = getString(R.string.keep_failed);
            else if (r.appOnly > 0) msg = getString(R.string.kept_app_only);
            else if (r.skipped > 0) msg = getString(R.string.kept_snack_skipped, r.kept, r.skipped);
            else if (r.kept == 1) msg = getString(R.string.kept_snack_one, UiBits.size(app, r.bytes));
            else msg = getString(R.string.kept_snack_many, r.kept, UiBits.size(app, r.bytes));
            Snackbar bar = Snackbar.make(root, msg, Snackbar.LENGTH_LONG);
            View nav = requireActivity().findViewById(R.id.home_navigation);
            if (nav != null) bar.setAnchorView(nav);
            if (r.kept > 0) bar.setAction(R.string.view, x -> {
                if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openTab(MainActivity.TAB_KEPT);
            });
            bar.show();
        });
    }

    private void openSelect(boolean selecting) {
        startActivity(SelectActivity.intent(requireContext(), selected, selecting));
    }

    private void openWhatsapp(WhatsappType t) {
        String pkg = t.getPackageName() != null ? t.getPackageName() : WhatsappType.NormalWhatsapp.getPackageName();
        Intent launch = requireContext().getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch != null) startActivity(launch);
        else com.softwares.bannari.whatstouch.utils.Util.openBrowser("https://play.google.com/store/apps/details?id=" + pkg, requireContext());
    }

    private void turnOnAlert() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else if (!Notifications.canPost(requireContext())) {
            prefs.setExpiringAlert(true);
            BackgroundWork.sync(requireContext());
            showNotificationsBlocked();
        } else {
            enableAlert();
        }
    }

    private void showNotificationsBlocked() {
        if (getView() == null) return;
        Snackbar bar = Snackbar.make(getView(), R.string.notifications_blocked, Snackbar.LENGTH_LONG);
        View nav = requireActivity().findViewById(R.id.home_navigation);
        if (nav != null) bar.setAnchorView(nav);
        String pkg = requireContext().getPackageName();
        bar.setAction(R.string.open_settings, x -> startActivity(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null))));
        bar.show();
    }

    private void enableAlert() {
        prefs.setExpiringAlert(true);
        BackgroundWork.sync(requireContext());
        if (alertOff != null) alertOff.setVisibility(View.GONE);
    }

    // ------------------------------------------------------------------ callbacks

    @Override
    public void onConnected(@NonNull WhatsappType type) {
        selected = type;
        prefs.setLastTab(type.toString());
        reload();
    }

    @Override
    public void onWrongFolder(@NonNull WhatsappType type) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.folders_wrong_title)
                .setMessage(R.string.folders_wrong_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.folder_connect, (d, w) -> connector().connect(type))
                .show();
    }

    @Override
    public void onPickerError() {
        Toast.makeText(requireContext(), R.string.folders_picker_error, Toast.LENGTH_LONG).show();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onOpen(StatusItem item, int position) {
        Object tag = strip.getTag();
        List<StatusItem> all = tag instanceof List ? (List<StatusItem>) tag : stripAdapter.items();
        ViewerActivity.open(requireActivity(), all, all.indexOf(item));
    }

    @Override
    public void onLongPress(StatusItem item, int position) {
        openSelect(true);
    }

    @Override
    public void onSelectionChanged(int count) {
    }

    private String sourceName(WhatsappType t) {
        switch (t) {
            case BusinessWhatsapp: return getString(R.string.folder_business);
            case DualWhatsapp: return getString(R.string.folder_dual);
            default: return getString(R.string.folder_whatsapp);
        }
    }

    private String tabName(WhatsappType t) {
        switch (t) {
            case BusinessWhatsapp: return getString(R.string.tab_business);
            case DualWhatsapp: return getString(R.string.tab_dual);
            default: return getString(R.string.tab_whatsapp);
        }
    }
}

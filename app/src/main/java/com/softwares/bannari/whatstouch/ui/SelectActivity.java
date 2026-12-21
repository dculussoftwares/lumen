package com.softwares.bannari.whatstouch.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.helpers.HandlesInsets;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.util.ArrayList;
import java.util.List;

/** Pick several statuses, then keep, repost or share them together. */
public class SelectActivity extends AppCompatActivity implements HandlesInsets, TileAdapter.Listener {
    private static final String EXTRA_TYPE = "type";
    private static final String EXTRA_SELECTING = "selecting";
    private static final String STATE_SELECTED = "selected";
    private static final int AD_EVERY_ROWS = 4;
    private static final int MIN_ITEMS_FOR_ADS = 12;
    private static final int TILE_DP = 130;

    public static Intent intent(Context c, WhatsappType type, boolean selecting) {
        return new Intent(c, SelectActivity.class).putExtra(EXTRA_TYPE, type.toString()).putExtra(EXTRA_SELECTING, selecting);
    }

    private TileAdapter adapter;
    private TextView count, selectAll, note, empty;
    private MaterialButton keep;
    private View repost, share;
    private final AdSlots adSlots = new AdSlots();
    private WhatsappType type;
    private boolean startedSelecting;
    private final OnBackPressedCallback leaveSelection = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            setMode(false);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_select);
        type = WhatsappType.valueOf(getIntent().getStringExtra(EXTRA_TYPE));

        View root = findViewById(R.id.select_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, w) -> {
            Insets bars = w.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        count = findViewById(R.id.select_count);
        selectAll = findViewById(R.id.select_all);
        note = findViewById(R.id.select_note);
        empty = findViewById(R.id.select_empty);
        keep = findViewById(R.id.select_keep);
        repost = findViewById(R.id.select_repost);
        share = findViewById(R.id.select_share);
        RecyclerView grid = findViewById(R.id.select_grid);

        adapter = new TileAdapter(0, this);
        adapter.showKept = true;
        final int columns = Math.max(3, getResources().getConfiguration().screenWidthDp / TILE_DP);
        adapter.setAdEvery(columns * AD_EVERY_ROWS);
        GridLayoutManager lm = new GridLayoutManager(this, columns);
        lm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return adapter.isAd(position) ? columns : 1;
            }
        });
        grid.setLayoutManager(lm);
        grid.setAdapter(adapter);
        int gap = (int) (8 * getResources().getDisplayMetrics().density);
        grid.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull android.graphics.Rect out, @NonNull View v, @NonNull RecyclerView p, @NonNull RecyclerView.State s) {
                out.set(gap / 2, gap / 2, gap / 2, gap / 2);
            }
        });

        findViewById(R.id.select_close).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        selectAll.setOnClickListener(v -> {
            if (adapter.selecting) adapter.selectAll(adapter.selectedCount() < adapter.items().size());
            else setMode(true);
        });
        keep.setOnClickListener(v -> keepSelected());
        repost.setOnClickListener(v -> RepostSheet.show(this, selectedList(), null));
        share.setOnClickListener(v -> shareSelected());

        startedSelecting = getIntent().getBooleanExtra(EXTRA_SELECTING, true);
        getOnBackPressedDispatcher().addCallback(this, leaveSelection);
        setMode(savedInstanceState == null ? startedSelecting
                : savedInstanceState.getBoolean(EXTRA_SELECTING, startedSelecting));
        if (savedInstanceState != null) {
            ArrayList<String> saved = savedInstanceState.getStringArrayList(STATE_SELECTED);
            if (saved != null) adapter.restoreSelected(saved);
        }
    }

    /** "See all" starts by viewing (a tap opens); selecting can be switched on from there. */
    private void setMode(boolean selecting) {
        leaveSelection.setEnabled(selecting && !startedSelecting);
        int visibility = selecting ? View.VISIBLE : View.GONE;
        note.setVisibility(visibility);
        findViewById(R.id.select_dock).setVisibility(visibility);
        ImageButton close = findViewById(R.id.select_close);
        close.setImageResource(selecting ? R.drawable.ic_close : R.drawable.ic_back);
        close.setContentDescription(getString(selecting ? R.string.cancel_selection : R.string.back));
        adapter.setSelecting(selecting);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(EXTRA_SELECTING, adapter.selecting);
        outState.putStringArrayList(STATE_SELECTED, adapter.selectedKeys());
    }

    @Override
    protected void onStart() {
        super.onStart();
        final Context app = getApplicationContext();
        Bg.load(() -> {
            List<StatusItem> list = StatusRepository.load(app, type);
            StatusRepository.fillKnownDurations(list);
            return list;
        }, list -> {
            if (isFinishing() || list == null) return;
            adapter.setItems(list);
            // A short grid is mostly ad; only ask for one when there is room for it.
            if (list.size() >= MIN_ITEMS_FOR_ADS) adSlots.load(this, 3, ads -> adapter.setAds(ads));
            empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            onSelectionChanged(adapter.selectedCount());
            // Video lengths are slow to read, so the tiles do not wait for them.
            Bg.loadSlow(() -> {
                StatusRepository.hydrateDurations(app, list);
                return list;
            }, done -> {
                if (!isFinishing()) adapter.refresh();
            });
        });
    }

    @Override
    protected void onDestroy() {
        adSlots.destroy();
        super.onDestroy();
    }

    private List<StatusItem> selectedList() {
        return adapter.selectedItems();
    }

    private void keepSelected() {
        final List<StatusItem> picked = selectedList();
        if (picked.isEmpty()) return;
        keep.setEnabled(false);
        final Context app = getApplicationContext();
        Bg.load(() -> KeepManager.keepAll(app, picked, KeptStore.ORIGIN_MANUAL), r -> {
            keep.setEnabled(true);
            if (r == null) return;
            String msg = r.kept == 0 && r.skipped > 0 ? getString(R.string.kept_snack_none)
                    : r.noSpace ? getString(R.string.studio_no_space)
                    : r.kept == 0 ? getString(R.string.keep_failed)
                    : r.appOnly > 0 ? getString(R.string.kept_app_only)
                    : r.skipped > 0 ? getString(R.string.kept_snack_skipped, r.kept, r.skipped)
                    : r.kept == 1 ? getString(R.string.kept_snack_one, UiBits.size(app, r.bytes))
                    : getString(R.string.kept_snack_many, r.kept, UiBits.size(app, r.bytes));
            Snackbar.make(findViewById(R.id.select_root), msg, Snackbar.LENGTH_SHORT).show();
            if (r.kept > 0) {
                // Refresh the tiles so the new ticks show, then leave once the person has seen the result.
                adapter.refresh();
                findViewById(R.id.select_root).postDelayed(() -> {
                    if (startedSelecting) finish();
                    else setMode(false);
                }, 900);
            }
        });
    }

    private void shareSelected() {
        final List<StatusItem> picked = selectedList();
        if (picked.isEmpty()) return;
        final Context app = getApplicationContext();
        Bg.load(() -> ShareHelper.prepare(app, picked), uris -> {
            if (isFinishing() || uris == null) return;
            ShareHelper.send(this, uris, ShareHelper.allVideo(picked), ShareHelper.Target.ANY);
        });
    }

    // ------------------------------------------------------------------ adapter callbacks

    @Override
    public void onOpen(StatusItem item, int position) {
        ViewerActivity.open(this, adapter.items(), position);
    }

    @Override
    public void onLongPress(StatusItem item, int position) {
        if (!adapter.selecting) setMode(true);
        adapter.toggle(item);
    }

    @Override
    public void onSelectionChanged(int n) {
        if (count == null) return;
        if (!adapter.selecting) {
            count.setText(R.string.all_statuses);
            selectAll.setText(R.string.select_items);
            return;
        }
        count.setText(n == 0 ? getString(R.string.select_pick_some) : getString(R.string.selected_count, n));
        int total = adapter.items().size();
        selectAll.setText(n > 0 && n == total ? R.string.select_none : R.string.select_all);
        int already = 0;
        for (StatusItem i : adapter.selectedItems()) if (i.kept) already++;
        int fresh = n - already;
        keep.setEnabled(fresh > 0);
        keep.setText(fresh > 0 ? getString(R.string.keep_n, fresh) : getString(n == 0 ? R.string.select_pick_some : R.string.kept_snack_none));
        repost.setEnabled(n > 0);
        share.setEnabled(n > 0);
        note.setText(already == 0 ? getString(R.string.select_note)
                : already == 1 ? getString(R.string.select_skip_note_one)
                : getString(R.string.select_skip_note_many, already));
    }
}

package com.softwares.bannari.whatstouch.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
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
public class SelectActivity extends LocalizationActivity implements HandlesInsets, TileAdapter.Listener {
    private static final String EXTRA_TYPE = "type";
    private static final String EXTRA_SELECTING = "selecting";
    private static final int AD_EVERY = 12;

    public static Intent intent(Context c, WhatsappType type, boolean selecting) {
        return new Intent(c, SelectActivity.class).putExtra(EXTRA_TYPE, type.toString()).putExtra(EXTRA_SELECTING, selecting);
    }

    private TileAdapter adapter;
    private TextView count, selectAll, note, empty;
    private MaterialButton keep;
    private View repost, share;
    private final AdSlots adSlots = new AdSlots();
    private WhatsappType type;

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
        adapter.setSelecting(true);
        adapter.setAdEvery(AD_EVERY);
        GridLayoutManager lm = new GridLayoutManager(this, 3);
        lm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return adapter.isAd(position) ? 3 : 1;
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

        findViewById(R.id.select_close).setOnClickListener(v -> finish());
        selectAll.setOnClickListener(v -> adapter.selectAll(adapter.selectedCount() < adapter.items().size()));
        keep.setOnClickListener(v -> keepSelected());
        repost.setOnClickListener(v -> RepostSheet.show(this, selectedList(), null));
        share.setOnClickListener(v -> shareSelected());
        onSelectionChanged(0);
    }

    @Override
    protected void onStart() {
        super.onStart();
        final Context app = getApplicationContext();
        Bg.load(() -> {
            List<StatusItem> list = StatusRepository.load(app, type);
            StatusRepository.hydrateDurations(app, list);
            return list;
        }, list -> {
            if (isFinishing() || list == null) return;
            adapter.setItems(list);
            empty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            onSelectionChanged(adapter.selectedCount());
        });
        adSlots.load(this, 3, ads -> adapter.setAds(ads));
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
                    : r.kept == 0 ? getString(R.string.keep_failed)
                    : r.skipped > 0 ? getString(R.string.kept_snack_skipped, r.kept, r.skipped)
                    : r.kept == 1 ? getString(R.string.kept_snack_one, UiBits.size(app, r.bytes))
                    : getString(R.string.kept_snack_many, r.kept, UiBits.size(app, r.bytes));
            Snackbar.make(findViewById(R.id.select_root), msg, Snackbar.LENGTH_SHORT).show();
            if (r.kept > 0) {
                // Refresh the tiles so the new ticks show, then leave once the person has seen the result.
                findViewById(R.id.select_root).postDelayed(this::finish, 900);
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
    }

    @Override
    public void onLongPress(StatusItem item, int position) {
        adapter.toggle(item);
    }

    @Override
    public void onSelectionChanged(int n) {
        if (count == null) return;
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

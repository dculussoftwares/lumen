package com.softwares.bannari.whatstouch.ui;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.KeptMaintenance;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.LegacyImporter;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.TimeLeft;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Kept: everything the person saved, the way a gallery would show it, with albums and a clean-up. */
public class KeptFragment extends Fragment {
    private static final int TILE_DP = 130;
    private static final int T_STATS = 0, T_CHIPS = 1, T_SECTION = 2, T_ALBUM = 3, T_NEW_ALBUM = 4, T_TILE = 5, T_EMPTY = 6;

    private static final class Row {
        final int type;
        String title, action;
        StatusItem item;
        KeptStore.Album album;
        int albumKind; // 0 favourites, 1 auto-saved, 2 user album
        StatusItem cover;
        int count;

        Row(int type) {
            this.type = type;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final List<StatusItem> visible = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    private boolean selecting;

    private int filter = KeptStore.FILTER_ALL;
    private long albumId = -1;
    private String scopeTitle;
    private String query = "";

    private long totalCount, totalBytes;
    private int favCount, autoCount;
    private List<KeptStore.Album> albums = new ArrayList<>();
    private StatusItem favCover, autoCover;
    private KeptMaintenance.Plan plan;
    private List<StatusItem> all = new ArrayList<>();
    private int token;
    private Set<Long> appOnly = new HashSet<>();
    /** Album name of each filed item, for search. */
    private Map<Long, String> albumNames = new HashMap<>();
    /** The library has been read into this view. Until then there is nothing to filter. */
    private boolean loaded;
    private AlertDialog deleteDialog;
    /** The delete question was open when the screen was rebuilt: ask again once loaded. */
    private boolean askDeleteAgain;
    private boolean restoreSearch;
    /** Row ids waiting for the system "allow Lumen to delete?" dialog. */
    private final List<Long> awaitingSystemDelete = new ArrayList<>();
    private int alreadyDeleted;
    /** Hashing the library is slow; it must not hold up saving and deleting on the shared pool. */
    private static final ExecutorService PLANNER = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<IntentSenderRequest> systemDelete =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), this::onSystemDelete);

    /** Back closes selection or search before it leaves the screen. */
    private final OnBackPressedCallback back = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            if (selecting) setSelecting(false);
            else openSearch(false);
        }
    };

    private RecyclerView list;
    private Adapter adapter;
    private View loading, bar, searchBar, selectBar, dock;
    private EditText searchInput;
    private TextView selectCount, selectAll;

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        if (state == null) return;
        filter = state.getInt("filter", KeptStore.FILTER_ALL);
        albumId = state.getLong("album", -1);
        scopeTitle = state.getString("scope");
        query = state.getString("query", "");
        restoreSearch = state.getBoolean("searching");
        selecting = state.getBoolean("selecting");
        ArrayList<String> picked = state.getStringArrayList("selected");
        if (picked != null) selected.addAll(picked);
        askDeleteAgain = state.getBoolean("ask_delete");
        long[] waiting = state.getLongArray("awaiting_delete");
        if (waiting != null) for (long id : waiting) awaitingSystemDelete.add(id);
        alreadyDeleted = state.getInt("already_deleted");
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("filter", filter);
        out.putLong("album", albumId);
        out.putString("scope", scopeTitle);
        out.putString("query", query);
        out.putBoolean("searching", searchBar == null ? restoreSearch : searchBar.getVisibility() == View.VISIBLE);
        out.putBoolean("selecting", selecting);
        out.putStringArrayList("selected", new ArrayList<>(selected));
        out.putBoolean("ask_delete", askDeleteAgain || (deleteDialog != null && deleteDialog.isShowing()));
        long[] waiting = new long[awaitingSystemDelete.size()];
        for (int i = 0; i < waiting.length; i++) waiting[i] = awaitingSystemDelete.get(i);
        out.putLongArray("awaiting_delete", waiting);
        out.putInt("already_deleted", alreadyDeleted);
    }

    @Override
    public void onDestroyView() {
        if (searchBar != null) restoreSearch = searchBar.getVisibility() == View.VISIBLE;
        if (deleteDialog != null) deleteDialog.dismiss();
        deleteDialog = null;
        searchBar = null;
        loaded = false;
        super.onDestroyView();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_kept, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        list = v.findViewById(R.id.kept_list);
        loading = v.findViewById(R.id.kept_loading);
        bar = v.findViewById(R.id.kept_bar);
        searchBar = v.findViewById(R.id.kept_search_bar);
        selectBar = v.findViewById(R.id.kept_select_bar);
        dock = v.findViewById(R.id.kept_dock);
        searchInput = v.findViewById(R.id.kept_search_input);
        selectCount = v.findViewById(R.id.kept_select_count);
        selectAll = v.findViewById(R.id.kept_select_all);

        adapter = new Adapter();
        // Three across on a phone, more on tablets and unfolded foldables.
        final int columns = Math.max(3, getResources().getConfiguration().screenWidthDp / TILE_DP);
        GridLayoutManager lm = new GridLayoutManager(requireContext(), columns);
        lm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                int t = rows.get(position).type;
                return t == T_TILE || t == T_ALBUM || t == T_NEW_ALBUM ? 1 : columns;
            }
        });
        list.setLayoutManager(lm);
        list.setAdapter(adapter);
        list.setItemAnimator(null);
        final int gap = (int) (4 * getResources().getDisplayMetrics().density);
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull android.graphics.Rect out, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                int p = parent.getChildAdapterPosition(view);
                if (p < 0 || p >= rows.size()) return;
                int t = rows.get(p).type;
                if (t == T_TILE || t == T_ALBUM || t == T_NEW_ALBUM) out.set(gap, gap, gap, gap);
                else out.set(0, 0, 0, gap * 2);
            }
        });

        v.findViewById(R.id.kept_search).setOnClickListener(x -> openSearch(true));
        v.findViewById(R.id.kept_search_close).setOnClickListener(x -> openSearch(false));
        v.findViewById(R.id.kept_select).setOnClickListener(x -> setSelecting(true));
        v.findViewById(R.id.kept_select_close).setOnClickListener(x -> setSelecting(false));
        selectAll.setOnClickListener(x -> toggleSelectAll());
        // Put search and selection back as they were before a rotation or theme change.
        searchBar.setVisibility(restoreSearch ? View.VISIBLE : View.GONE);
        searchInput.setText(restoreSearch ? query : "");
        if (!restoreSearch) query = "";
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString().trim().toLowerCase(Locale.getDefault());
                rebuild();
            }
        });
        v.findViewById(R.id.dock_repost).setOnClickListener(x -> RepostSheet.show(requireActivity(), selectedItems(), null));
        v.findViewById(R.id.dock_share).setOnClickListener(x -> shareSelected());
        v.findViewById(R.id.dock_album).setOnClickListener(x -> chooseAlbum());
        v.findViewById(R.id.dock_delete).setOnClickListener(x -> confirmDelete());
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), back);
        if (selecting) showSelectionBars(true);
        updateSelectionUi();
        updateBack();
    }

    private void updateBack() {
        back.setEnabled(!isHidden() && (selecting || searchBar.getVisibility() == View.VISIBLE));
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) reload();
        else if (selecting) setSelecting(false);
        if (getView() != null) updateBack();
    }

    // ------------------------------------------------------------------ loading

    private void reload() {
        if (!isAdded() || isHidden() || getView() == null) return;
        final Context app = requireContext().getApplicationContext();
        final int f = filter;
        final long a = albumId;
        final int my = ++token;
        if (rows.isEmpty()) loading.setVisibility(View.VISIBLE);
        // An old plan must not stay tappable while the library may have changed.
        plan = null;
        refreshStats();
        Bg.run(() -> {
            LegacyImporter.importOnce(app);
            KeptStore store = KeptStore.get(app);
            List<StatusItem> items = KeptMaintenance.verified(app, store.library(f, a));
            // The grid always needs the whole library for the album covers and the stats.
            long[] stats = store.stats();
            List<KeptStore.Album> albumList = store.albums();
            int fav = store.count(KeptStore.FILTER_FAVOURITES);
            int auto = store.count(KeptStore.FILTER_AUTO);
            List<StatusItem> favs = store.library(KeptStore.FILTER_FAVOURITES, -1);
            List<StatusItem> autos = store.library(KeptStore.FILTER_AUTO, -1);
            final List<StatusItem> covers = new ArrayList<>();
            for (KeptStore.Album al : albumList) {
                List<StatusItem> inAlbum = store.library(KeptStore.FILTER_ALBUM, al.id);
                covers.add(inAlbum.isEmpty() ? null : inAlbum.get(0));
            }
            final KeptStore.Album[] albumArray = albumList.toArray(new KeptStore.Album[0]);
            StatusItem[] coverArray = covers.toArray(new StatusItem[0]);
            Set<Long> inAppOnly = store.appOnlyIds();
            Map<Long, String> names = store.albumNamesByItem();
            Bg.post(() -> {
                if (my != token || !isAdded() || getView() == null) return;
                loading.setVisibility(View.GONE);
                all = items;
                appOnly = inAppOnly;
                albumNames = names;
                totalCount = stats[0];
                totalBytes = stats[1];
                albums = new ArrayList<>(java.util.Arrays.asList(albumArray));
                albumCovers = coverArray;
                favCount = fav;
                autoCount = auto;
                favCover = favs.isEmpty() ? null : favs.get(0);
                autoCover = autos.isEmpty() ? null : autos.get(0);
                loaded = true;
                rebuild();
                if (askDeleteAgain) {
                    askDeleteAgain = false;
                    confirmDelete();
                }
                loadPlan(app, my);
            });
        });
    }

    private StatusItem[] albumCovers = new StatusItem[0];

    private void loadPlan(final Context app, final int my) {
        PLANNER.execute(() -> {
            KeptMaintenance.Plan p;
            try {
                p = KeptMaintenance.plan(app);
            } catch (RuntimeException e) {
                Log.w("KeptFragment", "free-up plan failed", e);
                return;
            }
            Bg.post(() -> {
                if (my != token || !isAdded()) return;
                plan = p;
                refreshStats();
            });
        });
    }

    private void refreshStats() {
        if (!rows.isEmpty() && rows.get(0).type == T_STATS) adapter.notifyItemChanged(0);
    }

    // ------------------------------------------------------------------ rows

    private void rebuild() {
        // Filtering an unread library would drop a restored selection.
        if (!loaded) return;
        rows.clear();
        visible.clear();

        Row stats = new Row(T_STATS);
        rows.add(stats);
        rows.add(new Row(T_CHIPS));

        boolean scoped = albumId >= 0 || filter == KeptStore.FILTER_AUTO;
        boolean searching = !query.isEmpty();
        if (!scoped && !searching && filter == KeptStore.FILTER_ALL) {
            Row head = new Row(T_SECTION);
            head.title = getString(R.string.albums);
            rows.add(head);
            Row fav = albumRow(0, getString(R.string.album_favourites), favCount, favCover, null);
            Row auto = albumRow(1, getString(R.string.album_auto), autoCount, autoCover, null);
            rows.add(fav);
            rows.add(auto);
            rows.add(new Row(T_NEW_ALBUM));
            for (int i = 0; i < albums.size(); i++) {
                rows.add(albumRow(2, albums.get(i).name, albums.get(i).count, i < albumCovers.length ? albumCovers[i] : null, albums.get(i)));
            }
        }
        if (scoped) {
            Row head = new Row(T_SECTION);
            head.title = getString(R.string.showing_scope, scopeTitle == null ? "" : scopeTitle);
            head.action = getString(R.string.clear);
            rows.add(head);
        }

        List<StatusItem> shown = new ArrayList<>();
        SimpleDateFormat day = new SimpleDateFormat("d MMMM yyyy", Locale.getDefault());
        SimpleDateFormat monthYear = new SimpleDateFormat("LLLL yyyy", Locale.getDefault());
        for (StatusItem i : all) if (matches(i, day, monthYear)) shown.add(i);
        visible.addAll(shown);
        // Only what can be seen stays selected, so the count matches what an action will touch.
        Set<String> shownUris = new HashSet<>();
        for (StatusItem i : shown) shownUris.add(i.uri);
        selected.retainAll(shownUris);

        if (shown.isEmpty()) {
            Row empty = new Row(T_EMPTY);
            empty.title = totalCount == 0 ? getString(R.string.kept_empty_title) : getString(R.string.kept_empty_filtered);
            empty.action = totalCount == 0 ? getString(R.string.kept_empty_body) : null;
            rows.add(empty);
        } else {
            String lastMonth = null;
            int thisYear = Calendar.getInstance().get(Calendar.YEAR);
            for (StatusItem i : shown) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(i.keptAtMs);
                String pattern = c.get(Calendar.YEAR) == thisYear ? "LLLL" : "LLLL yyyy";
                String month = new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(i.keptAtMs));
                if (!month.equals(lastMonth)) {
                    Row m = new Row(T_SECTION);
                    m.title = month;
                    rows.add(m);
                    lastMonth = month;
                }
                Row tile = new Row(T_TILE);
                tile.item = i;
                rows.add(tile);
            }
        }
        adapter.notifyDataSetChanged();
        updateSelectionUi();
    }

    private Row albumRow(int kind, String name, int count, StatusItem cover, KeptStore.Album album) {
        Row r = new Row(T_ALBUM);
        r.albumKind = kind;
        r.title = name;
        r.count = count;
        r.cover = cover;
        r.album = album;
        return r;
    }

    /** Search looks at the date kept, photo or video, the album and the file name. */
    private boolean matches(StatusItem i, SimpleDateFormat day, SimpleDateFormat monthYear) {
        if (query.isEmpty()) return true;
        Date kept = new Date(i.keptAtMs);
        String album = albumNames.get(i.keptId);
        String text = i.name + "\n" + day.format(kept) + "\n" + monthYear.format(kept) + "\n"
                + getString(i.isVideo() ? R.string.chip_videos : R.string.chip_photos)
                + (album == null ? "" : "\n" + album);
        return text.toLowerCase(Locale.getDefault()).contains(query);
    }

    private void setFilter(int f) {
        filter = f;
        albumId = -1;
        scopeTitle = null;
        reload();
    }

    private void openAlbum(Row r) {
        if (r.albumKind == 0) {
            filter = KeptStore.FILTER_FAVOURITES;
            albumId = -1;
            scopeTitle = null;
        } else if (r.albumKind == 1) {
            filter = KeptStore.FILTER_AUTO;
            albumId = -1;
            scopeTitle = r.title;
        } else {
            filter = KeptStore.FILTER_ALBUM;
            albumId = r.album.id;
            scopeTitle = r.title;
        }
        reload();
    }

    // ------------------------------------------------------------------ search, selection

    private void openSearch(boolean open) {
        searchBar.setVisibility(open ? View.VISIBLE : View.GONE);
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (open) {
            searchInput.requestFocus();
            imm.showSoftInput(searchInput, 0);
        } else {
            searchInput.setText("");
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }
        updateBack();
    }

    private void setSelecting(boolean on) {
        selecting = on;
        selected.clear();
        showSelectionBars(on);
        adapter.notifyDataSetChanged();
        updateSelectionUi();
        updateBack();
    }

    private void showSelectionBars(boolean on) {
        selectBar.setVisibility(on ? View.VISIBLE : View.GONE);
        dock.setVisibility(on ? View.VISIBLE : View.GONE);
        View nav = requireActivity().findViewById(R.id.home_navigation);
        if (nav != null) nav.setVisibility(on ? View.GONE : View.VISIBLE);
    }

    private void toggleSelectAll() {
        if (selected.size() == visible.size()) selected.clear();
        else for (StatusItem i : visible) selected.add(i.uri);
        adapter.notifyDataSetChanged();
        updateSelectionUi();
    }

    private void updateSelectionUi() {
        if (selectCount == null) return;
        selectCount.setText(getString(R.string.selected_count, selected.size()));
        selectAll.setText(selected.size() == visible.size() && !visible.isEmpty() ? R.string.select_none : R.string.select_all);
        boolean any = !selected.isEmpty();
        for (int id : new int[]{R.id.dock_repost, R.id.dock_share, R.id.dock_album, R.id.dock_delete}) {
            View b = requireView().findViewById(id);
            b.setEnabled(any);
        }
    }

    private List<StatusItem> selectedItems() {
        List<StatusItem> out = new ArrayList<>();
        for (StatusItem i : visible) if (selected.contains(i.uri)) out.add(i);
        return out;
    }

    private void shareSelected() {
        final List<StatusItem> picked = selectedItems();
        if (picked.isEmpty()) return;
        final Context app = requireContext().getApplicationContext();
        Bg.load(() -> ShareHelper.prepare(app, picked), uris -> {
            if (isAdded() && uris != null) ShareHelper.send(requireContext(), uris, ShareHelper.allVideo(picked), ShareHelper.Target.ANY);
        });
    }

    private void confirmDelete() {
        final List<StatusItem> picked = selectedItems();
        if (picked.isEmpty()) return;
        deleteDialog = new AlertDialog.Builder(requireContext(), R.style.Lumen_Dialog)
                .setTitle(getString(R.string.delete_selected_title, picked.size()))
                .setMessage(R.string.delete_selected_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    final Context app = requireContext().getApplicationContext();
                    Bg.run(() -> {
                        int deleted = 0, locked = 0;
                        final List<StatusItem> failed = new ArrayList<>();
                        for (StatusItem i : picked) {
                            if (KeepManager.remove(app, i)) deleted++;
                            else if (KeepManager.isLocked(i.keptUri)) {
                                // Not even the system dialog can help; without this it could never leave Kept.
                                KeepManager.forget(app, i);
                                locked++;
                            } else failed.add(i);
                        }
                        final int done = deleted;
                        final boolean leftInGallery = locked > 0;
                        Bg.post(() -> {
                            if (!isAdded()) return;
                            setSelecting(false);
                            if (askSystemToDelete(failed, done)) return;
                            reload();
                            if (leftInGallery && failed.isEmpty()) snack(getString(R.string.removed_still_in_gallery));
                            else reportDeleted(done, failed.size());
                        });
                    });
                })
                .show();
    }

    /** Android 11+: files this install does not own can only be deleted with the person's consent. */
    private boolean askSystemToDelete(List<StatusItem> failed, int done) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || failed.isEmpty()) return false;
        List<Uri> uris = new ArrayList<>();
        List<Long> asked = new ArrayList<>();
        for (StatusItem i : failed) {
            Uri uri = i.keptUri == null ? null : Uri.parse(i.keptUri);
            if (uri != null && MediaStore.AUTHORITY.equals(uri.getAuthority())) {
                uris.add(uri);
                asked.add(i.keptId);
            }
        }
        // Anything else that failed cannot be helped by the system dialog.
        if (asked.size() != failed.size()) return false;
        try {
            PendingIntent ask = MediaStore.createDeleteRequest(requireContext().getContentResolver(), uris);
            awaitingSystemDelete.clear();
            awaitingSystemDelete.addAll(asked);
            alreadyDeleted = done;
            systemDelete.launch(new IntentSenderRequest.Builder(ask.getIntentSender()).build());
            return true;
        } catch (RuntimeException e) {
            Log.w("KeptFragment", "delete request failed", e);
            return false;
        }
    }

    private void onSystemDelete(ActivityResult result) {
        if (!isAdded()) return;
        final List<Long> asked = new ArrayList<>(awaitingSystemDelete);
        awaitingSystemDelete.clear();
        if (result.getResultCode() != Activity.RESULT_OK) {
            reload();
            reportDeleted(alreadyDeleted, asked.size());
            return;
        }
        final Context app = requireContext().getApplicationContext();
        final int done = alreadyDeleted + asked.size();
        Bg.run(() -> {
            KeptStore store = KeptStore.get(app);
            for (long id : asked) {
                StatusItem row = store.byId(id);
                if (row != null) KeepManager.forget(app, row);
            }
            Bg.post(() -> {
                if (!isAdded()) return;
                reload();
                reportDeleted(done, 0);
            });
        });
    }

    private void reportDeleted(int done, int failed) {
        snack(failed == 0 ? getString(R.string.deleted_many, done) : getString(R.string.delete_failed_some, failed));
    }

    private void moveToGallery() {
        final Context app = requireContext().getApplicationContext();
        final List<Long> ids = new ArrayList<>(appOnly);
        appOnly = new HashSet<>();
        refreshStats();
        Bg.run(() -> {
            int moved = 0;
            for (long id : ids) if (KeepManager.moveToGallery(app, id)) moved++;
            final int done = moved;
            Bg.post(() -> {
                if (!isAdded()) return;
                reload();
                snack(done == ids.size() ? getString(R.string.moved_to_gallery, done)
                        : getString(R.string.move_to_gallery_failed, ids.size() - done));
            });
        });
    }

    private void chooseAlbum() {
        final List<StatusItem> picked = selectedItems();
        if (picked.isEmpty()) return;
        final List<KeptStore.Album> choices = new ArrayList<>(albums);
        String[] names = new String[choices.size() + 1];
        for (int i = 0; i < choices.size(); i++) names[i] = choices.get(i).name;
        names[choices.size()] = getString(R.string.album_new);
        new AlertDialog.Builder(requireContext(), R.style.Lumen_Dialog)
                .setTitle(R.string.album_add_title)
                .setItems(names, (d, which) -> {
                    if (which == choices.size()) askAlbumName(name -> addToAlbum(picked, -1, name));
                    else addToAlbum(picked, choices.get(which).id, choices.get(which).name);
                })
                .show();
    }

    private void addToAlbum(final List<StatusItem> picked, final long id, final String name) {
        final Context app = requireContext().getApplicationContext();
        Bg.run(() -> {
            KeptStore store = KeptStore.get(app);
            long target = id >= 0 ? id : store.createAlbum(name);
            for (StatusItem i : picked) if (i.keptId >= 0) store.setAlbum(i.keptId, target);
            Bg.post(() -> {
                if (!isAdded()) return;
                setSelecting(false);
                reload();
                snack(getString(R.string.album_added, name));
            });
        });
    }

    private interface NameDone {
        void done(String name);
    }

    private void askAlbumName(final NameDone then) {
        final EditText input = new EditText(requireContext());
        input.setHint(R.string.album_name_hint);
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        FrameLayoutHelper.pad(input, requireContext());
        new AlertDialog.Builder(requireContext(), R.style.Lumen_Dialog)
                .setTitle(R.string.album_new)
                .setView(input)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.album_create, (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) then.done(name);
                })
                .show();
    }

    private void createAlbumOnly() {
        askAlbumName(name -> {
            final Context app = requireContext().getApplicationContext();
            Bg.run(() -> {
                KeptStore.get(app).createAlbum(name);
                Bg.post(this::reload);
            });
        });
    }

    private void confirmDeleteAlbum(final Row r) {
        new AlertDialog.Builder(requireContext(), R.style.Lumen_Dialog)
                .setTitle(getString(R.string.album_delete_title, r.title))
                .setMessage(R.string.album_delete_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    final Context app = requireContext().getApplicationContext();
                    Bg.run(() -> {
                        KeptStore.get(app).deleteAlbum(r.album.id);
                        Bg.post(this::reload);
                    });
                })
                .show();
    }

    private void freeUp() {
        if (plan == null || plan.bytes <= 0) return;
        final KeptMaintenance.Plan p = plan;
        String body = p.duplicates > 0 && p.oldAutoSaves > 0 ? getString(R.string.free_up_body, p.duplicates, p.oldAutoSaves)
                : p.duplicates > 0 ? getString(R.string.free_up_body_dupes, p.duplicates)
                : getString(R.string.free_up_body_old, p.oldAutoSaves);
        new AlertDialog.Builder(requireContext(), R.style.Lumen_Dialog)
                .setTitle(getString(R.string.free_up, UiBits.size(requireContext(), p.bytes)))
                .setMessage(body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.free_up_action, (d, w) -> {
                    final Context app = requireContext().getApplicationContext();
                    plan = null;
                    refreshStats();
                    Bg.run(() -> {
                        final long freed = KeptMaintenance.apply(app, p);
                        Bg.post(() -> {
                            if (!isAdded()) return;
                            reload();
                            snack(getString(R.string.free_up_done, UiBits.size(app, freed)));
                        });
                    });
                })
                .show();
    }

    private void snack(String msg) {
        if (getView() == null) return;
        Snackbar bar = Snackbar.make(getView(), msg, Snackbar.LENGTH_SHORT);
        View nav = requireActivity().findViewById(R.id.home_navigation);
        if (nav != null && nav.getVisibility() == View.VISIBLE) bar.setAnchorView(nav);
        bar.show();
    }

    // ------------------------------------------------------------------ adapter

    private final class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            LayoutInflater in = LayoutInflater.from(parent.getContext());
            int layout;
            switch (type) {
                case T_STATS: layout = R.layout.item_kept_stats; break;
                case T_CHIPS: layout = R.layout.item_kept_chips; break;
                case T_SECTION: layout = R.layout.item_kept_section; break;
                case T_ALBUM: layout = R.layout.item_kept_album; break;
                case T_NEW_ALBUM: layout = R.layout.item_kept_new_album; break;
                case T_TILE: layout = R.layout.tile_status; break;
                default: layout = R.layout.empty_kept; break;
            }
            return new RecyclerView.ViewHolder(in.inflate(layout, parent, false)) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
            Row r = rows.get(position);
            View v = h.itemView;
            switch (r.type) {
                case T_STATS: bindStats(v); break;
                case T_CHIPS: bindChips(v); break;
                case T_SECTION: bindSection(v, r); break;
                case T_ALBUM: bindAlbum(v, r); break;
                case T_NEW_ALBUM: v.setOnClickListener(x -> createAlbumOnly()); break;
                case T_TILE: bindTile(v, r); break;
                default:
                    ((TextView) v.findViewById(R.id.empty_title)).setText(r.title);
                    TextView body = v.findViewById(R.id.empty_body);
                    body.setText(r.action);
                    body.setVisibility(r.action == null ? View.GONE : View.VISIBLE);
            }
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }
    }

    private void bindStats(View v) {
        ((TextView) v.findViewById(R.id.stats_count)).setText(String.valueOf(totalCount));
        ((TextView) v.findViewById(R.id.stats_label)).setText(getString(totalCount == 1 ? R.string.item_kept_one : R.string.items_kept, UiBits.size(requireContext(), totalBytes)));
        com.google.android.material.button.MaterialButton free = v.findViewById(R.id.stats_free);
        boolean can = plan != null && plan.bytes > 0;
        free.setVisibility(can ? View.VISIBLE : View.GONE);
        if (can) {
            free.setText(getString(R.string.free_up, UiBits.size(requireContext(), plan.bytes)));
            free.setOnClickListener(x -> freeUp());
        }
        TextView note = v.findViewById(R.id.stats_app_only);
        note.setVisibility(appOnly.isEmpty() ? View.GONE : View.VISIBLE);
        if (!appOnly.isEmpty()) note.setText(getString(R.string.kept_app_only_count, appOnly.size()));
        View move = v.findViewById(R.id.stats_move);
        boolean canMove = !appOnly.isEmpty() && new LumenPrefs(requireContext()).showInGallery();
        move.setVisibility(canMove ? View.VISIBLE : View.GONE);
        move.setOnClickListener(x -> moveToGallery());
    }

    private void bindChips(View v) {
        LinearLayout row = v.findViewById(R.id.chips_row);
        row.removeAllViews();
        int[] filters = {KeptStore.FILTER_ALL, KeptStore.FILTER_PHOTOS, KeptStore.FILTER_VIDEOS, KeptStore.FILTER_FAVOURITES};
        int[] names = {R.string.chip_all, R.string.chip_photos, R.string.chip_videos, R.string.chip_favourites};
        Typeface face = ResourcesCompat.getFont(requireContext(), R.font.jakarta_semibold);
        for (int i = 0; i < filters.length; i++) {
            final int f = filters[i];
            boolean on = filter == f && albumId < 0;
            TextView chip = new TextView(requireContext());
            chip.setText(names[i]);
            chip.setTypeface(face);
            chip.setTextSize(14);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight((int) (44 * getResources().getDisplayMetrics().density));
            int pad = (int) (18 * getResources().getDisplayMetrics().density);
            chip.setPadding(pad, 0, pad, 0);
            chip.setBackgroundResource(on ? R.drawable.bg_tab_selected_pill : R.drawable.bg_chip_off);
            chip.setTextColor(ContextCompat.getColor(requireContext(), on ? R.color.lumen_on_ink : R.color.lumen_muted));
            chip.setSelected(on);
            chip.setOnClickListener(x -> setFilter(f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd((int) (8 * getResources().getDisplayMetrics().density));
            row.addView(chip, lp);
        }
    }

    private void bindSection(View v, Row r) {
        ((TextView) v.findViewById(R.id.section_title)).setText(r.title);
        TextView action = v.findViewById(R.id.section_action);
        action.setVisibility(r.action == null ? View.GONE : View.VISIBLE);
        if (r.action != null) {
            action.setText(r.action);
            action.setOnClickListener(x -> setFilter(KeptStore.FILTER_ALL));
        }
    }

    private void bindAlbum(View v, final Row r) {
        ImageView cover = v.findViewById(R.id.album_cover);
        ImageView icon = v.findViewById(R.id.album_icon);
        ((TextView) v.findViewById(R.id.album_name)).setText(r.title);
        ((TextView) v.findViewById(R.id.album_count)).setText(r.count == 1 ? getString(R.string.album_items_one) : getString(R.string.album_items_many, r.count));
        if (r.cover != null) UiBits.thumb(cover, r.cover);
        else {
            com.bumptech.glide.Glide.with(cover).clear(cover);
            cover.setImageDrawable(null);
        }
        icon.setVisibility(r.albumKind == 0 || r.albumKind == 1 ? View.VISIBLE : View.GONE);
        icon.setImageResource(r.albumKind == 0 ? R.drawable.ic_star_badge : R.drawable.ic_clock_badge);
        v.setOnClickListener(x -> openAlbum(r));
        v.setOnLongClickListener(x -> {
            if (r.albumKind != 2) return false;
            confirmDeleteAlbum(r);
            return true;
        });
    }

    private void bindTile(View v, final Row r) {
        final StatusItem item = r.item;
        UiBits.thumb((ImageView) v.findViewById(R.id.tile_image), item);
        v.findViewById(R.id.tile_time).setVisibility(View.GONE);
        // Here the corner badge marks copies that are only inside the app (not in the gallery).
        boolean onlyInApp = appOnly.contains(item.keptId);
        ImageView badge = v.findViewById(R.id.tile_kept);
        badge.setVisibility(onlyInApp ? View.VISIBLE : View.GONE);
        if (onlyInApp) {
            badge.setImageResource(R.drawable.ic_folder);
            badge.setColorFilter(ContextCompat.getColor(requireContext(), R.color.lumen_ink));
        }
        TextView length = v.findViewById(R.id.tile_length);
        length.setVisibility(item.isVideo() ? View.VISIBLE : View.GONE);
        if (item.isVideo()) length.setText(item.durationMs > 0 ? TimeLeft.clock(item.durationMs) : "");
        v.findViewById(R.id.tile_star).setVisibility(item.favourite && !selecting ? View.VISIBLE : View.GONE);
        boolean isSel = selected.contains(item.uri);
        ImageView check = v.findViewById(R.id.tile_check);
        check.setVisibility(selecting ? View.VISIBLE : View.GONE);
        check.setImageResource(isSel ? R.drawable.bg_select_on : R.drawable.bg_select_off);
        v.findViewById(R.id.tile_ring).setVisibility(selecting && isSel ? View.VISIBLE : View.GONE);
        v.setContentDescription(UiBits.title(requireContext(), item) + (item.favourite ? ", " + getString(R.string.chip_favourites) : "")
                + (onlyInApp ? ", " + getString(R.string.only_in_app) : ""));
        v.setOnClickListener(x -> {
            if (selecting) {
                if (!selected.remove(item.uri)) selected.add(item.uri);
                int at = rows.indexOf(r);
                if (at >= 0) adapter.notifyItemChanged(at);
                updateSelectionUi();
            } else {
                ViewerActivity.open(requireActivity(), visible, visible.indexOf(item));
            }
        });
        v.setOnLongClickListener(x -> {
            if (!selecting) setSelecting(true);
            selected.add(item.uri);
            adapter.notifyDataSetChanged();
            updateSelectionUi();
            return true;
        });
    }
}

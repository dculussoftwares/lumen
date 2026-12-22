package com.softwares.bannari.whatstouch.ui;

import com.softwares.bannari.whatstouch.tasks.CutService;
import androidx.lifecycle.Observer;
import android.app.Application;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.ClipMaker;
import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.TimeLeft;
import com.softwares.bannari.whatstouch.data.VideoClipper;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Long video: pick a video, cut it into clips that fit Status, save them or post them in order. */
public class StudioFragment extends Fragment {
    private static final int[] LENGTHS = {15, 30, 60};
    private static final int STRIP_TILES = 6;
    private static final int[] TONES = {0xFFB59A7A, 0xFFB88278, 0xFFC2B07C, 0xFF7C9A8A, 0xFF8E82A8, 0xFF6F8CA3};

    private static final String STATE_SOURCE = "studio_source";

    private enum Then {SAVE, POST}

    private LumenPrefs prefs;
    private Session session;

    private View details, progressBox, actions;
    private ImageView frame;
    private View pick, pickLabel, change;
    private TextView name, count, total, hint, progressText;
    private LinearLayout strip, lengths;
    private LinearProgressIndicator progress;
    private SwitchMaterial numberSwitch;
    private View cancelLink;

    private final ActivityResultLauncher<PickVisualMediaRequest> picker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) session.choose(uri, false);
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new ViewModelProvider(this).get(Session.class);
        session.attach(requireActivity().getApplication());
        // Only needed after the process was killed; a screen rebuild keeps the session.
        String saved = savedInstanceState == null ? null : savedInstanceState.getString(STATE_SOURCE);
        if (saved != null && session.source == null) session.choose(Uri.parse(saved), true);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (session.source != null) outState.putString(STATE_SOURCE, session.source.toString());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_studio, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        // The XML attribute for this only works from Android 12.
        v.findViewById(R.id.studio_card).setClipToOutline(true);
        v.findViewById(R.id.studio_strip).setClipToOutline(true);
        super.onViewCreated(v, savedInstanceState);
        UiBits.limitWidth(v.findViewById(R.id.studio_content));
        prefs = new LumenPrefs(requireContext());
        details = v.findViewById(R.id.studio_details);
        frame = v.findViewById(R.id.studio_frame);
        pick = v.findViewById(R.id.studio_pick);
        pickLabel = v.findViewById(R.id.studio_pick_label);
        change = v.findViewById(R.id.studio_change);
        name = v.findViewById(R.id.studio_name);
        strip = v.findViewById(R.id.studio_strip);
        count = v.findViewById(R.id.studio_count);
        total = v.findViewById(R.id.studio_total);
        lengths = v.findViewById(R.id.studio_lengths);
        hint = v.findViewById(R.id.studio_hint);
        actions = v.findViewById(R.id.studio_actions);
        progressBox = v.findViewById(R.id.studio_progress_box);
        progress = v.findViewById(R.id.studio_progress);
        progressText = v.findViewById(R.id.studio_progress_text);

        View numberRow = v.findViewById(R.id.studio_number);
        ((TextView) numberRow.findViewById(R.id.pref_title)).setText(R.string.studio_number);
        ((TextView) numberRow.findViewById(R.id.pref_sub)).setText(R.string.studio_number_sub);
        numberSwitch = numberRow.findViewById(R.id.pref_switch);
        numberSwitch.setChecked(prefs.numberClips());
        numberSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.setNumberClips(on);
            renderHint();
        });

        View.OnClickListener open = x -> picker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE).build());
        v.findViewById(R.id.studio_card).setOnClickListener(x -> {
            if (session.source == null) open.onClick(x);
        });
        pick.setOnClickListener(open);
        change.setOnClickListener(open);
        v.findViewById(R.id.studio_save).setOnClickListener(x -> run(Then.SAVE));
        v.findViewById(R.id.studio_post).setOnClickListener(x -> run(Then.POST));
        cancelLink = v.findViewById(R.id.studio_cancel);
        cancelLink.setOnClickListener(x -> session.cancel());
        renderLengths();
        renderHint();
        session.content.observe(getViewLifecycleOwner(), x -> render());
        session.status.observe(getViewLifecycleOwner(), x -> update());
    }

    // ------------------------------------------------------------------ render

    private void render() {
        boolean has = session.source != null;
        details.setVisibility(has ? View.VISIBLE : View.GONE);
        pick.setVisibility(has ? View.GONE : View.VISIBLE);
        pickLabel.setVisibility(has ? View.GONE : View.VISIBLE);
        change.setVisibility(has ? View.VISIBLE : View.GONE);
        name.setVisibility(has ? View.VISIBLE : View.GONE);
        if (has) {
            name.setText(session.sourceName + " · " + TimeLeft.clock(session.durationMs));
            renderFrame();
        }
        renderLengths();
        renderCounts();
        renderStrip();
        renderHint();
        update();
    }

    private void renderFrame() {
        Bitmap hero = session.hero;
        for (int i = 0; hero == null && i < session.frames.size(); i++) hero = session.frames.get(i);
        frame.setImageBitmap(hero);
    }

    /** Progress, locked controls and whatever finished while nobody was looking. */
    private void update() {
        boolean cutting = session.running != null;
        boolean busy = cutting || session.saving;
        progressBox.setVisibility(busy ? View.VISIBLE : View.GONE);
        actions.setVisibility(!busy && session.source != null ? View.VISIBLE : View.GONE);
        cancelLink.setVisibility(cutting ? View.VISIBLE : View.GONE);
        if (busy) {
            progressText.setText(getString(cutting ? R.string.studio_cutting : R.string.studio_saving, session.step + 1, session.steps));
            progress.setProgressCompat((int) (1000 * ((session.step + session.fraction) / Math.max(1, session.steps))), false);
        }
        pick.setEnabled(!busy);
        change.setEnabled(!busy);
        numberSwitch.setEnabled(!busy);
        lengths.setAlpha(busy ? 0.5f : 1f);
        for (int i = 0; i < lengths.getChildCount(); i++) lengths.getChildAt(i).setEnabled(!busy);
        requireView().setKeepScreenOn(busy);

        if (session.message != 0) {
            // Resolved here, not in the session, so the in-app language applies.
            String msg = getString(session.message, session.messageArgs);
            session.message = 0;
            snack(msg, session.messageHasView);
        }
        if (session.ready != null) {
            List<File> clips = session.ready;
            session.ready = null;
            post(clips);
        }
    }

    private int clipSeconds() {
        return prefs.clipSeconds();
    }

    private int clips() {
        return ClipMaker.clipCount(session.durationMs, clipSeconds() * 1000L);
    }

    private void renderCounts() {
        if (session.source == null) return;
        int n = clips();
        count.setText(n <= 1 ? getString(R.string.studio_clip_one, TimeLeft.clock(session.durationMs)) : getString(R.string.studio_clips_of, n, clipSeconds()));
        total.setText(TimeLeft.clock(session.durationMs));
    }

    private void renderStrip() {
        strip.removeAllViews();
        if (session.source == null) return;
        int n = clips();
        int tiles = Math.min(n, STRIP_TILES);
        Typeface bold = ResourcesCompat.getFont(requireContext(), R.font.jakarta_bold);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < tiles; i++) {
            android.widget.FrameLayout cell = new android.widget.FrameLayout(requireContext());
            ImageView image = new ImageView(requireContext());
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundColor(TONES[i % TONES.length]);
            Bitmap b = i < session.frames.size() ? session.frames.get(i) : null;
            if (b != null) image.setImageBitmap(b);
            cell.addView(image, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            TextView label = new TextView(requireContext());
            boolean more = n > STRIP_TILES && i == tiles - 1;
            label.setText(more ? getString(R.string.studio_more, n - tiles + 1) : (i + 1) + "/" + n);
            label.setTypeface(bold);
            label.setTextSize(12);
            label.setTextColor(0xFFFFFFFF);
            label.setBackgroundResource(R.drawable.bg_pill_scrim);
            label.setPadding((int) (6 * d), (int) (1 * d), (int) (6 * d), (int) (1 * d));
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
            lp.setMargins((int) (6 * d), (int) (6 * d), 0, 0);
            cell.addView(label, lp);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) cp.setMarginStart((int) (3 * d));
            strip.addView(cell, cp);
        }
        strip.setContentDescription(getString(R.string.studio_clips_of, n, clipSeconds()));
    }

    private void renderLengths() {
        if (lengths == null) return;
        lengths.removeAllViews();
        Typeface bold = ResourcesCompat.getFont(requireContext(), R.font.jakarta_bold);
        float d = getResources().getDisplayMetrics().density;
        for (final int s : LENGTHS) {
            boolean on = clipSeconds() == s;
            TextView b = new TextView(requireContext());
            b.setText(getString(R.string.studio_seconds, s));
            b.setTypeface(bold);
            b.setTextSize(15);
            b.setGravity(Gravity.CENTER);
            b.setTextColor(ContextCompat.getColor(requireContext(), on ? R.color.lumen_on_ink : R.color.lumen_ink));
            b.setBackgroundResource(on ? R.drawable.bg_tab_selected_pill : R.drawable.bg_chip_ground);
            b.setSelected(on);
            b.setEnabled(session.running == null && !session.saving);
            b.setOnClickListener(x -> {
                prefs.setClipSeconds(s);
                renderLengths();
                renderCounts();
                renderStrip();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (46 * d), 1f);
            if (lengths.getChildCount() > 0) lp.setMarginStart((int) (8 * d));
            lengths.addView(b, lp);
        }
    }

    private void renderHint() {
        if (hint == null || numberSwitch == null) return;
        ((TextView) requireView().findViewById(R.id.studio_number).findViewById(R.id.pref_sub))
                .setText(numberSwitch.isChecked() ? R.string.studio_number_sub : R.string.studio_number_sub_lossless);
        hint.setVisibility(numberSwitch.isChecked() ? View.GONE : View.VISIBLE);
    }

    // ------------------------------------------------------------------ making clips

    private void run(final Then then) {
        if (session.source == null || session.running != null || session.saving) return;
        session.make(then, clipSeconds() * 1000L, prefs.numberClips());
    }

    private void post(final List<File> clips) {
        final Context app = requireContext().getApplicationContext();
        List<StatusItem> items = new ArrayList<>();
        for (File f : clips) {
            Uri u = FileProvider.getUriForFile(app, app.getPackageName() + ".provider", f);
            StatusItem item = new StatusItem(u.toString(), f.getName(), MediaType.VIDEO, System.currentTimeMillis(), f.length(), null);
            items.add(item);
        }
        RepostSheet.show(requireActivity(), items, null);
    }

    private void snack(String msg, boolean withView) {
        if (getView() == null) return;
        Snackbar bar = Snackbar.make(getView(), msg, Snackbar.LENGTH_LONG);
        View nav = requireActivity().findViewById(R.id.home_navigation);
        if (nav != null) bar.setAnchorView(nav);
        if (withView) bar.setAction(R.string.view, x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openTab(MainActivity.TAB_KEPT);
        });
        bar.show();
    }

    // ------------------------------------------------------------------ session

    /** The chosen video, its clips and the running job. Survives rotation, theme and language changes. */
    public static final class Session extends ViewModel {
        final MutableLiveData<Integer> content = new MutableLiveData<>(0);
        final MutableLiveData<Integer> status = new MutableLiveData<>(0);

        Uri source;
        String sourceName;
        long durationMs;
        List<Bitmap> frames = new ArrayList<>();
        Bitmap hero;

        ClipMaker.Handle running;
        boolean saving;
        int step, steps;
        float fraction;

        // Waiting for the screen to pick them up.
        List<File> ready;
        Then then;
        int message;
        Object[] messageArgs;
        boolean messageHasView;

        private List<File> madeClips;
        private long madeClipMs;
        private boolean madeNumbered;
        private int chooseToken;

        private Application app;

        void attach(Application application) {
            if (app != null) return;
            app = application;
            ClipMaker.cleanTemp(application);
            status.observeForever(awake);
        }

        private boolean protectedByService;
        /** Every change of the job goes through {@code status}, so follow it from there. */
        private final Observer<Integer> awake = v -> holdAwake(running != null || saving);

        private void holdAwake(boolean on) {
            if (on == protectedByService) return;
            protectedByService = on;
            if (on) CutService.begin(app, R.string.working_cutting);
            else CutService.end(app);
        }

        @Override
        protected void onCleared() {
            status.removeObserver(awake);
            if (running != null) running.cancel();
            if (app != null) holdAwake(false);
        }

        private static void bump(MutableLiveData<Integer> data) {
            Integer v = data.getValue();
            data.setValue(v == null ? 0 : v + 1);
        }

        private void post(int msg, boolean withView, Object... args) {
            message = msg;
            messageArgs = args;
            messageHasView = withView;
            bump(status);
        }

        void choose(final Uri uri, final boolean restoring) {
            final int token = ++chooseToken;
            Bg.load(() -> {
                String n = displayName(app, uri);
                long d = VideoClipper.durationOf(app, uri);
                return new Object[]{n, d};
            }, r -> {
                if (token != chooseToken || r == null) return;
                long d = (Long) r[1];
                if (d <= 0) {
                    if (!restoring) post(R.string.studio_failed, false);
                    return;
                }
                source = uri;
                sourceName = (String) r[0];
                durationMs = d;
                madeClips = null;
                frames = new ArrayList<>();
                hero = null;
                bump(content);
                loadFrames(token);
            });
        }

        private void loadFrames(final int token) {
            final Uri uri = source;
            final long dur = durationMs;
            Bg.load(() -> {
                List<Bitmap> out = new ArrayList<>();
                MediaMetadataRetriever r = new MediaMetadataRetriever();
                try {
                    r.setDataSource(app, uri);
                    for (int i = 0; i < STRIP_TILES; i++) {
                        long at = (long) ((i + 0.5f) / STRIP_TILES * dur) * 1000L;
                        Bitmap b = VideoClipper.frameAt(r, at, 240);
                        out.add(b);
                    }
                    out.add(VideoClipper.frameAt(r, dur / 2 * 1000L, 960));
                } catch (Exception ignored) {
                } finally {
                    try {
                        r.release();
                    } catch (Exception ignored) {
                    }
                }
                return out;
            }, out -> {
                if (token != chooseToken || out == null) return;
                hero = out.size() > STRIP_TILES ? out.remove(out.size() - 1) : null;
                frames = out;
                bump(content);
            });
        }

        void make(final Then next, final long clipMs, final boolean numbered) {
            then = next;
            if (madeClips != null && madeClipMs == clipMs && madeNumbered == numbered && allExist(madeClips)) {
                deliver(madeClips);
                return;
            }
            madeClips = null;
            step = 0;
            steps = ClipMaker.clipCount(durationMs, clipMs);
            fraction = 0f;
            final boolean[] ended = {false};
            ClipMaker.Handle handle = ClipMaker.start(app, source, durationMs, clipMs, numbered, new ClipMaker.Listener() {
                @Override
                public void onProgress(int i, int n, float f) {
                    step = i;
                    steps = n;
                    fraction = Math.max(0f, Math.min(1f, f));
                    bump(status);
                }

                @Override
                public void onDone(List<File> clips) {
                    ended[0] = true;
                    running = null;
                    madeClips = clips;
                    madeClipMs = clipMs;
                    madeNumbered = numbered;
                    deliver(clips);
                }

                @Override
                public void onError(Exception error) {
                    ended[0] = true;
                    running = null;
                    post(error instanceof ClipMaker.NoSpaceException ? R.string.studio_no_space : R.string.studio_failed, false);
                }
            });
            // It can fail before start() returns.
            if (!ended[0]) running = handle;
            bump(status);
        }

        /** Saving needs no screen, so it happens at once; posting waits for one. */
        private void deliver(List<File> clips) {
            if (then == Then.SAVE) {
                save(clips);
            } else {
                ready = clips;
                bump(status);
            }
        }

        void cancel() {
            if (running == null) return;
            running.cancel();
            running = null;
            bump(status);
        }

        void save(final List<File> clips) {
            if (saving) return;
            final long clipMs = madeClipMs;
            final long dur = durationMs;
            final String base = sourceName + "|" + dur + "|" + clipMs + "|" + madeNumbered;
            saving = true;
            step = 0;
            steps = clips.size();
            fraction = 0f;
            bump(status);
            Bg.load(() -> {
                int[] result = new int[3]; // newly saved, already in Kept, failed for lack of space
                for (int i = 0; i < clips.size(); i++) {
                    final int at = i;
                    Bg.post(() -> {
                        if (!saving) return;
                        step = at;
                        bump(status);
                    });
                    File f = clips.get(i);
                    long len = Math.min(clipMs, dur - i * clipMs);
                    long id = KeepManager.keepFile(app, f, "Lumen_" + System.currentTimeMillis() + "_" + (i + 1) + "of" + clips.size() + ".mp4", len, base + "|" + i);
                    if (id > 0) result[0]++;
                    else if (id == -2) result[1]++;
                    else if (!KeepManager.hasRoomFor(app, f.length())) result[2]++;
                }
                return result;
            }, result -> {
                saving = false;
                int done = result == null ? 0 : result[0] + result[1];
                if (done == 0) {
                    post(result != null && result[2] > 0 ? R.string.studio_no_space : R.string.keep_failed, false);
                } else if (done < clips.size()) {
                    post(R.string.studio_save_partial, true, done, clips.size());
                } else if (result[0] == 0) {
                    post(R.string.studio_already_saved, true);
                } else {
                    post(R.string.studio_saved, true, done);
                }
            });
        }

        private static String displayName(Context c, Uri uri) {
            try (Cursor cur = c.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cur != null && cur.moveToFirst()) {
                    String n = cur.getString(0);
                    if (n != null) return n;
                }
            } catch (Exception ignored) {
            }
            return "video.mp4";
        }

        private static boolean allExist(List<File> files) {
            for (File f : files) if (!f.exists() || f.length() == 0) return false;
            return !files.isEmpty();
        }
    }
}

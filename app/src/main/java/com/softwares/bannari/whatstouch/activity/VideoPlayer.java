package com.softwares.bannari.whatstouch.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
import com.softwares.bannari.whatstouch.R;

public class VideoPlayer extends LocalizationActivity {

    private ExoPlayer player;
    private PlayerView playerView;
    private ProgressBar progressBar;
    private String videoLink;
    private long resumePosition = 0;
    private boolean playWhenReady = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_player);

        // Draw behind the system bars; keep controls clear of them via insets.
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);

        Intent intent = getIntent();
        videoLink = intent.getStringExtra("link");
        if (videoLink == null) {
            finish();
            return;
        }
        if (savedInstanceState != null) {
            resumePosition = savedInstanceState.getLong("pos", 0);
            playWhenReady = savedInstanceState.getBoolean("play", true);
        }

        playerView = findViewById(R.id.player_view);
        progressBar = findViewById(R.id.progressBar_video_play);
        progressBar.setVisibility(View.VISIBLE);

        final View root = findViewById(R.id.video_root);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                playerView.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
            ViewCompat.requestApplyInsets(root);
        }
    }

    private void initializePlayer() {
        if (player != null || videoLink == null) return;
        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(VideoPlayer.this, R.string.file_selection_error_msg, Toast.LENGTH_LONG).show();
            }
        });
        player.setMediaItem(MediaItem.fromUri(videoLink));
        player.seekTo(resumePosition);
        player.setPlayWhenReady(playWhenReady);
        player.prepare();
    }

    private void releasePlayer() {
        if (player == null) return;
        resumePosition = player.getCurrentPosition();
        playWhenReady = player.getPlayWhenReady();
        playerView.setPlayer(null);
        player.release();
        player = null;
    }

    @Override
    protected void onStart() {
        super.onStart();
        initializePlayer();
    }

    @Override
    protected void onStop() {
        releasePlayer();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (player != null) {
            outState.putLong("pos", player.getCurrentPosition());
            outState.putBoolean("play", player.getPlayWhenReady());
        } else {
            outState.putLong("pos", resumePosition);
            outState.putBoolean("play", playWhenReady);
        }
    }
}

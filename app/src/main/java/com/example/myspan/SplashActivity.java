package com.example.myspan;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.media3.common.util.UnstableApi;

@UnstableApi
public class SplashActivity extends AppCompatActivity {

    private ExoPlayer player;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_splash);

        PlayerView playerView = findViewById(R.id.playerView);
        playerView.setUseController(false);
        playerView.setClickable(false);
        playerView.setFocusable(false);

        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);
        playerView.setResizeMode(
                androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM);

        Uri uri =
                Uri.parse("android.resource://"
                        + getPackageName()
                        + "/"
                        + R.raw.myspan_splash);

        MediaItem mediaItem = MediaItem.fromUri(uri);

        player.setMediaItem(mediaItem);
        player.prepare();
        player.play();

        player.addListener(new androidx.media3.common.Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int state) {

                if (state ==
                        androidx.media3.common.Player.STATE_ENDED) {

                    checkSetupStatus();
                }
            }
        });
    }

    private void checkSetupStatus() {
        SharedPreferences preferences = getSharedPreferences("MySpanPrefs", MODE_PRIVATE);
        boolean isSetupCompleted = preferences.getBoolean("isSetupCompleted", false);
        boolean appLockEnabled = preferences.getBoolean("appLockEnabled", false);

        if (isSetupCompleted) {
            if (appLockEnabled) {
                startActivity(new Intent(SplashActivity.this, AppLockActivity.class));
            } else {
                startActivity(new Intent(SplashActivity.this, DashboardActivity.class));
            }
        } else {
            startActivity(new Intent(SplashActivity.this, InitialSetupActivity.class));
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (player != null) {
            player.release();
        }
    }
}
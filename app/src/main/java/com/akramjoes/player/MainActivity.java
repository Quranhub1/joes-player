package com.akramjoes.player;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.MediaController;

import java.util.ArrayList;
import java.util.Locale;

/**
 * First runnable JOES PLAYER application shell.
 *
 * This initial implementation deliberately uses platform APIs so the app can
 * retain a low minimum SDK. A richer codec backend will be selected behind
 * the playback layer after legacy-device and licensing validation.
 */
public class MainActivity extends Activity {
    private static final int REQUEST_MEDIA_PERMISSION = 410;
    private static final int COLOR_BG = Color.rgb(8, 11, 10);
    private static final int COLOR_SURFACE = Color.rgb(17, 24, 21);
    private static final int COLOR_GREEN = Color.rgb(8, 122, 69);
    private static final int COLOR_BRIGHT = Color.rgb(19, 200, 121);
    private static final int COLOR_TEXT = Color.rgb(243, 247, 244);
    private static final int COLOR_MUTED = Color.rgb(155, 170, 161);

    private LinearLayout root;
    private LinearLayout content;
    private MediaPlayer audioPlayer;
    private VideoView videoView;
    private boolean videoFullscreen = false;
    private MediaItem fullscreenVideoItem;
    private int fullscreenVideoPosition = 0;
    private TextView nowPlaying;
    private Button playPauseButton;
    private SeekBar audioSeekBar;
    private TextView playbackTime;
    private final Handler progressHandler = new Handler();
    private int currentAudioIndex = -1;
    private final Runnable progressUpdater = new Runnable() {
        @Override public void run() {
            if (audioPlayer != null && audioSeekBar != null) {
                try {
                    if (!audioSeekBar.isPressed()) audioSeekBar.setProgress(audioPlayer.getCurrentPosition());
                    if (playbackTime != null) {
                        playbackTime.setText(formatTime(audioPlayer.getCurrentPosition())
                                + " / " + formatTime(audioPlayer.getDuration()));
                    }
                    if (audioPlayer.isPlaying()) progressHandler.postDelayed(this, 500);
                } catch (IllegalStateException ignored) { }
            }
        }
    };
    private String activeTab = "video";
    private ArrayList<MediaItem> visibleItems = new ArrayList<MediaItem>();

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (Build.VERSION.SDK_INT >= 21) getWindow().setStatusBarColor(COLOR_BG);
        getWindow().setBackgroundDrawableResource(android.R.color.black);
        buildShell();
        if (hasMediaPermission(activeTab)) {
            showLibrary("video");
        } else {
            showPermissionState();
            requestMediaPermissionIfNeeded();
        }
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(22), dp(20), dp(16));
        header.setBackgroundColor(COLOR_BG);

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.joes_player_logo);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(54), dp(54));
        logoParams.rightMargin = dp(12);
        brandRow.addView(logo, logoParams);

        LinearLayout brandText = new LinearLayout(this);
        brandText.setOrientation(LinearLayout.VERTICAL);
        TextView brand = text("JOES PLAYER", 25, COLOR_TEXT, true);
        brandText.addView(brand);
        TextView byline = text("BY AKRAM JOES TECHNOLOGIES", 10, COLOR_BRIGHT, true);
        brandText.addView(byline);
        brandRow.addView(brandText);
        header.addView(brandRow);

        TextView tagline = text("YOUR MEDIA. YOUR WAY.", 11, COLOR_MUTED, false);
        LinearLayout.LayoutParams tagParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tagParams.topMargin = dp(10);
        header.addView(tagline, tagParams);
        root.addView(header);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setPadding(dp(16), 0, dp(16), dp(12));
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.addView(tabButton("VIDEOS", "video"), new LinearLayout.LayoutParams(0, dp(46), 1));
        LinearLayout.LayoutParams musicParams = new LinearLayout.LayoutParams(0, dp(46), 1);
        musicParams.leftMargin = dp(8);
        tabs.addView(tabButton("MUSIC", "audio"), musicParams);
        root.addView(tabs);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);
    }

    private Button tabButton(String label, final String tab) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(COLOR_TEXT);
        button.setTextSize(13);
        button.setAllCaps(true);
        button.setBackgroundColor(tab.equals(activeTab) ? COLOR_GREEN : COLOR_SURFACE);
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                stopCurrentPlayback();
                activeTab = tab;
                showLibrary(tab);
            }
        });
        return button;
    }

    private void showPermissionState() {
        content.removeAllViews();
        addSectionTitle("MEDIA LIBRARY");
        addBody("Allow media access so JOES PLAYER can find the music and videos stored on this device.");
        Button retry = actionButton("ALLOW MEDIA ACCESS");
        retry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                requestMediaPermissionIfNeeded();
            }
        });
        content.addView(retry, fullWidthParams(dp(52)));
    }

    private void showLibrary(String type) {
        activeTab = type;
        content.removeAllViews();
        addSectionTitle(type.equals("video") ? "YOUR VIDEOS" : "YOUR MUSIC");
        addBody(type.equals("video")
                ? "Browse video files available to this device."
                : "Browse your locally stored music.");

        if (!hasMediaPermission(type)) {
            showPermissionState();
            return;
        }

        visibleItems = queryMedia(type);
        if (visibleItems.size() == 0) {
            TextView empty = text("Nothing found yet. Add media to your device and refresh.", 14, COLOR_MUTED, false);
            empty.setPadding(0, dp(24), 0, dp(24));
            content.addView(empty);
            Button refresh = actionButton("REFRESH LIBRARY");
            refresh.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { showLibrary(activeTab); }
            });
            content.addView(refresh, fullWidthParams(dp(48)));
            return;
        }

        TextView count = text(visibleItems.size() + (type.equals("video") ? " VIDEO FILES" : " AUDIO FILES"),
                11, COLOR_BRIGHT, true);
        count.setPadding(0, dp(8), 0, dp(12));
        content.addView(count);

        for (final MediaItem item : visibleItems) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            card.setBackgroundColor(COLOR_SURFACE);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(9);
            content.addView(card, cardParams);

            TextView title = text(item.title, 15, COLOR_TEXT, true);
            card.addView(title);
            String detail = item.detail.length() == 0 ? item.displayName : item.detail;
            TextView subtitle = text(detail, 12, COLOR_MUTED, false);
            LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            subParams.topMargin = dp(4);
            card.addView(subtitle, subParams);

            Button play = actionButton(type.equals("video") ? "PLAY VIDEO" : "PLAY AUDIO");
            LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
            playParams.topMargin = dp(10);
            card.addView(play, playParams);
            play.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { playItem(item); }
            });
        }
    }

    private ArrayList<MediaItem> queryMedia(String type) {
        ArrayList<MediaItem> result = new ArrayList<MediaItem>();
        boolean audio = "audio".equals(type);
        Uri collection = audio ? MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                : MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        String[] projection = new String[] {
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.TITLE,
                MediaStore.MediaColumns.DISPLAY_NAME,
                audio ? MediaStore.Audio.Media.ARTIST : MediaStore.Video.Media.DURATION
        };
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(collection, projection, null, null,
                    MediaStore.MediaColumns.TITLE + " COLLATE NOCASE ASC");
            if (cursor != null) {
                int idColumn = cursor.getColumnIndex(MediaStore.MediaColumns._ID);
                int titleColumn = cursor.getColumnIndex(MediaStore.MediaColumns.TITLE);
                int nameColumn = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME);
                int detailColumn = cursor.getColumnIndex(projection[3]);
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idColumn);
                    String title = cursor.isNull(titleColumn) ? "" : cursor.getString(titleColumn);
                    String name = cursor.isNull(nameColumn) ? "" : cursor.getString(nameColumn);
                    String detail = cursor.isNull(detailColumn) ? "" : cursor.getString(detailColumn);
                    if (title.length() == 0) title = name;
                    Uri itemUri = ContentUris.withAppendedId(collection, id);
                    result.add(new MediaItem(itemUri, title, name, detail, audio));
                }
            }
        } catch (Exception ignored) {
            // A device-specific MediaStore provider should not crash the library.
        } finally {
            if (cursor != null) cursor.close();
        }
        return result;
    }

    private void playItem(MediaItem item) {
        stopCurrentPlayback();
        if (item.audio) {
            currentAudioIndex = visibleItems.indexOf(item);
            showAudioPlayer(item);
        } else {
            showVideoPlayer(item);
        }
    }

    private void showAudioPlayer(final MediaItem item) {
        content.removeAllViews();
        addSectionTitle("NOW PLAYING");
        nowPlaying = text(item.title, 21, COLOR_TEXT, true);
        content.addView(nowPlaying);
        addBody(item.detail.length() == 0 ? item.displayName : item.detail);

        audioSeekBar = new SeekBar(this);
        audioSeekBar.setMax(1);
        LinearLayout.LayoutParams seekParams = fullWidthParams(dp(42));
        seekParams.topMargin = dp(18);
        content.addView(audioSeekBar, seekParams);
        playbackTime = text("00:00 / 00:00", 11, COLOR_MUTED, false);
        content.addView(playbackTime);

        LinearLayout transport = new LinearLayout(this);
        transport.setGravity(Gravity.CENTER);
        transport.setOrientation(LinearLayout.HORIZONTAL);
        Button previous = actionButton("PREVIOUS");
        Button next = actionButton("NEXT");
        playPauseButton = actionButton("LOADING…");
        LinearLayout.LayoutParams transportParams = new LinearLayout.LayoutParams(0, dp(50), 1);
        transport.addView(previous, transportParams);
        LinearLayout.LayoutParams centerParams = new LinearLayout.LayoutParams(0, dp(50), 1);
        centerParams.leftMargin = dp(6);
        centerParams.rightMargin = dp(6);
        transport.addView(playPauseButton, centerParams);
        transport.addView(next, transportParams);
        LinearLayout.LayoutParams transportLayout = fullWidthParams(dp(50));
        transportLayout.topMargin = dp(12);
        content.addView(transport, transportLayout);
        playPauseButton.setEnabled(false);
        previous.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { playAdjacentAudio(-1); }
        });
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { playAdjacentAudio(1); }
        });
        audioSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && playbackTime != null && audioPlayer != null) {
                    playbackTime.setText(formatTime(progress) + " / " + formatTime(audioPlayer.getDuration()));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                if (audioPlayer != null) {
                    try { audioPlayer.seekTo(seekBar.getProgress()); } catch (IllegalStateException ignored) { }
                }
            }
        });

        try {
            audioPlayer = new MediaPlayer();
            audioPlayer.setDataSource(this, item.uri);
            audioPlayer.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer player) {
                    audioSeekBar.setMax(Math.max(1, player.getDuration()));
                    playbackTime.setText(formatTime(0) + " / " + formatTime(player.getDuration()));
                    player.start();
                    playPauseButton.setText("PAUSE");
                    playPauseButton.setEnabled(true);
                    playPauseButton.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View view) {
                            if (audioPlayer != null && audioPlayer.isPlaying()) {
                                audioPlayer.pause();
                                playPauseButton.setText("RESUME");
                            } else if (audioPlayer != null) {
                                try {
                                    if (audioPlayer.getCurrentPosition() >= audioPlayer.getDuration()) {
                                        audioPlayer.seekTo(0);
                                    }
                                    audioPlayer.start();
                                    playPauseButton.setText("PAUSE");
                                    progressHandler.post(progressUpdater);
                                } catch (IllegalStateException ignored) { }
                            }
                        }
                    });
                    progressHandler.post(progressUpdater);
                }
            });
            audioPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer player) {
                    progressHandler.removeCallbacks(progressUpdater);
                    if (playPauseButton != null) playPauseButton.setText("PLAY AGAIN");
                    playAdjacentAudio(1);
                }
            });
            audioPlayer.prepareAsync();
        } catch (Exception error) {
            addBody("This device could not open this audio file. Try another file or format.");
            stopCurrentPlayback();
        }

        Button back = actionButton("BACK TO MUSIC");
        LinearLayout.LayoutParams params = fullWidthParams(dp(48));
        params.topMargin = dp(12);
        content.addView(back, params);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { stopCurrentPlayback(); showLibrary("audio"); }
        });
    }

    private void playAdjacentAudio(int offset) {
        int nextIndex = currentAudioIndex + offset;
        if (nextIndex < 0 || nextIndex >= visibleItems.size()) return;
        MediaItem nextItem = visibleItems.get(nextIndex);
        if (!nextItem.audio) return;
        currentAudioIndex = nextIndex;
        stopCurrentPlayback();
        showAudioPlayer(nextItem);
    }

    private String formatTime(int milliseconds) {
        int totalSeconds = Math.max(0, milliseconds / 1000);
        return String.format(Locale.getDefault(), "%02d:%02d",
                totalSeconds / 60, totalSeconds % 60);
    }

    private void showVideoPlayer(final MediaItem item) {
        content.removeAllViews();
        addSectionTitle("VIDEO PLAYER");
        TextView title = text(item.title, 17, COLOR_TEXT, true);
        content.addView(title);

        videoView = new VideoView(this);
        videoView.setBackgroundColor(Color.BLACK);
        LinearLayout.LayoutParams videoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(230));
        videoParams.topMargin = dp(12);
        content.addView(videoView, videoParams);
        MediaController controller = new MediaController(this);
        controller.setAnchorView(videoView);
        videoView.setMediaController(controller);
        videoView.setVideoURI(item.uri);
        videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override public void onPrepared(MediaPlayer player) {
                if (fullscreenVideoPosition > 0) {
                    videoView.seekTo(fullscreenVideoPosition);
                    fullscreenVideoPosition = 0;
                }
                videoView.start();
            }
        });
        videoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override public boolean onError(MediaPlayer player, int what, int extra) {
                addBody("Playback failed on this device. The file may use a codec this device cannot decode.");
                return true;
            }
        });
        Button fullscreen = actionButton("FULL SCREEN");
        LinearLayout.LayoutParams fullscreenParams = fullWidthParams(dp(46));
        fullscreenParams.topMargin = dp(8);
        content.addView(fullscreen, fullscreenParams);
        fullscreen.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { enterVideoFullscreen(item); }
        });

        Button back = actionButton("BACK TO VIDEOS");
        LinearLayout.LayoutParams params = fullWidthParams(dp(48));
        params.topMargin = dp(14);
        content.addView(back, params);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { stopCurrentPlayback(); showLibrary("video"); }
        });
    }

    private void enterVideoFullscreen(MediaItem item) {
        if (videoView == null) return;
        fullscreenVideoItem = item;
        fullscreenVideoPosition = videoView.getCurrentPosition();
        android.view.ViewParent parent = videoView.getParent();
        if (parent instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) parent).removeView(videoView);
        }
        videoFullscreen = true;
        videoView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        setContentView(videoView);
    }

    @Override
    public void onBackPressed() {
        if (videoFullscreen && fullscreenVideoItem != null) {
            MediaItem item = fullscreenVideoItem;
            if (videoView != null) {
                fullscreenVideoPosition = videoView.getCurrentPosition();
                videoView.stopPlayback();
                videoView = null;
            }
            videoFullscreen = false;
            setContentView(root);
            showVideoPlayer(item);
            return;
        }
        super.onBackPressed();
    }

    private void addSectionTitle(String value) {
        TextView view = text(value, 12, COLOR_BRIGHT, true);
        view.setPadding(0, dp(8), 0, dp(10));
        content.addView(view);
    }

    private void addBody(String value) {
        TextView view = text(value, 13, COLOR_MUTED, false);
        view.setPadding(0, 0, 0, dp(16));
        content.addView(view);
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private Button actionButton(String value) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextColor(COLOR_TEXT);
        button.setTextSize(12);
        button.setAllCaps(true);
        button.setBackgroundColor(COLOR_GREEN);
        return button;
    }

    private LinearLayout.LayoutParams fullWidthParams(int height) {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, height);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private boolean hasMediaPermission(String type) {
        if (Build.VERSION.SDK_INT >= 33) {
            String permission = "audio".equals(type)
                    ? Manifest.permission.READ_MEDIA_AUDIO
                    : Manifest.permission.READ_MEDIA_VIDEO;
            return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
        }
        if (Build.VERSION.SDK_INT >= 23) {
            return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
        String permission = Build.VERSION.SDK_INT >= 16
                ? Manifest.permission.READ_EXTERNAL_STORAGE
                : Manifest.permission.WRITE_EXTERNAL_STORAGE;
        return checkCallingOrSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestMediaPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            String permission = "audio".equals(activeTab)
                    ? Manifest.permission.READ_MEDIA_AUDIO
                    : Manifest.permission.READ_MEDIA_VIDEO;
            requestPermissions(new String[] { permission }, REQUEST_MEDIA_PERMISSION);
        } else if (Build.VERSION.SDK_INT >= 23) {
            requestPermissions(new String[] {
                    Manifest.permission.READ_EXTERNAL_STORAGE
            }, REQUEST_MEDIA_PERMISSION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_MEDIA_PERMISSION) {
            if (hasMediaPermission(activeTab)) {
                showLibrary(activeTab);
            } else {
                showPermissionState();
            }
        }
    }

    private void stopCurrentPlayback() {
        progressHandler.removeCallbacks(progressUpdater);
        if (audioPlayer != null) {
            try { audioPlayer.stop(); } catch (Exception ignored) { }
            audioPlayer.release();
            audioPlayer = null;
        }
        if (videoView != null) {
            try { videoView.stopPlayback(); } catch (Exception ignored) { }
            videoView = null;
        }
    }

    @Override
    protected void onDestroy() {
        progressHandler.removeCallbacks(progressUpdater);
        stopCurrentPlayback();
        super.onDestroy();
    }

    private static class MediaItem {
        final Uri uri;
        final String title;
        final String displayName;
        final String detail;
        final boolean audio;

        MediaItem(Uri uri, String title, String displayName, String detail, boolean audio) {
            this.uri = uri;
            this.title = title;
            this.displayName = displayName;
            this.detail = detail;
            this.audio = audio;
        }
    }
}

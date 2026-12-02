package edu.kean.fitnessapp.ui.plan;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Chronometer;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;

import java.util.List;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.MusicRepository;
import edu.kean.fitnessapp.model.MusicTrack;

public class MusicActivity extends AppCompatActivity {
    private WorkoutPlayback playback;
    private TextView status;
    private Chronometer workoutTimer;
    private AppPreferences preferences;
    private List<MusicTrack> tracks;
    private MaterialButton[] trackButtons;
    private TextView[] trackBadges;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_music);

        preferences = new AppPreferences(this);
        tracks = MusicRepository.getTracks();
        playback = new ViewModelProvider(this).get(WorkoutPlayback.class);
        status = findViewById(R.id.music_status);
        workoutTimer = findViewById(R.id.music_workout_timer);

        MaterialButton focusButton = findViewById(R.id.play_focus_button);
        MaterialButton energyButton = findViewById(R.id.play_energy_button);
        MaterialButton powerButton = findViewById(R.id.play_power_button);
        trackButtons = new MaterialButton[]{focusButton, energyButton, powerButton};
        trackBadges = new TextView[]{
                findViewById(R.id.music_focus_badge),
                findViewById(R.id.music_energy_badge),
                findViewById(R.id.music_power_badge)
        };

        focusButton.setOnClickListener(v -> toggleTrack(tracks.get(0)));
        energyButton.setOnClickListener(v -> toggleTrack(tracks.get(1)));
        powerButton.setOnClickListener(v -> toggleTrack(tracks.get(2)));
        findViewById(R.id.stop_music_button).setOnClickListener(v -> stopPlayback());
        findViewById(R.id.music_back_button).setOnClickListener(v -> finish());
    }

    @Override
    protected void onStart() {
        super.onStart();
        playback.onError = this::showPlaybackError;
        renderPlayback();
    }

    private void toggleTrack(MusicTrack track) {
        try {
            if (track.getId().equals(playback.trackId)) {
                if (playback.isPlaying()) {
                    playback.player.pause();
                    playback.pauseTimer();
                } else {
                    playback.player.start();
                    playback.startTimer();
                }
            } else {
                playback.playTrack(MediaPlayer.create(getApplicationContext(), track.getRawResourceId()),
                        track.getId());
                preferences.saveSelectedMusic(track.getId(), track.getTitle());
            }
        } catch (IllegalStateException error) {
            playback.releasePlayback();
            showPlaybackError();
            return;
        }
        renderPlayback();
    }

    private void stopPlayback() {
        playback.releasePlayback();
        playback.workoutEnded = true;
        renderPlayback();
    }

    private void showPlaybackError() {
        Toast.makeText(this, R.string.music_unavailable, Toast.LENGTH_SHORT).show();
        renderPlayback();
    }

    private void renderPlayback() {
        refreshBadges();
        String title = preferences.getSelectedMusicTitle();
        if (playback.trackId != null) {
            status.setText(getString(playback.isPlaying() ? R.string.now_playing_format
                    : R.string.music_paused_status, title));
        } else if (title.isEmpty()) {
            status.setText(R.string.music_stopped);
        } else {
            status.setText(getString(
                    playback.workoutStarted || playback.workoutEnded
                            ? R.string.music_selected_stopped_status : R.string.music_selected_status,
                    title
            ));
        }

        workoutTimer.stop();
        workoutTimer.setVisibility(playback.workoutStarted ? View.VISIBLE : View.GONE);
        workoutTimer.setBase(playback.timerBase());
        if (playback.isPlaying()) workoutTimer.start();
    }

    private void refreshBadges() {
        String selectedId = preferences.getSelectedMusicId();
        String activeIntensity = preferences.hasActivePlan() ? preferences.getIntensity() : "";
        for (int i = 0; i < tracks.size(); i++) {
            MusicTrack track = tracks.get(i);
            boolean selected = track.getId().equals(selectedId);
            boolean recommended = track.getRecommendedIntensity().equals(activeIntensity);
            TextView badge = trackBadges[i];
            if (selected && recommended) {
                badge.setText(R.string.music_selected_recommended_badge);
                badge.setVisibility(View.VISIBLE);
            } else if (selected) {
                badge.setText(R.string.music_selected_badge);
                badge.setVisibility(View.VISIBLE);
            } else if (recommended) {
                badge.setText(R.string.music_recommended_badge);
                badge.setVisibility(View.VISIBLE);
            } else {
                badge.setVisibility(View.GONE);
            }
            boolean playing = track.getId().equals(playback.trackId) && playback.isPlaying();
            trackButtons[i].setText(playing ? R.string.pause : R.string.play);
        }
    }

    @Override
    protected void onStop() {
        playback.onError = null;
        workoutTimer.stop();
        if (!isChangingConfigurations()) playback.releasePlayback();
        super.onStop();
    }

    /** Retains the player and elapsed workout time when the activity is recreated. */
    public static final class WorkoutPlayback extends ViewModel {
        private MediaPlayer player;
        private String trackId;
        private Runnable onError;
        private long accumulatedMillis;
        private long segmentStartedAt = -1L;
        private boolean workoutStarted;
        private boolean workoutEnded;

        private boolean isPlaying() {
            return segmentStartedAt >= 0;
        }

        private void playTrack(@Nullable MediaPlayer nextPlayer, String nextTrackId) {
            releasePlayback();
            if (nextPlayer == null) throw new IllegalStateException("Could not load workout music");

            player = nextPlayer;
            trackId = nextTrackId;
            player.setOnErrorListener((failedPlayer, what, extra) -> {
                if (failedPlayer == player) {
                    releasePlayback();
                    if (onError != null) onError.run();
                }
                return true;
            });
            player.setLooping(true);
            player.start();
            startTimer();
        }

        private void startTimer() {
            if (workoutEnded) {
                accumulatedMillis = 0;
                workoutEnded = false;
            }
            workoutStarted = true;
            segmentStartedAt = SystemClock.elapsedRealtime();
        }

        private void pauseTimer() {
            if (isPlaying()) {
                accumulatedMillis += SystemClock.elapsedRealtime() - segmentStartedAt;
                segmentStartedAt = -1L;
            }
        }

        private long timerBase() {
            long referenceTime = isPlaying() ? segmentStartedAt : SystemClock.elapsedRealtime();
            return referenceTime - accumulatedMillis;
        }

        private void releasePlayback() {
            pauseTimer();
            if (player != null) {
                player.release();
                player = null;
            }
            trackId = null;
        }

        @Override
        protected void onCleared() {
            releasePlayback();
        }
    }
}

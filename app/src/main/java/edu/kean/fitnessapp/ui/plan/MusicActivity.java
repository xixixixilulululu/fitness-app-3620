package edu.kean.fitnessapp.ui.plan;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.Chronometer;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.List;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.MusicPlanPreferences;
import edu.kean.fitnessapp.data.MusicRepository;
import edu.kean.fitnessapp.model.MusicTrack;
import edu.kean.fitnessapp.model.TrainerVideo;

public class MusicActivity extends AppCompatActivity {
    private static final String EXTRA_TRACK_ID = "scheduled_music_track";

    private WorkoutPlayback playback;
    private TextView status;
    private TextView loggedToday;
    private Chronometer workoutTimer;
    private View finishWorkoutButton;
    private AppPreferences preferences;
    private MusicPlanPreferences musicPlan;
    private YouTubeMusicSection onlineMusic;
    private List<MusicTrack> tracks;
    private MaterialButton[] trackButtons;
    private MaterialButton[] addButtons;
    private TextView[] trackBadges;
    private String pendingTrackId;
    @Nullable private DatePickerDialog musicDateDialog;

    static Intent createIntent(Context context, String trackId) {
        return new Intent(context, MusicActivity.class).putExtra(EXTRA_TRACK_ID, trackId);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_music);

        preferences = new AppPreferences(this);
        musicPlan = new MusicPlanPreferences(this);
        tracks = MusicRepository.getTracks();
        playback = new ViewModelProvider(this).get(WorkoutPlayback.class);
        status = findViewById(R.id.music_status);
        loggedToday = findViewById(R.id.music_logged_today);
        workoutTimer = findViewById(R.id.music_workout_timer);
        finishWorkoutButton = findViewById(R.id.stop_music_button);
        onlineMusic = findViewById(R.id.youtube_music_section);
        onlineMusic.setOnPlay(this::playOnlineTrack);
        if (savedInstanceState == null) pendingTrackId = getIntent().getStringExtra(EXTRA_TRACK_ID);

        MaterialButton focusButton = findViewById(R.id.play_focus_button);
        MaterialButton energyButton = findViewById(R.id.play_energy_button);
        MaterialButton powerButton = findViewById(R.id.play_power_button);
        trackButtons = new MaterialButton[]{focusButton, energyButton, powerButton};
        addButtons = new MaterialButton[]{
                findViewById(R.id.add_focus_music),
                findViewById(R.id.add_energy_music),
                findViewById(R.id.add_power_music)
        };
        int[] dateButtons = {R.id.pick_focus_music_date, R.id.pick_energy_music_date,
                R.id.pick_power_music_date};
        trackBadges = new TextView[]{
                findViewById(R.id.music_focus_badge),
                findViewById(R.id.music_energy_badge),
                findViewById(R.id.music_power_badge)
        };

        focusButton.setOnClickListener(v -> toggleTrack(tracks.get(0)));
        energyButton.setOnClickListener(v -> toggleTrack(tracks.get(1)));
        powerButton.setOnClickListener(v -> toggleTrack(tracks.get(2)));
        for (int index = 0; index < tracks.size(); index++) {
            MusicTrack track = tracks.get(index);
            String id = track.getId();
            addButtons[index].setOnClickListener(v -> {
                musicPlan.addTrackForToday(id);
                refreshBadges();
            });
            View chooseDate = findViewById(dateButtons[index]);
            chooseDate.setContentDescription(getString(R.string.music_choose_date_description,
                    track.getTitle()));
            chooseDate.setOnClickListener(v -> showMusicDate(id));
        }
        finishWorkoutButton.setOnClickListener(v -> stopPlayback());
        findViewById(R.id.music_back_button).setOnClickListener(v -> finish());
    }

    private void showMusicDate(String trackId) {
        musicDateDialog = MusicPlanDatePicker.show(this, musicPlan, trackId, this::refreshBadges);
        musicDateDialog.setOnDismissListener(dialog -> musicDateDialog = null);
    }

    @Override
    protected void onDestroy() {
        if (musicDateDialog != null) musicDateDialog.dismiss();
        super.onDestroy();
    }

    @Override
    protected void onStart() {
        super.onStart();
        playback.onError = this::showPlaybackError;
        onlineMusic.refresh();
        renderPlayback();
        revealScheduledTrack();
    }

    private void revealScheduledTrack() {
        if (pendingTrackId == null) return;
        View target = onlineMusic.findTrackRow(pendingTrackId);
        if (target == null) {
            for (int index = 0; index < tracks.size(); index++) {
                if (tracks.get(index).getId().equals(pendingTrackId)) {
                    target = trackButtons[index];
                    break;
                }
            }
        }
        pendingTrackId = null;
        if (target == null) return;
        View track = target;
        track.post(() -> {
            Rect bounds = new Rect();
            track.getDrawingRect(bounds);
            track.requestRectangleOnScreen(bounds, true);
        });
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

    private void playOnlineTrack(TrainerVideo track) {
        if (!TrainerVideoMedia.open(this, track)) return;
        playback.releasePlayback();
        playback.trackId = track.getId();
        playback.external = true;
        playback.startTimer();
        preferences.saveSelectedMusic(track.getId(), track.getTitle());
        renderPlayback();
    }

    private void stopPlayback() {
        saveWorkout();
        renderPlayback();
    }

    private void saveWorkout() {
        playback.releasePlayback();
        if (playback.workoutStarted && !playback.workoutEnded && playback.accumulatedMillis > 0) {
            musicPlan.recordWorkout(playback.workoutDate, playback.accumulatedMillis);
        }
        playback.workoutEnded = true;
    }

    private void showPlaybackError() {
        Toast.makeText(this, R.string.music_unavailable, Toast.LENGTH_SHORT).show();
        renderPlayback();
    }

    private void renderPlayback() {
        refreshBadges();
        String title = preferences.getSelectedMusicTitle();
        if (playback.external) {
            status.setText(getString(R.string.music_youtube_workout_status, title));
        } else if (playback.trackId != null) {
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
        finishWorkoutButton.setVisibility(playback.workoutStarted && !playback.workoutEnded
                ? View.VISIBLE : View.GONE);
        workoutTimer.setBase(playback.timerBase());
        if (playback.isPlaying()) workoutTimer.start();

        long totalMillis = musicPlan.getWorkoutMillis(Calendar.getInstance());
        loggedToday.setVisibility(totalMillis > 0 ? View.VISIBLE : View.GONE);
        loggedToday.setText(getString(R.string.music_logged_today,
                DateUtils.formatElapsedTime(totalMillis / 1000)));
    }

    private void refreshBadges() {
        String selectedId = preferences.getSelectedMusicId();
        String activeIntensity = preferences.hasActivePlan() ? preferences.getIntensity() : "";
        List<String> scheduled = musicPlan.getTrackIds(Calendar.getInstance());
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
            boolean added = scheduled.contains(track.getId());
            addButtons[i].setEnabled(!added);
            addButtons[i].setText(added ? R.string.music_added_today : R.string.music_add_today);
            addButtons[i].setContentDescription(getString(added
                    ? R.string.music_added_today_description : R.string.music_add_today_description,
                    track.getTitle()));
        }
    }

    @Override
    protected void onStop() {
        playback.onError = null;
        workoutTimer.stop();
        if (isFinishing()) saveWorkout();
        else if (!isChangingConfigurations() && !playback.external) playback.releasePlayback();
        super.onStop();
    }

    /** Retains the player and elapsed workout time when the activity is recreated. */
    public static final class WorkoutPlayback extends ViewModel {
        private MediaPlayer player;
        private String trackId;
        private boolean external;
        private Runnable onError;
        private long accumulatedMillis;
        private long segmentStartedAt = -1L;
        private boolean workoutStarted;
        private boolean workoutEnded;
        private Calendar workoutDate;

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
            if (!workoutStarted || workoutEnded) workoutDate = Calendar.getInstance();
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
            external = false;
        }

        @Override
        protected void onCleared() {
            releasePlayback();
        }
    }
}

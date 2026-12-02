package edu.kean.fitnessapp.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.SystemClock;
import android.widget.Chronometer;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.MusicRepository;
import edu.kean.fitnessapp.model.MusicTrack;
import edu.kean.fitnessapp.ui.plan.MusicActivity;

@RunWith(AndroidJUnit4.class)
public class MusicPlaybackInstrumentedTest {

    @Test
    public void everyBundledTrackIsLongFormAndPlayable() {
        Context context = ApplicationProvider.getApplicationContext();

        for (MusicTrack track : MusicRepository.getTracks()) {
            MediaPlayer player = MediaPlayer.create(context, track.getRawResourceId());
            assertNotNull("Could not load " + track.getTitle(), player);
            try {
                assertTrue(track.getTitle() + " is still a short placeholder", player.getDuration() > 60_000);
                player.start();
                assertTrue(track.getTitle() + " did not start playback", player.isPlaying());
                player.pause();
            } finally {
                player.release();
            }
        }
    }

    @Test
    public void workoutTimerPausesAndRetainsSessionAcrossTracksAndRecreation() {
        Context context = ApplicationProvider.getApplicationContext();
        AppPreferences preferences = new AppPreferences(context);
        String previousId = preferences.getSelectedMusicId();
        String previousTitle = preferences.getSelectedMusicTitle();

        try (ActivityScenario<MusicActivity> scenario = ActivityScenario.launch(MusicActivity.class)) {
            onView(withId(R.id.music_workout_timer))
                    .check(matches(withEffectiveVisibility(Visibility.GONE)));

            onView(withId(R.id.play_focus_button)).perform(scrollTo(), click());
            onView(withId(R.id.music_workout_timer)).check(matches(isDisplayed()));
            SystemClock.sleep(1_150L);
            assertTrue(SystemClock.elapsedRealtime() - readTimerBase(scenario) >= 1_000);

            onView(withId(R.id.play_focus_button)).perform(scrollTo(), click());
            onView(withId(R.id.music_status)).check(matches(withText("Paused: Deliberate Thought")));
            String pausedTime = readTimerText(scenario);
            SystemClock.sleep(1_150L);
            onView(withId(R.id.music_workout_timer)).check(matches(withText(pausedTime)));

            onView(withId(R.id.play_energy_button)).perform(scrollTo(), click());
            onView(withId(R.id.music_workout_timer)).check(matches(isDisplayed()));
            long resumedBase = readTimerBase(scenario);
            assertTrue(SystemClock.elapsedRealtime() - resumedBase >= 1_000);

            scenario.recreate();
            onView(withId(R.id.music_status)).check(matches(withText("Now playing: Brain Dance")));
            assertEquals(resumedBase, readTimerBase(scenario));

            onView(withId(R.id.stop_music_button)).perform(scrollTo(), click());
            onView(withId(R.id.music_workout_timer)).check(matches(isDisplayed()));
            onView(withId(R.id.music_status))
                    .check(matches(withText("Selected: Brain Dance • Playback stopped")));
        } finally {
            preferences.saveSelectedMusic(previousId, previousTitle);
        }
    }

    private long readTimerBase(ActivityScenario<MusicActivity> scenario) {
        AtomicLong base = new AtomicLong();
        scenario.onActivity(activity -> {
            Chronometer timer = activity.findViewById(R.id.music_workout_timer);
            base.set(timer.getBase());
        });
        return base.get();
    }

    private String readTimerText(ActivityScenario<MusicActivity> scenario) {
        AtomicReference<String> text = new AtomicReference<>();
        scenario.onActivity(activity -> {
            Chronometer timer = activity.findViewById(R.id.music_workout_timer);
            text.set(timer.getText().toString());
        });
        return text.get();
    }
}

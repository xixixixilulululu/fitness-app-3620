package edu.kean.fitnessapp.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.os.SystemClock;
import android.view.View;
import android.widget.Chronometer;
import android.widget.DatePicker;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.lifecycle.Lifecycle;
import androidx.test.platform.app.InstrumentationRegistry;

import org.hamcrest.Matcher;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.MusicPlanPreferences;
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
    public void importedMusicAndYouTubeWorkoutCanBeSaved() {
        Context context = ApplicationProvider.getApplicationContext();
        MusicPlanPreferences plan = new MusicPlanPreferences(context);
        SharedPreferences musicStore = context.getSharedPreferences("fitness_music_plan", Context.MODE_PRIVATE);
        AppPreferences preferences = new AppPreferences(context);
        String previousId = preferences.getSelectedMusicId();
        String previousTitle = preferences.getSelectedMusicTitle();
        musicStore.edit().clear().commit();

        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        IntentFilter youtube = new IntentFilter(Intent.ACTION_VIEW);
        youtube.addDataScheme("https");
        youtube.addDataAuthority("www.youtube.com", null);
        Instrumentation.ActivityMonitor monitor = instrumentation.addMonitor(youtube,
                new Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true);
        Calendar date = Calendar.getInstance();
        Calendar future = (Calendar) date.clone();
        future.add(Calendar.DAY_OF_MONTH, 3);

        try (ActivityScenario<MusicActivity> scenario = ActivityScenario.launch(MusicActivity.class)) {
            onView(withId(R.id.youtube_music_link)).check(matches(isDisplayed()));
            onView(withId(R.id.youtube_music_link)).perform(scrollTo(),
                    replaceText("https://music.youtube.com/watch?v=xOqGI7EDe6U"));
            onView(withId(R.id.youtube_music_import_button)).perform(scrollTo(), click());
            assertEquals("xOqGI7EDe6U", plan.getImportedTracks().get(0).getId());

            onView(withContentDescription(context.getString(
                    R.string.youtube_music_add_description, "Heroes Tonight"))).perform(scrollTo(), click());
            assertTrue(plan.getTrackIds(date).contains("3nQNiWdeH2Q"));
            onView(withContentDescription(context.getString(
                    R.string.music_choose_date_description, "Heroes Tonight"))).perform(scrollTo(), click());
            chooseDate(future);
            assertTrue(plan.getTrackIds(future).contains("3nQNiWdeH2Q"));

            onView(withId(R.id.pick_focus_music_date)).perform(scrollTo(), click());
            chooseDate(future);
            assertTrue(plan.getTrackIds(future).contains("focus"));
            assertTrue(!plan.getTrackIds(date).contains("focus"));

            onView(withContentDescription(context.getString(
                    R.string.youtube_music_play_description, "Heroes Tonight"))).perform(scrollTo(), click());
            assertEquals(1, monitor.getHits());

            long started = readTimerBase(scenario);
            scenario.moveToState(Lifecycle.State.CREATED);
            SystemClock.sleep(1100L);
            scenario.moveToState(Lifecycle.State.RESUMED);
            assertEquals(started, readTimerBase(scenario));
            onView(withId(R.id.stop_music_button)).perform(click());
            assertTrue(plan.getWorkoutMillis(date) >= 1000L);
        } finally {
            instrumentation.removeMonitor(monitor);
            preferences.saveSelectedMusic(previousId, previousTitle);
            musicStore.edit().clear().commit();
        }
    }

    private void chooseDate(Calendar date) {
        onView(isAssignableFrom(DatePicker.class)).perform(new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isAssignableFrom(DatePicker.class);
            }

            @Override
            public String getDescription() {
                return "select the workout date";
            }

            @Override
            public void perform(UiController controller, View view) {
                ((DatePicker) view).updateDate(date.get(Calendar.YEAR), date.get(Calendar.MONTH),
                        date.get(Calendar.DAY_OF_MONTH));
                controller.loopMainThreadUntilIdle();
            }
        });
        onView(withId(android.R.id.button1)).perform(click());
    }

    @Test
    public void workoutTimerPausesAndRetainsSessionAcrossTracksAndRecreation() {
        Context context = ApplicationProvider.getApplicationContext();
        AppPreferences preferences = new AppPreferences(context);
        String previousId = preferences.getSelectedMusicId();
        String previousTitle = preferences.getSelectedMusicTitle();
        MusicPlanPreferences musicPlan = new MusicPlanPreferences(context);
        Calendar workoutDate = Calendar.getInstance();
        long previousMillis = musicPlan.getWorkoutMillis(workoutDate);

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

            onView(withId(R.id.stop_music_button)).perform(click());
            onView(withId(R.id.music_workout_timer)).check(matches(isDisplayed()));
            onView(withId(R.id.music_status))
                    .check(matches(withText("Selected: Brain Dance • Playback stopped")));
            assertTrue(musicPlan.getWorkoutMillis(workoutDate) >= previousMillis + 1000L);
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

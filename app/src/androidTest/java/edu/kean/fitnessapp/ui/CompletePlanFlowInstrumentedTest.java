package edu.kean.fitnessapp.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.util.TreeIterables.breadthFirstViewTraversal;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.CheckBox;
import android.widget.DatePicker;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;

@RunWith(AndroidJUnit4.class)
public class CompletePlanFlowInstrumentedTest {
    private static final String PREFERENCE_FILE = "fitness_app_preferences";

    private Context context;
    private Activity launchedActivity;

    @Before
    public void clearStateBeforeTest() {
        context = ApplicationProvider.getApplicationContext();
        clearPreferences();
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        launchedActivity = InstrumentationRegistry.getInstrumentation().startActivitySync(intent);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }

    @After
    public void clearStateAfterTest() {
        if (launchedActivity != null) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(
                    () -> launchedActivity.finishAndRemoveTask()
            );
        }
        clearPreferences();
    }

    @Test
    public void calendarShowsEmptyDaysBeforePlanIsSaved() {
        onView(withId(R.id.nav_my_plan)).perform(click());
        onView(withId(R.id.my_plan_calendar_workout))
                .perform(scrollTo())
                .check(matches(withText(R.string.my_plan_calendar_no_workout)));
        onView(withId(R.id.my_plan_calendar_next)).perform(scrollTo(), click());
        onView(withId(R.id.my_plan_calendar_week))
                .check(matches(not(withText(R.string.my_plan_calendar_this_week))));
        onView(withId(R.id.my_plan_calendar_workout))
                .perform(scrollTo())
                .check(matches(withText(R.string.my_plan_calendar_no_workout)));
        onView(withId(R.id.my_plan_calendar_previous)).perform(scrollTo(), click());
        onView(withId(R.id.my_plan_calendar_week))
                .check(matches(withText(R.string.my_plan_calendar_this_week)));
    }

    @Test
    public void trainerVideoCanBeAddedToADifferentDayOrToday() {
        AppPreferences preferences = new AppPreferences(context);
        Calendar today = Calendar.getInstance();
        Calendar future = (Calendar) today.clone();
        future.add(Calendar.DAY_OF_YEAR, 7);
        String title = "Beginner Ab Workout";

        onView(withId(R.id.nav_my_plan)).perform(click());
        onView(withId(R.id.trainer_plans_button)).perform(scrollTo(), click());
        onView(withContentDescription(context.getString(
                R.string.trainer_video_add_date_description, title))).perform(scrollTo(), click());
        chooseWorkoutDate(future);
        assertTrue(preferences.getTrainerVideosForDate(today).isEmpty());
        assertEquals(title, preferences.getTrainerVideosForDate(future).get(0).getTitle());

        onView(withContentDescription(context.getString(
                R.string.trainer_video_add_description, title))).perform(scrollTo(), click());
        assertEquals(title, preferences.getTrainerVideosForDate(today).get(0).getTitle());

        pressBack();
        onView(withId(R.id.my_plan_calendar_next)).perform(scrollTo(), click());
        String day = new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(future.getTime());
        onView(withContentDescription(day)).perform(scrollTo(), click());
        onView(withId(R.id.my_plan_calendar_video_title))
                .perform(scrollTo())
                .check(matches(withText(title)));
    }

    @Test
    public void importedVideoIsSavedOnlyAfterChoosingADate() {
        AppPreferences preferences = new AppPreferences(context);
        Calendar today = Calendar.getInstance();
        Calendar future = (Calendar) today.clone();
        future.add(Calendar.DAY_OF_YEAR, 3);
        String videoId = "abcDEF123_4";
        String link = "https://youtu.be/" + videoId;

        onView(withId(R.id.nav_my_plan)).perform(click());
        onView(withId(R.id.trainer_plans_button)).perform(scrollTo(), click());
        onView(withId(R.id.trainer_video_link)).perform(scrollTo(), replaceText(link));
        onView(withId(R.id.trainer_video_import_date_button)).perform(scrollTo(), click());
        onView(withId(android.R.id.button2)).perform(click());
        assertTrue(preferences.getImportedTrainerVideos().isEmpty());
        onView(withId(R.id.trainer_video_link)).check(matches(withText(link)));

        onView(withId(R.id.trainer_video_import_date_button)).perform(scrollTo(), click());
        chooseWorkoutDate(future);
        assertEquals(videoId, preferences.getImportedTrainerVideos().get(0).getId());
        assertEquals(videoId, preferences.getTrainerVideosForDate(future).get(0).getId());
        assertTrue(preferences.getTrainerVideosForDate(today).isEmpty());
    }

    @Test
    public void buildSaveCompleteAndRewardFlowWorksEndToEnd() {
        onView(withId(R.id.nav_my_plan)).perform(click());
        onView(withId(R.id.build_plan_button)).perform(scrollTo(), click());

        onView(withId(R.id.goal_fat_loss)).perform(scrollTo(), click());
        onView(withId(R.id.focus_cardio)).perform(scrollTo(), click());
        onView(withId(R.id.weeks_4)).perform(scrollTo(), click());
        onView(withId(R.id.builder_continue_button)).perform(click());

        onView(withId(R.id.intensity_moderate)).perform(scrollTo(), click());
        onView(withId(R.id.builder_continue_button)).perform(click());

        onView(withId(R.id.days_4)).perform(scrollTo(), click());
        onView(withId(R.id.minutes_30)).perform(scrollTo(), click());
        onView(withId(R.id.builder_continue_button)).perform(click());

        onView(withId(R.id.equipment_none)).perform(scrollTo(), click());
        onView(withId(R.id.space_dorm)).perform(scrollTo(), click());
        onView(withId(R.id.builder_continue_button)).perform(click());

        onView(withId(R.id.recommendation_plan_name))
                .check(matches(withText("Quick Start Cardio")));
        onView(withId(R.id.save_plan_button)).perform(scrollTo(), click());

        onView(withId(R.id.home_plan_name))
                .check(matches(withText("Quick Start Cardio")));
        onView(withId(R.id.home_workout_name))
                .check(matches(withText("Low-Impact Cardio • 30 min")));
        onView(withId(R.id.home_complete_button)).perform(scrollTo(), click());
        onView(withId(R.id.tracker_exercise_list)).perform(completeTrackerSets());
        onView(withId(R.id.tracker_complete_button)).perform(scrollTo(), click());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withId(R.id.nav_rewards)).perform(click());
        onView(withId(R.id.reward_points_value))
                .check(matches(withText("10 pts")));
        onView(withId(R.id.completed_workouts_value))
                .check(matches(withText("1")));
        onView(withId(R.id.rewards_page_title)).check(matches(isDisplayed()));
    }

    @Test
    public void trainerPlanAndMusicFlowWorksEndToEnd() {
        onView(withId(R.id.nav_my_plan)).perform(click());
        onView(withId(R.id.trainer_plans_button)).perform(scrollTo(), click());

        onView(withText(R.string.trainer_jordan_role))
                .perform(scrollTo())
                .check(matches(isDisplayed()));
        onView(withText(R.string.trainer_jordan_schedule))
                .perform(scrollTo())
                .check(matches(isDisplayed()));
        onView(withId(R.id.jordan_profile_image))
                .perform(scrollTo())
                .check(matches(isDisplayed()))
                .check(matches(withContentDescription(R.string.trainer_jordan_image_description)));
        onView(withId(R.id.jordan_profile_metrics))
                .perform(scrollTo())
                .check(matches(withText(containsString("Height: 178 cm"))))
                .check(matches(withText(containsString("Example journey: 90 days"))));
        onView(withId(R.id.follow_jordan_button)).perform(scrollTo(), click());

        onView(withId(R.id.home_plan_name))
                .check(matches(withText("Dorm Strength")));
        onView(withId(R.id.home_workout_name))
                .check(matches(withText("Upper-Body Strength • 35 min")));

        onView(withId(R.id.nav_my_plan)).perform(click());
        onView(withId(R.id.music_button)).perform(scrollTo(), click());
        onView(withId(R.id.music_energy_badge))
                .check(matches(withText(R.string.music_recommended_badge)));
        onView(withId(R.id.add_energy_music)).perform(scrollTo(), click());
        onView(withId(R.id.add_energy_music)).check(matches(withText(R.string.music_added_today)));

        onView(withId(R.id.play_energy_button)).perform(scrollTo(), click());
        onView(withId(R.id.music_status))
                .check(matches(withText("Now playing: Brain Dance")));
        onView(withId(R.id.play_energy_button)).perform(click());
        onView(withId(R.id.play_energy_button)).check(matches(withText(R.string.play)));

        onView(withId(R.id.stop_music_button)).perform(click());
        onView(withId(R.id.music_status))
                .check(matches(withText("Selected: Brain Dance • Playback stopped")));
        pressBack();
        onView(withId(R.id.my_plan_calendar_music_title)).perform(scrollTo())
                .check(matches(withText("Brain Dance")));
    }

    private ViewAction completeTrackerSets() {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return withId(R.id.tracker_exercise_list);
            }

            @Override
            public String getDescription() {
                return "mark each exercise set complete";
            }

            @Override
            public void perform(UiController controller, View view) {
                for (View child : breadthFirstViewTraversal(view)) {
                    if (child instanceof CheckBox && !((CheckBox) child).isChecked()) {
                        child.performClick();
                    }
                }
                controller.loopMainThreadUntilIdle();
            }
        };
    }

    private void chooseWorkoutDate(Calendar date) {
        onView(withText(R.string.trainer_video_date_title)).check(matches(isDisplayed()));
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

    private void clearPreferences() {
        context.getSharedPreferences(PREFERENCE_FILE, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit();
        context.getSharedPreferences("fitness_music_plan", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit();
    }
}

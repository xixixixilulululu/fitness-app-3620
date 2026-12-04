package edu.kean.fitnessapp.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.TrainerRepository;

@RunWith(AndroidJUnit4.class)
public class RewardsIntegrationInstrumentedTest {
    private Context context;

    @Before
    public void clearBeforeTest() {
        context = ApplicationProvider.getApplicationContext();
        clearRewards();
    }

    @After
    public void clearAfterTest() {
        clearRewards();
    }

    @Test
    public void existingTabsOpenAndCheckInPreservesWorkoutPoints() {
        AppPreferences workout = new AppPreferences(context);
        workout.saveTrainerPlan(TrainerRepository.getPlans().get(0));
        assertTrue(workout.completeWorkout());

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.home_title_text)).check(matches(isDisplayed()));
            onView(withId(R.id.nav_my_plan)).perform(click());
            onView(withId(R.id.workout_avatar)).check(matches(isDisplayed()));
            onView(withId(R.id.my_plan_calendar_week)).perform(scrollTo())
                    .check(matches(isDisplayed()));
            onView(withId(R.id.nav_profile)).perform(click());
            onView(withId(R.id.profile_height)).check(matches(isDisplayed()));

            onView(withId(R.id.nav_rewards)).perform(click());
            onView(withId(R.id.reward_points_value))
                    .check(matches(withText(context.getString(R.string.points_format, 10))));
            onView(withId(R.id.rewards_checkin_button)).perform(scrollTo(), click());
            onView(withId(R.id.rewards_checkin_badge)).perform(scrollTo())
                    .check(matches(withText(R.string.rewards_checkin_badge_1)));
            assertEquals(10, workout.getRewardPoints());

            scenario.recreate();
            onView(withId(R.id.rewards_checkin_button)).perform(scrollTo())
                    .check(matches(withText(R.string.rewards_checkin_action_done)))
                    .check(matches(not(isEnabled())));
        }
    }

    private void clearRewards() {
        context.getSharedPreferences("FlourishData", Context.MODE_PRIVATE).edit().clear().commit();
        context.getSharedPreferences("fitness_app_preferences", Context.MODE_PRIVATE).edit().clear()
                .commit();
    }
}

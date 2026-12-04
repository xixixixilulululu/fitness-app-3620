package edu.kean.fitnessapp.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasErrorText;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.ProfilePreferences;

@RunWith(AndroidJUnit4.class)
public class ProfileHeightInstrumentedTest {
    private Context context;
    private SharedPreferences profileStore;
    private Activity activity;

    @Before
    public void startWithExistingProfile() {
        context = ApplicationProvider.getApplicationContext();
        profileStore = context.getSharedPreferences("fitness_profile_preferences", Context.MODE_PRIVATE);
        profileStore.edit()
                .clear()
                .putString("profile_name", "Jamie")
                .putString("profile_weight_kg", "70")
                .putString("profile_goal", context.getString(R.string.profile_goal_general))
                .commit();

        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity = InstrumentationRegistry.getInstrumentation().startActivitySync(intent);
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }

    @After
    public void cleanUp() {
        if (activity != null) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(activity::finishAndRemoveTask);
        }
        if (profileStore != null) {
            profileStore.edit().clear().commit();
        }
    }

    @Test
    public void heightIsRequiredAndPersistsWithoutChangingWeightHistory() {
        onView(withId(R.id.nav_profile)).perform(click());
        onView(withId(R.id.profile_height)).check(matches(withText("")));
        onView(withId(R.id.profile_weight)).check(matches(withText("154.3")));

        ProfilePreferences saved = new ProfilePreferences(context);
        onView(withId(R.id.profile_weight)).perform(scrollTo(), replaceText("155"));
        onView(withId(R.id.profile_save_button)).perform(scrollTo(), click());
        onView(withId(R.id.profile_height))
                .check(matches(hasErrorText(context.getString(R.string.profile_height_required))));
        assertEquals("70", saved.getWeightKg());

        onView(withId(R.id.profile_height)).perform(scrollTo(), replaceText("68"));
        onView(withId(R.id.profile_weight)).perform(scrollTo(), replaceText("150"));
        onView(withId(R.id.profile_save_button)).perform(scrollTo(), click());

        assertEquals("Jamie", saved.getName());
        assertEquals(172.72, Double.parseDouble(saved.getHeightCm()), 0.001);
        assertEquals(68.03886, Double.parseDouble(saved.getWeightKg()), 0.001);
        assertTrue(saved.getWeightHistory().isEmpty());

        onView(withId(R.id.nav_home)).perform(click());
        onView(withId(R.id.nav_profile)).perform(click());
        onView(withId(R.id.profile_height)).check(matches(withText("68")));

        onView(withId(R.id.profile_log_weight_button)).perform(scrollTo(), click());
        assertEquals(1, saved.getWeightHistory().size());
        assertEquals("68", saved.getHeightInches());

        onView(withId(R.id.profile_height)).perform(scrollTo(), replaceText("0"));
        onView(withId(R.id.profile_save_button)).perform(scrollTo(), click());
        onView(withId(R.id.profile_height))
                .check(matches(hasErrorText(context.getString(R.string.profile_height_error))));
        assertEquals("68", saved.getHeightInches());

        onView(withId(R.id.profile_height)).perform(scrollTo(), replaceText(""));
        onView(withId(R.id.profile_log_weight_button)).perform(scrollTo(), click());
        onView(withId(R.id.profile_height))
                .check(matches(hasErrorText(context.getString(R.string.profile_height_required))));
        assertEquals("68", saved.getHeightInches());
        assertEquals(1, saved.getWeightHistory().size());
    }
}

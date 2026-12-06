package edu.kean.fitnessapp.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;

@RunWith(AndroidJUnit4.class)
public class SeasonalDecorationInstrumentedTest {
    @Test
    public void sharedSeasonalHeaderKeepsNavigationAndMusicUsable() {
        Visibility expected = Calendar.getInstance().get(Calendar.MONTH) == Calendar.DECEMBER
                ? Visibility.VISIBLE : Visibility.GONE;
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            checkPage(R.id.nav_home, R.id.home_title_text, expected);
            checkPage(R.id.nav_nutrition, R.id.nutrition_context, expected);
            checkPage(R.id.nav_rewards, R.id.rewards_page_title, expected);
            checkPage(R.id.nav_profile, R.id.profile_name, expected);
            checkPage(R.id.nav_my_plan, R.id.workout_avatar_style, expected);

            onView(withId(R.id.music_button)).perform(scrollTo(), click());
            checkHeader(expected);
            pressBack();
            onView(withId(R.id.music_button)).perform(scrollTo()).check(matches(isDisplayed()));
        }
    }

    private static void checkPage(int tab, int content, Visibility expected) {
        onView(withId(tab)).perform(click());
        onView(withId(content)).check(matches(isDisplayed()));
        checkHeader(expected);
    }

    private static void checkHeader(Visibility expected) {
        onView(withId(R.id.christmas_page_header))
                .check(matches(withEffectiveVisibility(expected)));
    }
}

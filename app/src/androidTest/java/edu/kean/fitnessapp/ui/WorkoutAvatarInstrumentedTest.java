package edu.kean.fitnessapp.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.action.GeneralClickAction;
import androidx.test.espresso.action.Press;
import androidx.test.espresso.action.Tap;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.ui.plan.WorkoutAvatarView;

@RunWith(AndroidJUnit4.class)
public class WorkoutAvatarInstrumentedTest {
    private Context context;
    private SharedPreferences profileStore;
    private Activity activity;

    @Before
    public void openApp() {
        context = ApplicationProvider.getApplicationContext();
        profileStore = context.getSharedPreferences("fitness_profile_preferences", Context.MODE_PRIVATE);
        profileStore.edit().clear().commit();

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
    public void profileChangesAvatarAndTappingALegPrefillsThePlanBuilder() {
        onView(withId(R.id.nav_my_plan)).perform(click());
        onView(withId(R.id.workout_avatar_edit_measurements))
                .check(matches(withText(R.string.workout_avatar_add_measurements)));
        Bitmap defaultAvatar = renderAvatar();

        onView(withId(R.id.workout_avatar_edit_measurements)).perform(scrollTo(), click());
        onView(withText(R.string.profile_title)).check(matches(isDisplayed()));
        onView(withId(R.id.profile_height)).perform(scrollTo(), replaceText("190"));
        onView(withId(R.id.profile_weight)).perform(scrollTo(), replaceText("70"));
        onView(withId(R.id.profile_save_button)).perform(scrollTo(), click());
        onView(withId(R.id.nav_my_plan)).perform(click());
        onView(withId(R.id.workout_avatar_edit_measurements))
                .check(matches(withText(R.string.workout_avatar_edit_measurements)));
        Bitmap tallerAvatar = renderAvatar();

        onView(withId(R.id.workout_avatar_edit_measurements)).perform(scrollTo(), click());
        onView(withId(R.id.profile_weight)).perform(scrollTo(), replaceText("104"));
        onView(withId(R.id.profile_save_button)).perform(scrollTo(), click());
        onView(withId(R.id.nav_my_plan)).perform(click());
        Bitmap widerAvatar = renderAvatar();
        try {
            assertTrue("Changing saved height should change the rendered avatar",
                    !defaultAvatar.sameAs(tallerAvatar));
            assertTrue("Changing saved weight should change the rendered avatar",
                    !tallerAvatar.sameAs(widerAvatar));
        } finally {
            defaultAvatar.recycle();
            tallerAvatar.recycle();
            widerAvatar.recycle();
        }

        WorkoutAvatarView avatar = activity.findViewById(R.id.workout_avatar);
        onView(withId(R.id.workout_avatar)).perform(scrollTo());
        float previousRotation = avatar.getRotationDegrees();
        dragAvatar(avatar, 0.77f, 0.48f, 0.25f, 0.48f);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                assertNotEquals(previousRotation, avatar.getRotationDegrees(), 1.0f));

        int[] initialLocation = new int[2];
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(() -> avatar.getLocationOnScreen(initialLocation));
        dragAvatar(avatar, 0.45f, 0.75f, 0.45f, 0.25f);
        instrumentation.runOnMainSync(() -> {
            int[] scrolledLocation = new int[2];
            avatar.getLocationOnScreen(scrolledLocation);
            assertTrue("Dragging vertically should scroll My Plan",
                    scrolledLocation[1] < initialLocation[1]);
        });
        onView(withId(R.id.workout_avatar)).perform(scrollTo());

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            avatar.setMeasurements("", "");
            avatar.setRotationDegrees(0);
        });
        tapAvatar(0.55f, 0.72f);
        onView(withId(R.id.workout_avatar_lower)).check(matches(isChecked()));

        onView(withId(R.id.build_plan_button)).perform(scrollTo(), click());
        onView(withId(R.id.focus_lower_body)).check(matches(isChecked()));
    }

    private void tapAvatar(float x, float y) {
        onView(withId(R.id.workout_avatar)).perform(new GeneralClickAction(
                Tap.SINGLE,
                view -> {
                    int[] origin = new int[2];
                    view.getLocationOnScreen(origin);
                    return new float[]{origin[0] + view.getWidth() * x,
                            origin[1] + view.getHeight() * y};
                },
                Press.FINGER,
                InputDevice.SOURCE_TOUCHSCREEN,
                0
        ));
    }

    private void dragAvatar(WorkoutAvatarView avatar, float startX, float startY,
                            float endX, float endY) {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        int[] origin = new int[2];
        int[] size = new int[2];
        instrumentation.runOnMainSync(() -> {
            avatar.getLocationOnScreen(origin);
            size[0] = avatar.getWidth();
            size[1] = avatar.getHeight();
        });
        long downTime = SystemClock.uptimeMillis();
        int steps = 12;
        for (int step = 0; step <= steps; step++) {
            float progress = (float) step / steps;
            float x = origin[0] + size[0] * (startX + (endX - startX) * progress);
            float y = origin[1] + size[1] * (startY + (endY - startY) * progress);
            int action = MotionEvent.ACTION_MOVE;
            if (step == 0) action = MotionEvent.ACTION_DOWN;
            if (step == steps) action = MotionEvent.ACTION_UP;
            MotionEvent event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0);
            event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            try {
                assertTrue("Touch event " + step + " should reach the emulator",
                        instrumentation.getUiAutomation().injectInputEvent(event, true));
            } finally {
                event.recycle();
            }
        }
        instrumentation.waitForIdleSync();
    }

    private Bitmap renderAvatar() {
        Bitmap[] result = new Bitmap[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            WorkoutAvatarView avatar = activity.findViewById(R.id.workout_avatar);
            Bitmap bitmap = Bitmap.createBitmap(avatar.getWidth(), avatar.getHeight(),
                    Bitmap.Config.ARGB_8888);
            avatar.draw(new Canvas(bitmap));
            result[0] = bitmap;
        });
        return result[0];
    }
}

package edu.kean.fitnessapp.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;
import java.util.Collections;

@RunWith(AndroidJUnit4.class)
public class PlanSchedulePreferencesInstrumentedTest {
    private final Context context = ApplicationProvider.getApplicationContext();
    private final AppPreferences plan = new AppPreferences(context);
    private final PlanSchedulePreferences schedule = new PlanSchedulePreferences(context);

    @Before
    @After
    public void clearState() {
        context.getSharedPreferences("fitness_app_preferences", Context.MODE_PRIVATE).edit().clear().commit();
        context.getSharedPreferences("fitness_plan_schedule", Context.MODE_PRIVATE).edit().clear().commit();
    }

    @Test
    public void movesOnlyOneOccurrenceEvenWhenTargetHasAnotherWorkout() {
        Calendar monday = date(7);
        Calendar tuesday = date(8);
        Calendar nextMonday = date(14);
        plan.saveTrainerPlan(TrainerRepository.findById("maya_lean_energy"));

        assertTrue(schedule.moveWorkout(plan, monday, monday, tuesday));
        assertFalse(schedule.moveWorkout(plan, monday, monday, tuesday));
        assertFalse(schedule.moveWorkout(plan, monday, tuesday, tuesday));
        assertTrue(schedule.getWorkoutOriginsForDate(plan, monday).isEmpty());
        assertEquals(2, schedule.getWorkoutOriginsForDate(plan, tuesday).size());
        assertEquals(monday, schedule.getWorkoutOriginsForDate(plan, tuesday).get(0));
        assertEquals(Collections.singletonList(nextMonday),
                schedule.getWorkoutOriginsForDate(plan, nextMonday));

        plan.saveTrainerPlan(TrainerRepository.findById("jordan_dorm_strength"));
        assertEquals(Collections.singletonList(monday), schedule.getWorkoutOriginsForDate(plan, monday));
        assertTrue(schedule.getWorkoutOriginsForDate(plan, tuesday).isEmpty());

        plan.saveTrainerPlan(TrainerRepository.findById("maya_lean_energy"));
        assertTrue(schedule.moveWorkout(plan, monday, tuesday, monday));
        assertEquals(Collections.singletonList(monday), schedule.getWorkoutOriginsForDate(plan, monday));
        assertEquals(Collections.singletonList(tuesday), schedule.getWorkoutOriginsForDate(plan, tuesday));
    }

    @Test
    public void keepsAnAddedExerciseOnItsOriginalDayWhenTargetAlreadyHasIt() {
        Calendar monday = date(7);
        Calendar tuesday = date(8);
        Calendar wednesday = date(9);
        String exercise = "band_biceps_curl";

        assertTrue(schedule.addExercise(monday, exercise));
        assertFalse(schedule.addExercise(monday, exercise));
        assertTrue(schedule.addExercise(tuesday, exercise));
        assertFalse(schedule.moveExercise(monday, monday, exercise));
        assertFalse(schedule.moveExercise(monday, tuesday, exercise));
        assertEquals(Collections.singleton(exercise), schedule.getExerciseIds(monday));

        assertTrue(schedule.moveExercise(monday, wednesday, exercise));
        PlanSchedulePreferences reopened = new PlanSchedulePreferences(context);
        assertTrue(reopened.getExerciseIds(monday).isEmpty());
        assertEquals(Collections.singleton(exercise), reopened.getExerciseIds(tuesday));
        assertEquals(Collections.singleton(exercise), reopened.getExerciseIds(wednesday));
    }

    private static Calendar date(int dayOfMonth) {
        Calendar date = Calendar.getInstance();
        date.clear();
        date.set(2026, Calendar.DECEMBER, dayOfMonth, 12, 0);
        return date;
    }
}

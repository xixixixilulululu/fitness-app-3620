package edu.kean.fitnessapp.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

import edu.kean.fitnessapp.logic.RecommendationEngine;
import edu.kean.fitnessapp.model.PlanRecommendation;
import edu.kean.fitnessapp.model.PlanSelection;
import edu.kean.fitnessapp.model.TrainerPlan;
import edu.kean.fitnessapp.model.TrainerVideo;

@RunWith(AndroidJUnit4.class)
public class AppPreferencesInstrumentedTest {
    private static final String PREFERENCE_FILE = "fitness_app_preferences";

    private Context context;
    private AppPreferences preferences;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        clearPreferences();
        preferences = new AppPreferences(context);
    }

    @After
    public void tearDown() {
        clearPreferences();
    }

    @Test
    public void recommendationCompletionUpdatesSharedHomeAndRewardsStateOncePerDay() {
        PlanSelection selection = new PlanSelection(
                PlanSelection.GOAL_FAT_LOSS,
                PlanSelection.FOCUS_CARDIO,
                4,
                PlanSelection.INTENSITY_MODERATE,
                4,
                30,
                Collections.singleton(PlanSelection.EQUIPMENT_NONE),
                PlanSelection.SPACE_DORM
        );
        PlanRecommendation recommendation = new RecommendationEngine().recommend(selection);

        preferences.saveRecommendation(selection, recommendation);

        assertTrue(preferences.hasActivePlan());
        assertEquals(recommendation.getPlan().getId(), preferences.getActivePlanId());
        assertEquals(0, preferences.getWeeklyCompletedWorkouts());
        assertTrue(preferences.completeWorkout());
        assertEquals(1, preferences.getWeeklyCompletedWorkouts());
        assertEquals(1, preferences.getCompletedWorkouts());
        assertEquals(10, preferences.getRewardPoints());
        assertEquals(1, preferences.getCurrentWorkoutIndex());

        assertFalse(preferences.completeWorkout());
        assertEquals(1, preferences.getCompletedWorkouts());
        assertEquals(10, preferences.getRewardPoints());
    }

    @Test
    public void trainerPlanRoundTripUsesStableSourceAndId() {
        TrainerPlan trainerPlan = TrainerRepository.getPlans().get(1);

        preferences.saveTrainerPlan(trainerPlan);

        assertEquals(AppPreferences.SOURCE_TRAINER, preferences.getPlanSource());
        assertEquals(trainerPlan.getId(), preferences.getActivePlanId());
        assertEquals(trainerPlan.getPlanName(), preferences.getActivePlanName());
        assertEquals(trainerPlan.getTrainerName(), preferences.getTrainerName());
        assertEquals(trainerPlan.getDaysPerWeek(), preferences.getDaysPerWeek());
    }

    @Test
    public void completedWorkoutAddsOneAvatarDateAndUsesTheLegacyLastDate() {
        SharedPreferences raw = context.getSharedPreferences(PREFERENCE_FILE, Context.MODE_PRIVATE);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Calendar date = Calendar.getInstance();
        String today = format.format(date.getTime());
        date.add(Calendar.DAY_OF_YEAR, -1);
        String yesterday = format.format(date.getTime());
        raw.edit().putString("last_completed_date", yesterday).commit();

        assertFalse(preferences.completeWorkout());
        assertEquals(0, preferences.getAvatarTrainingLevel());
        preferences.saveTrainerPlan(TrainerRepository.getPlans().get(1));
        assertTrue(preferences.completeWorkout());
        assertFalse(preferences.completeWorkout());

        assertEquals(new HashSet<>(Arrays.asList(yesterday, today)),
                raw.getStringSet("avatar_training_completed_dates", Collections.emptySet()));
        assertEquals(1, new AppPreferences(context).getAvatarTrainingLevel());
    }

    @Test
    public void selectedMusicRoundTripRestoresIdAndTitle() {
        preferences.saveSelectedMusic("energy", "Energy");

        assertEquals("energy", preferences.getSelectedMusicId());
        assertEquals("Energy", preferences.getSelectedMusicTitle());
    }

    @Test
    public void videoImportAddsAnExtraWorkoutForTodayWithoutChangingTheSavedPlan() {
        TrainerPlan plan = TrainerRepository.getPlans().get(1);
        preferences.saveTrainerPlan(plan);
        assertTrue(preferences.completeWorkout());
        TrainerVideo imported = TrainerVideoRepository.parseYouTubeLink("https://youtu.be/xOqGI7EDe6U");
        assertNotNull(imported);
        assertTrue(preferences.importTrainerVideoForToday(imported));
        assertFalse(preferences.importTrainerVideoForToday(
                imported.withMetadata("Full Body Stretch", "Pamela Reif")));
        assertTrue(preferences.hasScheduledTrainerVideos());

        AppPreferences reloaded = new AppPreferences(context);
        Calendar today = Calendar.getInstance();
        List<TrainerVideo> todayVideos = reloaded.getTrainerVideosForDate(today);
        assertEquals(1, todayVideos.size());
        assertEquals("Full Body Stretch", todayVideos.get(0).getTitle());
        assertEquals("Pamela Reif", todayVideos.get(0).getCreator());
        assertEquals(plan.getId(), reloaded.getActivePlanId());
        assertEquals(1, reloaded.getCurrentWorkoutIndex());
        today.add(Calendar.DAY_OF_YEAR, 1);
        assertTrue(reloaded.getTrainerVideosForDate(today).isEmpty());
    }

    private void clearPreferences() {
        context.getSharedPreferences(PREFERENCE_FILE, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit();
    }
}

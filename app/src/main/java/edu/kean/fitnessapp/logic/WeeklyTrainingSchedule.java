package edu.kean.fitnessapp.logic;

import static java.util.Calendar.FRIDAY;
import static java.util.Calendar.MONDAY;
import static java.util.Calendar.SATURDAY;
import static java.util.Calendar.THURSDAY;
import static java.util.Calendar.TUESDAY;
import static java.util.Calendar.WEDNESDAY;

import androidx.annotation.Nullable;

import java.util.Calendar;
import java.util.List;

import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.PlanRepository;
import edu.kean.fitnessapp.data.TrainerRepository;
import edu.kean.fitnessapp.model.TrainerPlan;
import edu.kean.fitnessapp.model.WorkoutPlan;

public final class WeeklyTrainingSchedule {
    // Indexed by session count. Each schedule lists training days in calendar order.
    private static final int[][] TRAINING_DAYS = {
            {},
            {},
            {MONDAY, THURSDAY},
            {MONDAY, WEDNESDAY, FRIDAY},
            {MONDAY, TUESDAY, THURSDAY, SATURDAY},
            {MONDAY, TUESDAY, WEDNESDAY, FRIDAY, SATURDAY},
            {MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY}
    };

    private WeeklyTrainingSchedule() { }

    @Nullable
    public static String workoutForDay(AppPreferences preferences, Calendar date) {
        if (!preferences.hasActivePlan()) {
            return null;
        }

        int dayOfWeek = date.get(Calendar.DAY_OF_WEEK);
        if (AppPreferences.SOURCE_TRAINER.equals(preferences.getPlanSource())) {
            TrainerPlan plan = TrainerRepository.findById(preferences.getActivePlanId());
            return plan == null ? null
                    : workoutForDay(plan.getDaysPerWeek(), plan.getWorkoutSequence(), dayOfWeek);
        }

        WorkoutPlan plan = PlanRepository.findById(preferences.getActivePlanId());
        return plan == null ? null
                : workoutForDay(preferences.getDaysPerWeek(), plan.getWorkoutSequence(), dayOfWeek);
    }

    @Nullable
    static String workoutForDay(int daysPerWeek, List<String> workouts, int dayOfWeek) {
        if (daysPerWeek < 2 || daysPerWeek >= TRAINING_DAYS.length || workouts.isEmpty()) {
            return null;
        }

        int[] trainingDays = TRAINING_DAYS[daysPerWeek];
        for (int index = 0; index < trainingDays.length; index++) {
            if (trainingDays[index] == dayOfWeek) {
                return workouts.get(index % workouts.size());
            }
        }
        return null;
    }
}

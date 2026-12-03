package edu.kean.fitnessapp.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.model.PlanExercise;
import edu.kean.fitnessapp.model.PlanSelection;

public final class PlanExerciseRepository {
    private static final List<PlanExercise> BICEPS = Collections.unmodifiableList(Arrays.asList(
            new PlanExercise("self_resisted_biceps_curl", R.string.plan_exercise_self_resisted_biceps_curl,
                    PlanSelection.EQUIPMENT_NONE),
            new PlanExercise("band_biceps_curl", R.string.plan_exercise_band_biceps_curl,
                    PlanSelection.EQUIPMENT_BANDS),
            new PlanExercise("dumbbell_biceps_curl", R.string.plan_exercise_dumbbell_biceps_curl,
                    PlanSelection.EQUIPMENT_DUMBBELLS)
    ));

    private static final List<PlanExercise> TRICEPS = Collections.unmodifiableList(Arrays.asList(
            new PlanExercise("close_grip_wall_push_up", R.string.plan_exercise_close_grip_wall_push_up,
                    PlanSelection.EQUIPMENT_NONE),
            new PlanExercise("band_overhead_triceps_extension", R.string.plan_exercise_band_overhead_triceps_extension,
                    PlanSelection.EQUIPMENT_BANDS),
            new PlanExercise("dumbbell_triceps_kickback", R.string.plan_exercise_dumbbell_triceps_kickback,
                    PlanSelection.EQUIPMENT_DUMBBELLS)
    ));

    private static final List<PlanExercise> FOREARM = Collections.unmodifiableList(Arrays.asList(
            new PlanExercise("self_resisted_wrist_curl", R.string.plan_exercise_self_resisted_wrist_curl,
                    PlanSelection.EQUIPMENT_NONE),
            new PlanExercise("band_wrist_curl", R.string.plan_exercise_band_wrist_curl,
                    PlanSelection.EQUIPMENT_BANDS),
            new PlanExercise("dumbbell_reverse_wrist_curl", R.string.plan_exercise_dumbbell_reverse_wrist_curl,
                    PlanSelection.EQUIPMENT_DUMBBELLS)
    ));

    private static final List<PlanExercise> QUADRICEPS = Collections.unmodifiableList(Arrays.asList(
            new PlanExercise("bodyweight_squat", R.string.plan_exercise_bodyweight_squat,
                    PlanSelection.EQUIPMENT_NONE),
            new PlanExercise("band_front_squat", R.string.plan_exercise_band_front_squat,
                    PlanSelection.EQUIPMENT_BANDS),
            new PlanExercise("dumbbell_goblet_squat", R.string.plan_exercise_dumbbell_goblet_squat,
                    PlanSelection.EQUIPMENT_DUMBBELLS)
    ));

    private static final List<PlanExercise> HAMSTRINGS = Collections.unmodifiableList(Arrays.asList(
            new PlanExercise("bodyweight_good_morning", R.string.plan_exercise_bodyweight_good_morning,
                    PlanSelection.EQUIPMENT_NONE),
            new PlanExercise("band_hamstring_curl", R.string.plan_exercise_band_hamstring_curl,
                    PlanSelection.EQUIPMENT_BANDS),
            new PlanExercise("dumbbell_romanian_deadlift", R.string.plan_exercise_dumbbell_romanian_deadlift,
                    PlanSelection.EQUIPMENT_DUMBBELLS)
    ));

    private static final List<PlanExercise> CALVES = Collections.unmodifiableList(Arrays.asList(
            new PlanExercise("standing_calf_raise", R.string.plan_exercise_standing_calf_raise,
                    PlanSelection.EQUIPMENT_NONE),
            new PlanExercise("band_seated_calf_press", R.string.plan_exercise_band_seated_calf_press,
                    PlanSelection.EQUIPMENT_BANDS),
            new PlanExercise("dumbbell_standing_calf_raise", R.string.plan_exercise_dumbbell_standing_calf_raise,
                    PlanSelection.EQUIPMENT_DUMBBELLS)
    ));

    private PlanExerciseRepository() { }

    public static List<PlanExercise> forMuscle(@NonNull PlanExercise.Muscle muscle) {
        switch (muscle) {
            case BICEPS: return BICEPS;
            case TRICEPS: return TRICEPS;
            case FOREARM: return FOREARM;
            case QUADRICEPS: return QUADRICEPS;
            case HAMSTRINGS: return HAMSTRINGS;
            case CALVES: return CALVES;
            default: throw new AssertionError(muscle);
        }
    }

    @Nullable
    public static PlanExercise findById(@Nullable String id) {
        for (PlanExercise.Muscle muscle : PlanExercise.Muscle.values()) {
            for (PlanExercise exercise : forMuscle(muscle)) {
                if (exercise.getId().equals(id)) {
                    return exercise;
                }
            }
        }
        return null;
    }
}

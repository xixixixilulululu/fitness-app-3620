package edu.kean.fitnessapp.data;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import edu.kean.fitnessapp.model.PlanExercise;
import edu.kean.fitnessapp.model.PlanSelection;

import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class PlanExerciseRepositoryTest {
    @Test
    public void eachMuscleHasResolvableExercisesForAllSupportedEquipment() {
        Set<String> exerciseIds = new HashSet<>();
        for (PlanExercise.Muscle muscle : PlanExercise.Muscle.values()) {
            Set<String> equipment = new HashSet<>();
            for (PlanExercise exercise : PlanExerciseRepository.forMuscle(muscle)) {
                assertTrue("Duplicate exercise ID: " + exercise.getId(), exerciseIds.add(exercise.getId()));
                assertSame(exercise, PlanExerciseRepository.findById(exercise.getId()));
                assertNotEquals(0, exercise.getNameResId());
                equipment.add(exercise.getEquipment());
            }
            assertTrue(equipment.contains(PlanSelection.EQUIPMENT_NONE));
            assertTrue(equipment.contains(PlanSelection.EQUIPMENT_BANDS));
            assertTrue(equipment.contains(PlanSelection.EQUIPMENT_DUMBBELLS));
        }
        assertNull(PlanExerciseRepository.findById("missing_exercise"));
        assertNull(PlanExerciseRepository.findById(null));
    }

    @Test
    public void legExerciseIdsResolveInTheirMuscleGroups() {
        assertTrue(PlanExerciseRepository.forMuscle(PlanExercise.Muscle.QUADRICEPS)
                .contains(PlanExerciseRepository.findById("bodyweight_squat")));
        assertTrue(PlanExerciseRepository.forMuscle(PlanExercise.Muscle.HAMSTRINGS)
                .contains(PlanExerciseRepository.findById("band_hamstring_curl")));
        assertTrue(PlanExerciseRepository.forMuscle(PlanExercise.Muscle.CALVES)
                .contains(PlanExerciseRepository.findById("dumbbell_standing_calf_raise")));
    }
}

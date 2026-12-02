package edu.kean.fitnessapp.data;

import org.junit.Test;

import static org.junit.Assert.*;

public class ExerciseTemplateRepositoryTest {
    @Test public void sessionsHaveTrackableSets() {
        for (String name : new String[]{"Upper Body Strength", "Legs", "Core & Mobility",
                "Cardio Circuit", "Full-Body Balance", "", "Recovery"}) {
            assertEquals(4, ExerciseTemplateRepository.forSession(name).size());
            for (ExerciseTemplateRepository.Exercise item : ExerciseTemplateRepository.forSession(name)) {
                assertTrue(item.sets > 0);
                assertFalse(item.name.isEmpty());
                assertFalse(item.perSetTarget.isEmpty());
            }
        }
    }

    @Test public void usesAppropriateSessionTemplate() {
        assertEquals("March in place", ExerciseTemplateRepository.forSession("Cardio Circuit").get(0).name);
        assertEquals("Bodyweight squat", ExerciseTemplateRepository.forSession("Lower Power").get(0).name);
        assertEquals("Bird dog", ExerciseTemplateRepository.forSession("Core Stability").get(0).name);
    }
}

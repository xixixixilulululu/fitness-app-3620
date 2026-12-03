package edu.kean.fitnessapp.logic;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class AvatarTrainingProgressTest {
    @Test
    public void countsTwoDistinctWorkoutDaysPerWeekAnchoredAtFirstWorkout() {
        assertEquals(0, AvatarTrainingProgress.levelOn("2026-11-05", Arrays.asList(
                "2026-11-04", "2026-11-04", "2026-11-06")));
        assertEquals(1, AvatarTrainingProgress.levelOn("2026-11-11", Arrays.asList(
                "2026-11-11", "2026-11-05", "2026-11-04", "2026-11-10")));
        assertEquals(2, AvatarTrainingProgress.levelOn("2026-11-12", Arrays.asList(
                "2026-11-04", "2026-11-05", "2026-11-06", "2026-11-11", "2026-11-12")));
    }

    @Test
    public void restartsAfterFourteenCalendarDaysWithoutAWorkout() {
        assertEquals(1, AvatarTrainingProgress.levelOn("2026-04-15", Arrays.asList(
                "2026-04-01", "2026-04-02")));
        assertEquals(0, AvatarTrainingProgress.levelOn("2026-04-16", Arrays.asList(
                "2026-04-01", "2026-04-02")));
        assertEquals(0, AvatarTrainingProgress.levelOn("2026-04-16", Arrays.asList(
                "2026-04-01", "2026-04-02", "2026-04-16")));
        assertEquals(0, AvatarTrainingProgress.levelOn("2026-04-17", Arrays.asList(
                "2026-04-01", "2026-04-02", "2026-04-17")));
        assertEquals(1, AvatarTrainingProgress.levelOn("2026-04-18", Arrays.asList(
                "2026-04-01", "2026-04-02", "2026-04-17", "2026-04-18")));
    }

    @Test
    public void capsLevelAtFourAndIgnoresInvalidDates() {
        assertEquals(4, AvatarTrainingProgress.levelOn("2026-12-03", Arrays.asList(
                "2026-11-04", "2026-11-05", "2026-11-11", "2026-11-12", "2026-11-18",
                "2026-11-19", "2026-11-25", "2026-11-26", "2026-12-02", "2026-12-03")));
        assertEquals(0, AvatarTrainingProgress.levelOn("2026-03-01", Arrays.asList(
                "2026-02-29", "2026-03-01", "2026-03-02")));
        assertEquals(0, AvatarTrainingProgress.levelOn("2026-12-03", Collections.emptyList()));
    }

    @Test
    public void calendarWeekBoundariesIgnoreDaylightSavingChanges() {
        assertEquals(2, AvatarTrainingProgress.levelOn("2026-03-12", Arrays.asList(
                "2026-03-04", "2026-03-05", "2026-03-11", "2026-03-12")));
    }
}

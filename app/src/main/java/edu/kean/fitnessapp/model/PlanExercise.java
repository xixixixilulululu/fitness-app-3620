package edu.kean.fitnessapp.model;

import androidx.annotation.StringRes;

public final class PlanExercise {
    public enum Muscle { BICEPS, TRICEPS, FOREARM, QUADRICEPS, HAMSTRINGS, CALVES }

    private final String id;
    @StringRes private final int nameResId;
    private final String equipment;

    public PlanExercise(String id, @StringRes int nameResId, String equipment) {
        this.id = id;
        this.nameResId = nameResId;
        this.equipment = equipment;
    }

    public String getId() { return id; }
    @StringRes public int getNameResId() { return nameResId; }
    public String getEquipment() { return equipment; }
}

package edu.kean.fitnessapp.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Sample exercise templates. The team's plans currently define session names, not exercise lists. */
public final class ExerciseTemplateRepository {
    private ExerciseTemplateRepository() { }

    public static final class Exercise {
        public final String name;
        public final int sets;
        public final String perSetTarget;

        public Exercise(String name, int sets, String perSetTarget) {
            this.name = name;
            this.sets = sets;
            this.perSetTarget = perSetTarget;
        }
    }

    public static List<Exercise> forSession(String sessionName) {
        String session = sessionName == null ? "" : sessionName.toLowerCase(Locale.US);
        List<Exercise> result = new ArrayList<>();
        if (containsAny(session, "recover", "mobility", "stretch", "yoga")) {
            add(result, "Cat-cow stretch", 2, "8 repetitions");
            add(result, "Shoulder circles", 2, "30 seconds");
            add(result, "Hip mobility", 2, "30 seconds");
            add(result, "Easy walking", 2, "2 minutes");
        } else if (containsAny(session, "core", "plank", "balance")) {
            add(result, "Bird dog", 3, "10 repetitions");
            add(result, "Dead bug", 3, "10 repetitions");
            add(result, "Plank", 3, "20 seconds");
            add(result, "Glute bridge", 2, "12 repetitions");
        } else if (containsAny(session, "cardio", "interval", "energy", "low-impact")) {
            add(result, "March in place", 3, "60 seconds");
            add(result, "Step jacks", 3, "45 seconds");
            add(result, "Side steps", 3, "45 seconds");
            add(result, "Brisk walk", 2, "2 minutes");
        } else if (containsAny(session, "lower", "legs")) {
            add(result, "Bodyweight squat", 3, "12 repetitions");
            add(result, "Reverse lunge", 3, "10 repetitions per side");
            add(result, "Glute bridge", 3, "12 repetitions");
            add(result, "Standing calf raise", 2, "15 repetitions");
        } else if (containsAny(session, "upper", "push", "pull")) {
            add(result, "Wall push-up", 3, "12 repetitions");
            add(result, "Incline push-up", 3, "8 repetitions");
            add(result, "Plank shoulder tap", 3, "10 repetitions per side");
            add(result, "Wall angel", 2, "10 repetitions");
        } else {
            add(result, "Bodyweight squat", 3, "12 repetitions");
            add(result, "Wall push-up", 3, "12 repetitions");
            add(result, "Glute bridge", 3, "12 repetitions");
            add(result, "Plank", 2, "20 seconds");
        }
        return Collections.unmodifiableList(result);
    }

    private static void add(List<Exercise> result, String name, int sets, String target) {
        result.add(new Exercise(name, sets, target));
    }

    private static boolean containsAny(String value, String... terms) {
        for (String term : terms) {
            if (value.contains(term)) return true;
        }
        return false;
    }
}

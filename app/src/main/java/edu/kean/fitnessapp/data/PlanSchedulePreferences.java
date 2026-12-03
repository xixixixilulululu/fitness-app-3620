package edu.kean.fitnessapp.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import edu.kean.fitnessapp.logic.WeeklyTrainingSchedule;

public final class PlanSchedulePreferences {
    private static final String EXERCISES_PREFIX = "exercises/";
    private static final String WORKOUTS_PREFIX = "workouts/";
    private static final Object LOCK = new Object();

    private final SharedPreferences preferences;

    public PlanSchedulePreferences(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences("fitness_plan_schedule", Context.MODE_PRIVATE);
    }

    public boolean hasScheduledExercises() {
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith(EXERCISES_PREFIX)) {
                return true;
            }
        }
        return false;
    }

    public Set<String> getExerciseIds(Calendar date) {
        return new LinkedHashSet<>(preferences.getStringSet(exerciseKey(date), Collections.emptySet()));
    }

    public boolean addExercise(Calendar date, String exerciseId) {
        synchronized (LOCK) {
            Set<String> exercises = getExerciseIds(date);
            if (!exercises.add(exerciseId)) {
                return false;
            }
            preferences.edit().putStringSet(exerciseKey(date), exercises).apply();
            return true;
        }
    }

    public boolean moveExercise(Calendar currentDate, Calendar targetDate, String exerciseId) {
        String currentKey = exerciseKey(currentDate);
        String targetKey = exerciseKey(targetDate);
        if (currentKey.equals(targetKey)) {
            return false;
        }

        synchronized (LOCK) {
            Set<String> current = getExerciseIds(currentDate);
            Set<String> target = getExerciseIds(targetDate);
            if (!current.remove(exerciseId) || !target.add(exerciseId)) {
                return false;
            }

            SharedPreferences.Editor editor = preferences.edit().putStringSet(targetKey, target);
            if (current.isEmpty()) {
                editor.remove(currentKey);
            } else {
                editor.putStringSet(currentKey, current);
            }
            editor.apply();
            return true;
        }
    }

    public List<Calendar> getWorkoutOriginsForDate(AppPreferences plan, Calendar date) {
        if (!plan.hasActivePlan()) {
            return Collections.emptyList();
        }

        String day = dateKey(date);
        String prefix = workoutPrefix(plan);
        Map<String, ?> saved = preferences.getAll();
        List<Calendar> origins = new ArrayList<>();
        if (!saved.containsKey(prefix + day)
                && WeeklyTrainingSchedule.workoutForDay(plan, date) != null) {
            origins.add(date);
        }
        for (Map.Entry<String, ?> move : saved.entrySet()) {
            if (!move.getKey().startsWith(prefix) || !day.equals(move.getValue())) {
                continue;
            }
            Calendar origin = parseDate(date, move.getKey().substring(prefix.length()));
            if (origin != null && WeeklyTrainingSchedule.workoutForDay(plan, origin) != null) {
                origins.add(origin);
            }
        }
        Collections.sort(origins);
        return origins;
    }

    public boolean moveWorkout(AppPreferences plan, Calendar origin, Calendar currentDate,
                               Calendar targetDate) {
        String originalDay = dateKey(origin);
        String currentDay = dateKey(currentDate);
        String targetDay = dateKey(targetDate);
        if (currentDay.equals(targetDay) || WeeklyTrainingSchedule.workoutForDay(plan, origin) == null) {
            return false;
        }

        synchronized (LOCK) {
            String key = workoutPrefix(plan) + originalDay;
            if (!currentDay.equals(preferences.getString(key, originalDay))) {
                return false;
            }
            SharedPreferences.Editor editor = preferences.edit();
            if (originalDay.equals(targetDay)) {
                editor.remove(key);
            } else {
                editor.putString(key, targetDay);
            }
            editor.apply();
            return true;
        }
    }

    public static String workoutPlanIdentity(AppPreferences plan) {
        return plan.getPlanSource() + "/" + plan.getActivePlanId() + "/" + plan.getDaysPerWeek()
                + "/" + plan.getSessionMinutes() + "/" + plan.getIntensity();
    }

    private static String workoutPrefix(AppPreferences plan) {
        return WORKOUTS_PREFIX + workoutPlanIdentity(plan) + "/";
    }

    private static String exerciseKey(Calendar date) {
        return EXERCISES_PREFIX + dateKey(date);
    }

    private static String dateKey(Calendar date) {
        return dateFormatter(date).format(date.getTime());
    }

    private static Calendar parseDate(Calendar localDate, String key) {
        Calendar date = (Calendar) localDate.clone();
        try {
            date.setTime(dateFormatter(localDate).parse(key));
            date.set(Calendar.HOUR_OF_DAY, 12);
            return date;
        } catch (ParseException exception) {
            return null;
        }
    }

    private static SimpleDateFormat dateFormatter(Calendar date) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        formatter.setTimeZone(date.getTimeZone());
        formatter.setLenient(false);
        return formatter;
    }
}

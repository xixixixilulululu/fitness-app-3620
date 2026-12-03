package edu.kean.fitnessapp.logic;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

public final class AvatarTrainingProgress {
    public static final int MAX_LEVEL = 4;
    private static final int DAYS_PER_WEEK = 7;
    private static final int COMPLETIONS_PER_WEEK = 2;
    private static final int INACTIVE_DAYS = 14;

    private AvatarTrainingProgress() { }

    public static int levelOn(String today, Collection<String> completedDates) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        // The dates were logged in local time. UTC gives each calendar day an equal length.
        formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
        formatter.setLenient(false);
        Long todayDay = dayNumber(today, formatter);
        if (todayDay == null) {
            return 0;
        }

        TreeSet<Long> workoutDays = new TreeSet<>();
        for (String completion : completedDates) {
            Long day = dayNumber(completion, formatter);
            if (day != null && day <= todayDay) {
                workoutDays.add(day);
            }
        }
        if (workoutDays.isEmpty() || todayDay - workoutDays.last() >= INACTIVE_DAYS) {
            return 0;
        }

        long stretchStart = workoutDays.last();
        for (long day : workoutDays.descendingSet()) {
            if (stretchStart - day >= INACTIVE_DAYS) {
                break;
            }
            stretchStart = day;
        }

        int level = 0;
        long currentWeek = -1;
        int completionsThisWeek = 0;
        for (long day : workoutDays.tailSet(stretchStart)) {
            long week = (day - stretchStart) / DAYS_PER_WEEK;
            if (week != currentWeek) {
                currentWeek = week;
                completionsThisWeek = 0;
            }
            completionsThisWeek++;
            if (completionsThisWeek == COMPLETIONS_PER_WEEK) {
                level++;
                if (level == MAX_LEVEL) {
                    return level;
                }
            }
        }
        return level;
    }

    private static Long dayNumber(String value, SimpleDateFormat formatter) {
        if (value == null || value.length() != 10) {
            return null;
        }
        try {
            Date date = formatter.parse(value);
            return date != null && value.equals(formatter.format(date))
                    ? TimeUnit.MILLISECONDS.toDays(date.getTime()) : null;
        } catch (ParseException exception) {
            return null;
        }
    }
}

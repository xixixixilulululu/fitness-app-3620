package edu.kean.fitnessapp.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class RewardCheckInPreferences {
    private static final String FILE_NAME = "FlourishData";
    private static final String LEGACY_STREAK = "streak";
    private static final String LEGACY_LAST_COMPLETED = "lastCompleted";
    private static final String KEY_CHECK_IN_DATES = "checkInDates";
    private static final String KEY_LONGEST_STREAK = "longestStreak";
    private static final Object LOCK = new Object();

    private final SharedPreferences preferences;

    public RewardCheckInPreferences(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    public Status getStatus() {
        return getStatus(Calendar.getInstance());
    }

    Status getStatus(Calendar date) {
        synchronized (LOCK) {
            SimpleDateFormat formatter = dateFormat(date);
            Set<String> dates = readDates(date, formatter);
            boolean checkedIn = dates.contains(formatter.format(date.getTime()));
            Calendar streakEnd = (Calendar) date.clone();
            if (!checkedIn) {
                streakEnd.add(Calendar.DAY_OF_YEAR, -1);
            }
            int activeStreak = countConsecutive(streakEnd, -1, dates, formatter);
            return new Status(activeStreak, readLongestStreak(), checkedIn);
        }
    }

    public boolean checkInToday() {
        return checkIn(Calendar.getInstance());
    }

    boolean checkIn(Calendar date) {
        synchronized (LOCK) {
            SimpleDateFormat formatter = dateFormat(date);
            Set<String> dates = readDates(date, formatter);
            if (!dates.add(formatter.format(date.getTime()))) {
                return false;
            }

            Calendar tomorrow = (Calendar) date.clone();
            tomorrow.add(Calendar.DAY_OF_YEAR, 1);
            int streak = countConsecutive(date, -1, dates, formatter)
                    + countConsecutive(tomorrow, 1, dates, formatter);
            preferences.edit()
                    .putStringSet(KEY_CHECK_IN_DATES, dates)
                    .putInt(KEY_LONGEST_STREAK, Math.max(streak, readLongestStreak()))
                    .apply();
            return true;
        }
    }

    private Set<String> readDates(Calendar date, SimpleDateFormat formatter) {
        Set<String> dates = new HashSet<>(
                preferences.getStringSet(KEY_CHECK_IN_DATES, Collections.emptySet()));
        if (preferences.contains(KEY_CHECK_IN_DATES)) {
            return dates;
        }

        // The prototype stored only the final date and length of its latest streak.
        String lastCompleted = preferences.getString(LEGACY_LAST_COMPLETED, "");
        Date lastDate;
        try {
            lastDate = formatter.parse(lastCompleted);
        } catch (ParseException exception) {
            return dates;
        }
        if (lastDate == null || !lastCompleted.equals(formatter.format(lastDate))) {
            return dates;
        }
        Calendar day = (Calendar) date.clone();
        day.setTime(lastDate);
        int streak = Math.max(1, preferences.getInt(LEGACY_STREAK, 0));
        for (int offset = 0; offset < streak; offset++) {
            dates.add(formatter.format(day.getTime()));
            day.add(Calendar.DAY_OF_YEAR, -1);
        }
        return dates;
    }

    private int readLongestStreak() {
        return Math.max(preferences.getInt(KEY_LONGEST_STREAK, 0),
                preferences.getInt(LEGACY_STREAK, 0));
    }

    private static int countConsecutive(Calendar start, int direction, Set<String> dates,
                                        SimpleDateFormat formatter) {
        int count = 0;
        Calendar day = (Calendar) start.clone();
        while (dates.contains(formatter.format(day.getTime()))) {
            count++;
            day.add(Calendar.DAY_OF_YEAR, direction);
        }
        return count;
    }

    private static SimpleDateFormat dateFormat(Calendar date) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMdd", Locale.US);
        formatter.setTimeZone(date.getTimeZone());
        formatter.setLenient(false);
        return formatter;
    }

    public static final class Status {
        private final int activeStreak;
        private final int longestStreak;
        private final boolean checkedInToday;

        private Status(int activeStreak, int longestStreak, boolean checkedInToday) {
            this.activeStreak = activeStreak;
            this.longestStreak = longestStreak;
            this.checkedInToday = checkedInToday;
        }

        public int getActiveStreak() {
            return activeStreak;
        }

        public int getLongestStreak() {
            return longestStreak;
        }

        public boolean isCheckedInToday() {
            return checkedInToday;
        }
    }
}

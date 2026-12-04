package edu.kean.fitnessapp.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@RunWith(AndroidJUnit4.class)
public class RewardCheckInPreferencesInstrumentedTest {
    private final Context context = ApplicationProvider.getApplicationContext();
    private final SharedPreferences storage = context.getSharedPreferences(
            "FlourishData", Context.MODE_PRIVATE);
    private final RewardCheckInPreferences preferences = new RewardCheckInPreferences(context);

    @Before
    @After
    public void clearState() {
        storage.edit().clear().commit();
    }

    @Test
    public void countsLocalDaysAcrossDaylightSavingAndRetainsLongestAfterAGap() {
        Calendar saturday = localDate(7);
        Calendar sunday = localDate(8);
        sunday.set(Calendar.HOUR_OF_DAY, 1);
        Calendar monday = localDate(9);
        monday.set(Calendar.HOUR_OF_DAY, 0);

        assertTrue(preferences.checkIn(saturday));
        assertStatus(sunday, 1, 1, false);
        assertTrue(preferences.checkIn(sunday));
        sunday.set(Calendar.HOUR_OF_DAY, 23);
        assertFalse(preferences.checkIn(sunday));
        assertStatus(sunday, 2, 2, true);
        assertTrue(preferences.checkIn(monday));
        assertStatus(monday, 3, 3, true);
        assertStatus(localDate(10), 3, 3, false);

        Calendar wednesday = localDate(11);
        assertStatus(wednesday, 0, 3, false);
        assertTrue(preferences.checkIn(wednesday));
        assertStatus(wednesday, 1, 3, true);
        assertFalse(preferences.checkIn(saturday));
    }

    @Test
    public void carriesOverThePrototypeStreakAndKeepsItAfterTheUserMissesADay() {
        storage.edit().putString("lastCompleted", "20260307").putInt("streak", 7).commit();

        assertStatus(localDate(7), 7, 7, true);
        assertStatus(localDate(8), 7, 7, false);
        assertTrue(preferences.checkIn(localDate(8)));
        assertStatus(localDate(8), 8, 8, true);
        assertStatus(localDate(10), 0, 8, false);
        assertTrue(preferences.checkIn(localDate(10)));
        assertStatus(localDate(10), 1, 8, true);
        assertFalse(preferences.checkIn(localDate(5)));
    }

    @Test
    public void acceptsOnlyOneConcurrentCheckInOnTheSameDay() throws Exception {
        Calendar date = localDate(8);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Boolean> first = executor.submit(() -> {
                start.await();
                return preferences.checkIn(date);
            });
            Future<Boolean> second = executor.submit(() -> {
                start.await();
                return new RewardCheckInPreferences(context).checkIn(date);
            });
            start.countDown();
            boolean recorded = first.get(5, TimeUnit.SECONDS);
            assertEquals(!recorded, second.get(5, TimeUnit.SECONDS));
            assertStatus(date, 1, 1, true);
        } finally {
            executor.shutdownNow();
        }
    }

    private void assertStatus(Calendar date, int active, int longest, boolean checkedIn) {
        RewardCheckInPreferences.Status status = new RewardCheckInPreferences(context).getStatus(date);
        assertEquals(active, status.getActiveStreak());
        assertEquals(longest, status.getLongestStreak());
        assertEquals(checkedIn, status.isCheckedInToday());
    }

    private static Calendar localDate(int dayOfMonth) {
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("America/Toronto"));
        date.clear();
        date.set(2026, Calendar.MARCH, dayOfMonth, 12, 0);
        return date;
    }
}

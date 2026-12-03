package edu.kean.fitnessapp.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.TimeZone;

import edu.kean.fitnessapp.model.TrainerVideo;

@RunWith(AndroidJUnit4.class)
public class MusicPlanPreferencesInstrumentedTest {
    private final Context context = ApplicationProvider.getApplicationContext();
    private final MusicPlanPreferences preferences = new MusicPlanPreferences(context);

    @Before
    public void setUp() {
        clearState();
    }

    @After
    public void tearDown() {
        clearState();
    }

    @Test
    public void importsAndUpdatesMetadataWithoutOverwritingAnExistingImportOnRetry() {
        TrainerVideo track = TrainerVideoRepository.parseYouTubeLink("https://youtu.be/abcDEF123_-")
                .withMetadata("First title", "First artist");
        TrainerVideo enriched = track.withMetadata("Updated title", "Updated artist");

        preferences.updateImportedTrack(enriched);
        assertTrue(preferences.getImportedTracks().isEmpty());
        assertFalse(preferences.importTrack(new TrainerVideo(track.getId(), "", "", 0,
                "https://youtu.be/altDEF123_-")));
        assertTrue(preferences.importTrack(track));
        assertFalse(preferences.importTrack(enriched));
        assertEquals("First title", preferences.getImportedTracks().get(0).getTitle());

        preferences.updateImportedTrack(enriched);
        preferences.updateImportedTrack(TrainerVideoRepository.parseYouTubeLink(track.getUrl()));
        TrainerVideo saved = new MusicPlanPreferences(context).getImportedTracks().get(0);
        assertEquals("Updated title", saved.getTitle());
        assertEquals("Updated artist", saved.getCreator());
        assertEquals("https://www.youtube.com/watch?v=abcDEF123_-", saved.getUrl());
        assertFalse(preferences.hasPlanEntries());
    }

    @Test
    public void schedulesTracksOncePerDateAndRetainsTheirAddOrder() {
        TrainerVideo track = TrainerVideoRepository.parseYouTubeLink("https://youtu.be/abcDEF123_-");
        TrainerVideo featured = MusicLinkRepository.getFeaturedTracks().get(0);
        assertFalse(preferences.addTrackForToday(track.getId()));
        assertFalse(preferences.importTrack(featured));
        assertTrue(preferences.importTrack(track));

        Calendar today = Calendar.getInstance();
        assertTrue(preferences.addTrackForToday("energy"));
        assertTrue(preferences.addTrackForToday(track.getId()));
        assertTrue(preferences.addTrackForToday(featured.getId()));
        assertFalse(preferences.addTrackForToday("energy"));
        assertTrue(preferences.hasPlanEntries());

        Calendar targetDate = (Calendar) today.clone();
        targetDate.add(Calendar.DAY_OF_YEAR, 3);
        assertTrue(preferences.addTrack(targetDate, track.getId()));
        assertFalse(preferences.addTrack(targetDate, track.getId()));
        assertEquals(Collections.singletonList(track.getId()), preferences.getTrackIds(targetDate));
        assertEquals(Arrays.asList("energy", track.getId(), featured.getId()),
                preferences.getTrackIds(today));

        Calendar adjacent = (Calendar) targetDate.clone();
        adjacent.add(Calendar.DAY_OF_YEAR, -1);
        assertTrue(preferences.getTrackIds(adjacent).isEmpty());
        adjacent.add(Calendar.DAY_OF_YEAR, 2);
        assertTrue(preferences.getTrackIds(adjacent).isEmpty());
    }

    @Test
    public void savesElapsedTimeCumulativelyByLocalDate() {
        Calendar day = Calendar.getInstance(TimeZone.getTimeZone("America/New_York"));
        day.clear();
        day.set(2026, Calendar.MARCH, 8, 1, 15);
        preferences.recordWorkout(day, 4_000L);
        day.set(Calendar.HOUR_OF_DAY, 22);
        preferences.recordWorkout(day, 5_500L);
        preferences.recordWorkout(day, -1L);

        assertEquals(9_500L, new MusicPlanPreferences(context).getWorkoutMillis(day));
        assertTrue(preferences.hasPlanEntries());
        day.add(Calendar.DAY_OF_YEAR, 1);
        assertEquals(0L, preferences.getWorkoutMillis(day));
    }

    private void clearState() {
        context.getSharedPreferences("fitness_music_plan", Context.MODE_PRIVATE).edit().clear().commit();
    }
}

package edu.kean.fitnessapp.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import edu.kean.fitnessapp.model.MusicTrack;
import edu.kean.fitnessapp.model.TrainerVideo;

public final class MusicPlanPreferences {
    private static final String FILE_NAME = "fitness_music_plan";
    private static final String KEY_IMPORTED_IDS = "imported_track_ids";
    private static final String KEY_TITLE_PREFIX = "imported_track_title_";
    private static final String KEY_CREATOR_PREFIX = "imported_track_creator_";
    private static final String KEY_TRACKS_PREFIX = "tracks_on_";
    private static final String KEY_DURATION_PREFIX = "workout_millis_on_";
    private static final String IMPORTED_TITLE = "YouTube music";
    private static final Object LOCK = new Object();

    private final SharedPreferences preferences;

    public MusicPlanPreferences(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    public List<TrainerVideo> getImportedTracks() {
        synchronized (LOCK) {
            List<TrainerVideo> tracks = new ArrayList<>();
            for (String id : readIds(KEY_IMPORTED_IDS)) {
                TrainerVideo source = TrainerVideoRepository.videoForId(id);
                if (source != null && MusicLinkRepository.findById(id) == null) {
                    tracks.add(readImportedDetails(baseTrack(source)));
                }
            }
            return tracks;
        }
    }

    public boolean importTrack(TrainerVideo track) {
        TrainerVideo canonical = canonicalTrack(track);
        if (canonical == null || MusicLinkRepository.findById(canonical.getId()) != null) {
            return false;
        }

        synchronized (LOCK) {
            Set<String> imported = readIds(KEY_IMPORTED_IDS);
            if (!imported.add(canonical.getId())) {
                return false;
            }
            SharedPreferences.Editor editor = preferences.edit()
                    .putString(KEY_IMPORTED_IDS, TextUtils.join(",", imported));
            saveImportedDetails(editor, canonical, track);
            editor.apply();
            return true;
        }
    }

    public void updateImportedTrack(TrainerVideo track) {
        TrainerVideo canonical = canonicalTrack(track);
        if (canonical == null) {
            return;
        }

        synchronized (LOCK) {
            if (!readIds(KEY_IMPORTED_IDS).contains(canonical.getId())) {
                return;
            }
            SharedPreferences.Editor editor = preferences.edit();
            saveImportedDetails(editor, readImportedDetails(canonical), track);
            editor.apply();
        }
    }

    public boolean addTrackForToday(String trackId) {
        return addTrack(Calendar.getInstance(), trackId);
    }

    public boolean addTrack(Calendar date, String trackId) {
        String key = KEY_TRACKS_PREFIX + dateKey(date);
        synchronized (LOCK) {
            if (!isAvailable(trackId)) {
                return false;
            }
            Set<String> planned = readIds(key);
            if (!planned.add(trackId)) {
                return false;
            }
            preferences.edit().putString(key, TextUtils.join(",", planned)).apply();
            return true;
        }
    }

    public List<String> getTrackIds(Calendar date) {
        return new ArrayList<>(readIds(KEY_TRACKS_PREFIX + dateKey(date)));
    }

    public boolean hasPlanEntries() {
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith(KEY_TRACKS_PREFIX) || key.startsWith(KEY_DURATION_PREFIX)) {
                return true;
            }
        }
        return false;
    }

    public void recordWorkout(Calendar date, long elapsedMillis) {
        if (elapsedMillis <= 0L) {
            return;
        }

        String key = KEY_DURATION_PREFIX + dateKey(date);
        synchronized (LOCK) {
            long prior = Math.max(0L, preferences.getLong(key, 0L));
            long total = prior + Math.min(elapsedMillis, Long.MAX_VALUE - prior);
            preferences.edit().putLong(key, total).apply();
        }
    }

    public long getWorkoutMillis(Calendar date) {
        return Math.max(0L, preferences.getLong(KEY_DURATION_PREFIX + dateKey(date), 0L));
    }

    private Set<String> readIds(String key) {
        Set<String> ids = new LinkedHashSet<>();
        Collections.addAll(ids, TextUtils.split(preferences.getString(key, ""), ","));
        return ids;
    }

    private boolean isAvailable(String id) {
        for (MusicTrack track : MusicRepository.getTracks()) {
            if (track.getId().equals(id)) {
                return true;
            }
        }
        return MusicLinkRepository.findById(id) != null || readIds(KEY_IMPORTED_IDS).contains(id);
    }

    private static void saveImportedDetails(SharedPreferences.Editor editor, TrainerVideo base,
                                            TrainerVideo track) {
        String title = track.getTitle();
        if (TrainerVideoRepository.IMPORTED_VIDEO_TITLE.equals(title) || IMPORTED_TITLE.equals(title)) {
            title = null;
        }
        TrainerVideo details = base.withMetadata(title, track.getCreator());
        editor.putString(KEY_TITLE_PREFIX + details.getId(), details.getTitle())
                .putString(KEY_CREATOR_PREFIX + details.getId(), details.getCreator());
    }

    private TrainerVideo readImportedDetails(TrainerVideo base) {
        return base.withMetadata(preferences.getString(KEY_TITLE_PREFIX + base.getId(), null),
                preferences.getString(KEY_CREATOR_PREFIX + base.getId(), null));
    }

    @Nullable
    private static TrainerVideo canonicalTrack(@Nullable TrainerVideo track) {
        if (track == null) {
            return null;
        }
        TrainerVideo video = TrainerVideoRepository.parseYouTubeLink(track.getUrl());
        return video != null && video.getId().equals(track.getId()) ? baseTrack(video) : null;
    }

    private static TrainerVideo baseTrack(TrainerVideo canonical) {
        return new TrainerVideo(canonical.getId(), "", IMPORTED_TITLE, 0, canonical.getUrl());
    }

    private static String dateKey(Calendar date) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        formatter.setTimeZone(date.getTimeZone());
        return formatter.format(date.getTime());
    }
}

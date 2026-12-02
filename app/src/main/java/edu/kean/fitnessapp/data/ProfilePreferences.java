package edu.kean.fitnessapp.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Local profile details and weight log, independent of workout-plan settings. */
public final class ProfilePreferences {
    private static final String FILE = "fitness_profile_preferences";
    private static final String KEY_NAME = "profile_name";
    private static final String KEY_WEIGHT = "profile_weight_kg";
    private static final String KEY_HEIGHT = "profile_height_cm";
    private static final String KEY_GOAL = "profile_goal";
    private static final String KEY_LIFESTYLE = "profile_lifestyle";
    private static final String KEY_BEFORE_URI = "profile_before_photo_uri";
    private static final String KEY_AFTER_URI = "profile_after_photo_uri";
    private static final String KEY_WEIGHT_LOG = "profile_weight_log_v1";
    private static final int MAX_WEIGHT_ENTRIES = 100;

    private final SharedPreferences data;

    public ProfilePreferences(Context context) {
        data = context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public String getName() { return data.getString(KEY_NAME, ""); }
    public String getWeightKg() { return data.getString(KEY_WEIGHT, ""); }
    public String getHeightCm() { return data.getString(KEY_HEIGHT, ""); }
    public String getGoal() { return data.getString(KEY_GOAL, ""); }
    public String getLifestyle() { return data.getString(KEY_LIFESTYLE, ""); }
    public String getBeforePhotoUri() { return data.getString(KEY_BEFORE_URI, ""); }
    public String getAfterPhotoUri() { return data.getString(KEY_AFTER_URI, ""); }

    /** Backward-compatible entry point for existing profile data callers. */
    public void saveDetails(String name, String weightKg, String goal, String lifestyle) {
        saveDetails(name, weightKg, getHeightCm(), goal, lifestyle);
    }

    /** Saving profile details does not create a weight-log entry. Logging is an explicit action. */
    public void saveDetails(String name, String weightKg, String heightCm,
                            String goal, String lifestyle) {
        data.edit()
                .putString(KEY_NAME, name)
                .putString(KEY_WEIGHT, weightKg)
                .putString(KEY_HEIGHT, heightCm)
                .putString(KEY_GOAL, goal)
                .putString(KEY_LIFESTYLE, lifestyle)
                .apply();
    }

    public void saveBeforePhotoUri(String uri) {
        data.edit().putString(KEY_BEFORE_URI, uri).apply();
    }

    public void saveAfterPhotoUri(String uri) {
        data.edit().putString(KEY_AFTER_URI, uri).apply();
    }

    public void clearBeforePhoto() { data.edit().remove(KEY_BEFORE_URI).apply(); }
    public void clearAfterPhoto() { data.edit().remove(KEY_AFTER_URI).apply(); }

    public static final class WeightEntry {
        public final long timestamp;
        public final double kilograms;
        public WeightEntry(long timestamp, double kilograms) {
            this.timestamp = timestamp;
            this.kilograms = kilograms;
        }
    }

    public List<WeightEntry> getWeightHistory() {
        List<WeightEntry> entries = new ArrayList<>();
        try {
            JSONArray history = new JSONArray(data.getString(KEY_WEIGHT_LOG, "[]"));
            for (int i = 0; i < history.length(); i++) {
                JSONObject item = history.optJSONObject(i);
                if (item == null) continue;
                long timestamp = item.optLong("date", 0L);
                double kilograms = item.optDouble("kg", 0.0);
                if (timestamp > 0 && kilograms > 0 && !Double.isNaN(kilograms)
                        && !Double.isInfinite(kilograms)) {
                    entries.add(new WeightEntry(timestamp, kilograms));
                }
            }
        } catch (JSONException ignored) {
            // An invalid saved history does not stop the profile screen from loading.
        }
        return entries;
    }

    public void addWeightEntry(double kilograms) {
        List<WeightEntry> entries = getWeightHistory();
        entries.add(new WeightEntry(System.currentTimeMillis(), kilograms));
        int start = Math.max(0, entries.size() - MAX_WEIGHT_ENTRIES);
        JSONArray history = new JSONArray();
        for (int i = start; i < entries.size(); i++) {
            WeightEntry entry = entries.get(i);
            JSONObject item = new JSONObject();
            try {
                item.put("date", entry.timestamp);
                item.put("kg", entry.kilograms);
                history.put(item);
            } catch (JSONException ignored) {
                // The values are primitives, but don't let an unexpected JSON error crash the UI.
            }
        }
        data.edit().putString(KEY_WEIGHT_LOG, history.toString()).apply();
    }
}

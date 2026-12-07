package edu.kean.fitnessapp.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Local profile details and weight log, independent of workout-plan settings. */
public final class ProfilePreferences {
    private static final String FILE = "fitness_profile_preferences";
    private static final String AVATAR_FILE = "fitness_avatar_preferences";
    private static final String KEY_FEMALE_AVATAR = "female_avatar";
    private static final String KEY_NAME = "profile_name";
    private static final String KEY_HEIGHT = "profile_height_cm";
    private static final String KEY_WEIGHT = "profile_weight_kg";
    private static final String KEY_CHEST_CM = "profile_chest_cm";
    private static final String KEY_THIGH_CM = "profile_thigh_cm";
    private static final String KEY_TARGET_WEIGHT_KG = "profile_target_weight_kg";
    private static final double KG_PER_LB = 0.45359237;
    private static final double CM_PER_INCH = 2.54;
    private static final String KEY_GOAL = "profile_goal";
    private static final String KEY_LIFESTYLE = "profile_lifestyle";
    private static final String KEY_BEFORE_URI = "profile_before_photo_uri";
    private static final String KEY_AFTER_URI = "profile_after_photo_uri";
    private static final String KEY_WEIGHT_LOG = "profile_weight_log_v1";
    private static final int MAX_WEIGHT_ENTRIES = 100;

    private final SharedPreferences data;
    private final SharedPreferences avatar;

    public ProfilePreferences(Context context) {
        Context application = context.getApplicationContext();
        data = application.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        avatar = application.getSharedPreferences(AVATAR_FILE, Context.MODE_PRIVATE);
    }

    public String getName() { return data.getString(KEY_NAME, ""); }
    public String getHeightCm() { return data.getString(KEY_HEIGHT, ""); }
    public String getWeightKg() { return data.getString(KEY_WEIGHT, ""); }
    public String getChestCm() { return data.getString(KEY_CHEST_CM, ""); }
    public String getThighCm() { return data.getString(KEY_THIGH_CM, ""); }

    /** Uses the existing My Plan choice so the two screens share the same stored value. */
    public boolean isFemaleAvatar() {
        return avatar.getBoolean(KEY_FEMALE_AVATAR, false);
    }

    public void setFemaleAvatar(boolean female) {
        avatar.edit().putBoolean(KEY_FEMALE_AVATAR, female).apply();
    }

    // Keep old saved kg/cm values intact and convert only at the UI boundary.
    public String getWeightLbs() { return metricToDisplay(getWeightKg(), KG_PER_LB); }
    public String getHeightInches() { return metricToDisplay(getHeightCm(), CM_PER_INCH); }
    public String getChestInches() { return metricToDisplay(getChestCm(), CM_PER_INCH); }
    public String getThighInches() { return metricToDisplay(getThighCm(), CM_PER_INCH); }
    public String getTargetWeightLbs() {
        return metricToDisplay(data.getString(KEY_TARGET_WEIGHT_KG, ""), KG_PER_LB);
    }

    private static String metricToDisplay(String stored, double factor) {
        if (stored == null || stored.isEmpty()) return "";
        try {
            double value = Double.parseDouble(stored) / factor;
            if (!(!Double.isNaN(value) && !Double.isInfinite(value)) || value <= 0) return "";
            String rounded = String.format(Locale.US, "%.1f", value);
            return rounded.endsWith(".0") ? rounded.substring(0, rounded.length() - 2) : rounded;
        } catch (NumberFormatException ignored) {
            return "";
        }
    }

    private static String toMetricString(String imperial, double factor) {
        if (imperial == null || imperial.isEmpty()) return "";
        return String.format(Locale.US, "%.5f", Double.parseDouble(imperial) * factor);
    }

    /** API for the pounds/inches Profile UI. Existing kg/cm storage remains compatible. */
    public void saveDetailsImperial(String name, String pounds, String inches,
                                    String goal, String lifestyle, String targetPounds) {
        editDetailsImperial(name, pounds, inches, goal, lifestyle, targetPounds).apply();
    }

    public void saveDetailsImperial(String name, String pounds, String inches,
                                    String goal, String lifestyle, String targetPounds,
                                    String chestInches, String thighInches) {
        editDetailsImperial(name, pounds, inches, goal, lifestyle, targetPounds)
                .putString(KEY_CHEST_CM, toMetricString(chestInches, CM_PER_INCH))
                .putString(KEY_THIGH_CM, toMetricString(thighInches, CM_PER_INCH))
                .apply();
    }

    private SharedPreferences.Editor editDetailsImperial(String name, String pounds, String inches,
                                                          String goal, String lifestyle,
                                                          String targetPounds) {
        return editDetails(name, toMetricString(inches, CM_PER_INCH),
                toMetricString(pounds, KG_PER_LB), goal, lifestyle)
                .putString(KEY_TARGET_WEIGHT_KG, toMetricString(targetPounds, KG_PER_LB));
    }

    public void logWeightLbs(double pounds) {
        addWeightEntry(pounds * KG_PER_LB);
    }

    public static double kilogramsToPounds(double kilograms) {
        return kilograms / KG_PER_LB;
    }
    public String getGoal() { return data.getString(KEY_GOAL, ""); }
    public String getLifestyle() {
        String saved = data.getString(KEY_LIFESTYLE, "");
        // Older versions could store lowercase "sedentary" without a deliberate selection.
        // Treat only that legacy value as unselected. A new dropdown selection of
        // "Sedentary" (capital S) will still be preserved and displayed.
        return "sedentary".equals(saved) ? "" : saved;
    }
    public String getBeforePhotoUri() { return data.getString(KEY_BEFORE_URI, ""); }
    public String getAfterPhotoUri() { return data.getString(KEY_AFTER_URI, ""); }

    /** Backward-compatible entry point for older profile callers that do not supply height. */
    public void saveDetails(String name, String weightKg, String goal, String lifestyle) {
        saveDetails(name, getHeightCm(), weightKg, goal, lifestyle);
    }

    /** Saves metric storage values; heightCm comes before weightKg for main-branch compatibility. */
    public void saveDetails(String name, String heightCm, String weightKg,
                            String goal, String lifestyle) {
        editDetails(name, heightCm, weightKg, goal, lifestyle).apply();
    }

    private SharedPreferences.Editor editDetails(String name, String heightCm, String weightKg,
                                                  String goal, String lifestyle) {
        return data.edit()
                .putString(KEY_NAME, name)
                .putString(KEY_HEIGHT, heightCm)
                .putString(KEY_WEIGHT, weightKg)
                .putString(KEY_GOAL, goal)
                .putString(KEY_LIFESTYLE, lifestyle);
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

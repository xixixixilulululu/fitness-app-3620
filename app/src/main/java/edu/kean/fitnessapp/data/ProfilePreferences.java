package edu.kean.fitnessapp.data;

import android.content.Context;
import android.content.SharedPreferences;

/** Separate local profile storage; does not change the workout-plan preference keys. */
public final class ProfilePreferences {
    private static final String FILE = "fitness_profile_preferences";
    private static final String KEY_NAME = "profile_name";
    private static final String KEY_WEIGHT = "profile_weight_kg";
    private static final String KEY_GOAL = "profile_goal";
    private static final String KEY_LIFESTYLE = "profile_lifestyle";
    private static final String KEY_BEFORE_URI = "profile_before_photo_uri";
    private static final String KEY_AFTER_URI = "profile_after_photo_uri";

    private final SharedPreferences data;

    public ProfilePreferences(Context context) {
        data = context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public String getName() { return data.getString(KEY_NAME, ""); }
    public String getWeightKg() { return data.getString(KEY_WEIGHT, ""); }
    public String getGoal() { return data.getString(KEY_GOAL, ""); }
    public String getLifestyle() { return data.getString(KEY_LIFESTYLE, ""); }
    public String getBeforePhotoUri() { return data.getString(KEY_BEFORE_URI, ""); }
    public String getAfterPhotoUri() { return data.getString(KEY_AFTER_URI, ""); }

    public void saveDetails(String name, String weightKg, String goal, String lifestyle) {
        data.edit()
                .putString(KEY_NAME, name)
                .putString(KEY_WEIGHT, weightKg)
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
}

package edu.kean.fitnessapp.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** On-device meal journal. Uses its own preferences so existing app data is untouched. */
public final class NutritionPreferences {
    private static final String FILE = "fitness_nutrition_preferences_v1";
    private static final String ENTRIES = "meal_entries_json_v1";
    private static final String WATER = "water_by_date_json_v1";
    private static final String TARGET_CAL = "daily_calorie_target";
    private static final String TARGET_PROTEIN = "daily_protein_target";
    private static final String TARGET_CARBS = "daily_carb_target";
    private static final String TARGET_FAT = "daily_fat_target";
    private static final String TARGET_WATER = "daily_water_oz_target";

    private final SharedPreferences store;

    public NutritionPreferences(Context context) {
        store = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String dateKey(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date);
    }

    public static final class MealEntry {
        public final String id;
        public final String dateKey;
        public final long timestamp;
        public final String meal;
        public final String food;
        public final int calories;
        public final double protein;
        public final double carbs;
        public final double fat;

        public MealEntry(String id, String dateKey, long timestamp, String meal, String food,
                         int calories, double protein, double carbs, double fat) {
            this.id = id;
            this.dateKey = dateKey;
            this.timestamp = timestamp;
            this.meal = meal;
            this.food = food;
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
        }
    }

    public static final class Targets {
        public final int calories, protein, carbs, fat, water;
        public Targets(int calories, int protein, int carbs, int fat, int water) {
            this.calories = calories;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
            this.water = water;
        }
    }

    public Targets getTargets() {
        return new Targets(store.getInt(TARGET_CAL, 0), store.getInt(TARGET_PROTEIN, 0),
                store.getInt(TARGET_CARBS, 0), store.getInt(TARGET_FAT, 0),
                store.getInt(TARGET_WATER, 0));
    }

    /** A target of zero means "not set", not a recommended intake. */
    public void saveTargets(Targets goals) {
        if (goals.calories < 0 || goals.protein < 0 || goals.carbs < 0
                || goals.fat < 0 || goals.water < 0) {
            throw new IllegalArgumentException("Targets must not be negative");
        }
        store.edit().putInt(TARGET_CAL, goals.calories)
                .putInt(TARGET_PROTEIN, goals.protein)
                .putInt(TARGET_CARBS, goals.carbs).putInt(TARGET_FAT, goals.fat)
                .putInt(TARGET_WATER, goals.water).apply();
    }

    public synchronized boolean addMeal(String day, String meal, String food,
                                        int calories, double protein, double carbs, double fat) {
        if (day == null || !day.matches("\\d{4}-\\d{2}-\\d{2}")
                || meal == null || meal.trim().isEmpty()
                || food == null || food.trim().isEmpty() || food.trim().length() > 80
                || calories < 0 || calories > 10000
                || !NutritionMath.valid(protein) || protein > 1000
                || !NutritionMath.valid(carbs) || carbs > 2000
                || !NutritionMath.valid(fat) || fat > 1000) return false;
        try {
            JSONArray all = readArray();
            JSONObject item = new JSONObject();
            item.put("id", UUID.randomUUID().toString());
            item.put("day", day);
            item.put("at", System.currentTimeMillis());
            item.put("meal", meal);
            item.put("food", food.trim());
            item.put("calories", calories);
            item.put("protein", protein);
            item.put("carbs", carbs);
            item.put("fat", fat);
            all.put(item);
            store.edit().putString(ENTRIES, all.toString()).apply();
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    public synchronized List<MealEntry> getMealsForDay(String day) {
        List<MealEntry> matches = new ArrayList<>();
        JSONArray all = readArray();
        for (int i = 0; i < all.length(); i++) {
            JSONObject item = all.optJSONObject(i);
            if (item == null || !day.equals(item.optString("day", ""))) continue;
            matches.add(new MealEntry(item.optString("id", ""), day,
                    item.optLong("at", 0), item.optString("meal", ""),
                    item.optString("food", ""), item.optInt("calories", 0),
                    item.optDouble("protein", 0), item.optDouble("carbs", 0),
                    item.optDouble("fat", 0)));
        }
        Collections.reverse(matches);
        return matches;
    }

    public NutritionMath.Totals getTotals(String day) {
        NutritionMath.Totals totals = new NutritionMath.Totals();
        for (MealEntry meal : getMealsForDay(day)) {
            if (meal.calories >= 0 && NutritionMath.valid(meal.protein)
                    && NutritionMath.valid(meal.carbs) && NutritionMath.valid(meal.fat)) {
                totals.add(meal.calories, meal.protein, meal.carbs, meal.fat);
            }
        }
        return totals;
    }

    public synchronized void deleteMeal(String id) {
        JSONArray all = readArray();
        JSONArray kept = new JSONArray();
        for (int i = 0; i < all.length(); i++) {
            JSONObject item = all.optJSONObject(i);
            if (item != null && !id.equals(item.optString("id", ""))) kept.put(item);
        }
        store.edit().putString(ENTRIES, kept.toString()).apply();
    }

    public synchronized int getWaterOz(String day) {
        return readWater().optInt(day, 0);
    }

    public synchronized void changeWaterOz(String day, int delta) {
        try {
            JSONObject water = readWater();
            int current = Math.max(0, water.optInt(day, 0));
            water.put(day, Math.max(0, Math.min(10000, current + delta)));
            store.edit().putString(WATER, water.toString()).apply();
        } catch (JSONException ignored) { }
    }

    private JSONArray readArray() {
        try { return new JSONArray(store.getString(ENTRIES, "[]")); }
        catch (JSONException ignored) { return new JSONArray(); }
    }

    private JSONObject readWater() {
        try { return new JSONObject(store.getString(WATER, "{}")); }
        catch (JSONException ignored) { return new JSONObject(); }
    }
}

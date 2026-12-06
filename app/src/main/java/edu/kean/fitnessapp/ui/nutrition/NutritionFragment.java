package edu.kean.fitnessapp.ui.nutrition;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.NutritionMath;
import edu.kean.fitnessapp.data.NutritionPreferences;
import edu.kean.fitnessapp.data.ProfilePreferences;

/** Local daily food, macro and water journal; shares the app's Profile/Plan/Rewards context. */
public final class NutritionFragment extends Fragment {
    private NutritionPreferences nutrition;
    private ProfilePreferences profile;
    private AppPreferences plan;
    private final Calendar selectedDay = Calendar.getInstance();

    private TextView dayLabel, contextLabel, totalCalories, calorieGoal,
            macroLabel, waterLabel, emptyLabel;
    private ProgressBar calorieProgress;
    private LinearLayout mealsList;
    private EditText foodName, caloriesInput, proteinInput, carbsInput, fatInput;
    private Spinner mealType;
    private MaterialButton nextDay;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_nutrition, parent, false);
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        nutrition = new NutritionPreferences(requireContext());
        profile = new ProfilePreferences(requireContext());
        plan = new AppPreferences(requireContext());

        dayLabel = view.findViewById(R.id.nutrition_day);
        contextLabel = view.findViewById(R.id.nutrition_context);
        totalCalories = view.findViewById(R.id.nutrition_calories);
        calorieGoal = view.findViewById(R.id.nutrition_calorie_goal);
        macroLabel = view.findViewById(R.id.nutrition_macros);
        waterLabel = view.findViewById(R.id.nutrition_water);
        emptyLabel = view.findViewById(R.id.nutrition_empty);
        calorieProgress = view.findViewById(R.id.nutrition_calorie_progress);
        mealsList = view.findViewById(R.id.nutrition_meals_list);
        foodName = view.findViewById(R.id.nutrition_food_name);
        caloriesInput = view.findViewById(R.id.nutrition_food_calories);
        proteinInput = view.findViewById(R.id.nutrition_food_protein);
        carbsInput = view.findViewById(R.id.nutrition_food_carbs);
        fatInput = view.findViewById(R.id.nutrition_food_fat);
        mealType = view.findViewById(R.id.nutrition_meal_type);
        nextDay = view.findViewById(R.id.nutrition_next_day);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(requireContext(),
                R.array.nutrition_meal_types, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mealType.setAdapter(adapter);

        view.findViewById(R.id.nutrition_prev_day).setOnClickListener(v -> {
            selectedDay.add(Calendar.DAY_OF_YEAR, -1);
            render();
        });
        nextDay.setOnClickListener(v -> {
            if (!isToday()) selectedDay.add(Calendar.DAY_OF_YEAR, 1);
            render();
        });
        view.findViewById(R.id.nutrition_today_button).setOnClickListener(v -> {
            selectedDay.setTimeInMillis(System.currentTimeMillis());
            render();
        });
        view.findViewById(R.id.nutrition_goals_button).setOnClickListener(v -> editTargets());
        view.findViewById(R.id.nutrition_add_button).setOnClickListener(v -> addMeal());
        view.findViewById(R.id.nutrition_add_water).setOnClickListener(v -> {
            nutrition.changeWaterOz(dayKey(), 8);
            render();
        });
        view.findViewById(R.id.nutrition_remove_water).setOnClickListener(v -> {
            nutrition.changeWaterOz(dayKey(), -8);
            render();
        });
        view.findViewById(R.id.nutrition_rewards_button).setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectNavigationItem(R.id.nav_rewards);
            }
        });
    }

    @Override public void onResume() {
        super.onResume();
        if (nutrition != null) render();
    }

    private String dayKey() { return NutritionPreferences.dateKey(selectedDay.getTime()); }

    private boolean isToday() {
        return NutritionPreferences.dateKey(Calendar.getInstance().getTime()).equals(dayKey());
    }

    private void render() {
        dayLabel.setText(isToday() ? getString(R.string.nutrition_today)
                : new SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
                        .format(selectedDay.getTime()));
        nextDay.setEnabled(!isToday());

        String goal = profile.getGoal();
        String weight = profile.getWeightLbs();
        String planName = plan.hasActivePlan() ? plan.getActivePlanName()
                : getString(R.string.nutrition_no_plan);
        String profileInfo = goal == null || goal.trim().isEmpty()
                ? getString(R.string.nutrition_no_goal) : goal;
        if (weight != null && !weight.isEmpty()) profileInfo += " • " + weight + " lbs";
        contextLabel.setText(getString(R.string.nutrition_context_format,
                profileInfo, planName, plan.getRewardPoints()));

        NutritionMath.Totals totals = nutrition.getTotals(dayKey());
        NutritionPreferences.Targets targets = nutrition.getTargets();
        totalCalories.setText(getString(R.string.nutrition_calories_format, totals.calories));
        calorieGoal.setText(targets.calories > 0
                ? getString(R.string.nutrition_target_format, targets.calories)
                : getString(R.string.nutrition_goal_unset));
        calorieProgress.setProgress(NutritionMath.progress(totals.calories, targets.calories));
        macroLabel.setText(getString(R.string.nutrition_macros_format,
                NutritionMath.grams(totals.protein), NutritionMath.grams(totals.carbs),
                NutritionMath.grams(totals.fat),
                targetLabel(targets.protein), targetLabel(targets.carbs), targetLabel(targets.fat)));
        int water = nutrition.getWaterOz(dayKey());
        waterLabel.setText(getString(R.string.nutrition_water_format, water,
                targets.water > 0 ? getString(R.string.nutrition_water_goal, targets.water)
                        : getString(R.string.nutrition_goal_unset)));
        renderMeals();
    }

    private String targetLabel(int value) {
        return value > 0 ? Integer.toString(value) : "—";
    }

    private void addMeal() {
        String food = foodName.getText().toString().trim();
        Integer calories = caloriesInput.getText().toString().trim().isEmpty()
                ? null : wholeNumber(caloriesInput, 10000);
        Double protein = decimalNumber(proteinInput, 1000);
        Double carbs = decimalNumber(carbsInput, 2000);
        Double fat = decimalNumber(fatInput, 1000);
        if (food.isEmpty() || food.length() > 80 || calories == null || protein == null
                || carbs == null || fat == null) {
            Toast.makeText(requireContext(), R.string.nutrition_invalid_meal,
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (nutrition.addMeal(dayKey(), mealType.getSelectedItem().toString(), food,
                calories, protein, carbs, fat)) {
            foodName.setText("");
            caloriesInput.setText("");
            proteinInput.setText("");
            carbsInput.setText("");
            fatInput.setText("");
            render();
            Toast.makeText(requireContext(), R.string.nutrition_saved,
                    Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), R.string.nutrition_invalid_meal,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void renderMeals() {
        mealsList.removeAllViews();
        List<NutritionPreferences.MealEntry> meals = nutrition.getMealsForDay(dayKey());
        emptyLabel.setVisibility(meals.isEmpty() ? View.VISIBLE : View.GONE);
        int pad = dp(8);
        for (NutritionPreferences.MealEntry meal : meals) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(0, pad, 0, pad);

            TextView detail = new TextView(requireContext());
            detail.setText(meal.meal + " • " + meal.food + "\n" +
                    getString(R.string.nutrition_meal_summary, meal.calories,
                            NutritionMath.grams(meal.protein),
                            NutritionMath.grams(meal.carbs), NutritionMath.grams(meal.fat)));
            detail.setTextSize(14);
            detail.setTextColor(com.google.android.material.color.MaterialColors.getColor(
                    detail, com.google.android.material.R.attr.colorOnSurface));
            row.addView(detail, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            MaterialButton delete = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            delete.setText(R.string.nutrition_delete);
            delete.setTextSize(12);
            delete.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.nutrition_delete_title)
                    .setMessage(meal.food)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.nutrition_delete, (dialog, which) -> {
                        nutrition.deleteMeal(meal.id);
                        render();
                    }).show());
            row.addView(delete, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            mealsList.addView(row);
        }
    }

    private void editTargets() {
        NutritionPreferences.Targets previous = nutrition.getTargets();
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        form.setPadding(padding, dp(8), padding, dp(8));
        EditText cal = targetField(form, R.string.nutrition_goal_calories, previous.calories);
        EditText protein = targetField(form, R.string.nutrition_goal_protein, previous.protein);
        EditText carbs = targetField(form, R.string.nutrition_goal_carbs, previous.carbs);
        EditText fat = targetField(form, R.string.nutrition_goal_fat, previous.fat);
        EditText water = targetField(form, R.string.nutrition_goal_water, previous.water);

        ScrollView scroll = new ScrollView(requireContext());
        scroll.addView(form);
        // The five goal fields remain usable on small screens with the keyboard open.
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.nutrition_set_goals)
                .setMessage(R.string.nutrition_goals_explainer)
                .setView(scroll)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.nutrition_save_goals, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    Integer c = wholeNumber(cal, 10000);
                    Integer p = wholeNumber(protein, 1000);
                    Integer cb = wholeNumber(carbs, 2000);
                    Integer f = wholeNumber(fat, 1000);
                    Integer w = wholeNumber(water, 512);
                    if (c == null || p == null || cb == null || f == null || w == null) {
                        Toast.makeText(requireContext(), R.string.nutrition_invalid_goals,
                                Toast.LENGTH_LONG).show();
                        return; // Keep the dialog open for corrections.
                    }
                    nutrition.saveTargets(new NutritionPreferences.Targets(c, p, cb, f, w));
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private EditText targetField(LinearLayout parent, int hint, int initial) {
        EditText field = new EditText(requireContext());
        field.setHint(hint);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setText(initial == 0 ? "" : Integer.toString(initial));
        parent.addView(field, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return field;
    }

    private static Integer wholeNumber(EditText input, int max) {
        String raw = input.getText().toString().trim();
        if (raw.isEmpty()) return 0;
        try {
            int result = Integer.parseInt(raw);
            return result >= 0 && result <= max ? result : null;
        } catch (NumberFormatException ignored) { return null; }
    }

    private static Double decimalNumber(EditText input, double max) {
        String raw = input.getText().toString().trim();
        if (raw.isEmpty()) return 0.0;
        try {
            double value = Double.parseDouble(raw);
            return NutritionMath.valid(value) && value <= max ? value : null;
        } catch (NumberFormatException ignored) { return null; }
    }

    private int dp(float dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }
}

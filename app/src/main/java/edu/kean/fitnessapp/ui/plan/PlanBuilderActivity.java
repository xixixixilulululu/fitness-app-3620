package edu.kean.fitnessapp.ui.plan;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.LinkedHashSet;
import java.util.Set;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.ProfilePreferences;
import edu.kean.fitnessapp.logic.PlanInputValidator;
import edu.kean.fitnessapp.logic.RecommendationEngine;
import edu.kean.fitnessapp.model.PlanRecommendation;
import edu.kean.fitnessapp.model.PlanSelection;

public class PlanBuilderActivity extends AppCompatActivity {
    public static final String EXTRA_INITIAL_FOCUS = "extra_initial_focus";
    public static final String EXTRA_SELECTION = "extra_plan_selection";
    public static final String EXTRA_EDIT_ACTIVE_PLAN = "extra_edit_active_plan";
    public static final String EXTRA_RECOMMENDATION = "extra_plan_recommendation";
    private static final String STATE_STEP = "current_step";
    private static final int[] CHECKED = {android.R.attr.state_checked};
    private static final int[] DEFAULT = {};
    private static final float OPTION_TINT = 0.21f;
    private static final float CHECKED_OPTION_TINT = 0.29f;

    private final View[] stepContainers = new View[4];
    private int currentStep = 0;
    private TextView stepLabel;
    private ProgressBar progressBar;
    private MaterialButton backButton;
    private MaterialButton continueButton;
    private ScrollView scrollView;
    private boolean updatingEquipment;
    private boolean editExistingPlan;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_plan_builder);

        stepContainers[0] = findViewById(R.id.step_goal_container);
        stepContainers[1] = findViewById(R.id.step_intensity_container);
        stepContainers[2] = findViewById(R.id.step_schedule_container);
        stepContainers[3] = findViewById(R.id.step_equipment_container);
        stepLabel = findViewById(R.id.builder_step_label);
        progressBar = findViewById(R.id.builder_progress);
        backButton = findViewById(R.id.builder_back_button);
        continueButton = findViewById(R.id.builder_continue_button);
        scrollView = findViewById(R.id.builder_scroll);

        styleSectionHeadings();
        stylePlanOptions();
        setupEquipmentRules();
        editExistingPlan = getIntent().getBooleanExtra(EXTRA_EDIT_ACTIVE_PLAN, false);
        if (savedInstanceState == null) {
            PlanSelection savedPlan = editExistingPlan
                    ? new AppPreferences(this).getSavedPersonalPlanSelection() : null;
            if (savedPlan != null) {
                fillSavedAnswers(savedPlan);
            } else {
                editExistingPlan = false;
                preselectGoalFromProfile();
            }
        }
        ((TextView) findViewById(R.id.builder_title)).setText(editExistingPlan
                ? R.string.edit_current_plan : R.string.build_your_plan);

        if (savedInstanceState != null) {
            currentStep = savedInstanceState.getInt(STATE_STEP, 0);
        } else {
            int focusChipId = chipIdForFocus(getIntent().getStringExtra(EXTRA_INITIAL_FOCUS));
            if (focusChipId != View.NO_ID) {
                ChipGroup focusGroup = findViewById(R.id.focus_group);
                focusGroup.check(focusChipId);
            }
        }
        updateStep();

        findViewById(R.id.builder_close_button).setOnClickListener(v -> handleBack());
        backButton.setOnClickListener(v -> goToPreviousStep());
        continueButton.setOnClickListener(v -> handleContinue());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_STEP, currentStep);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onBackPressed() {
        handleBack();
    }

    private void handleBack() {
        if (currentStep > 0) {
            goToPreviousStep();
        } else {
            finish();
        }
    }

    private void goToPreviousStep() {
        if (currentStep > 0) {
            currentStep--;
            updateStep();
        }
    }

    private void handleContinue() {
        if (!validateCurrentStep()) {
            return;
        }
        if (currentStep < 3) {
            currentStep++;
            updateStep();
            return;
        }

        PlanSelection selection = collectSelection();
        if (!PlanInputValidator.isValid(selection)) {
            Toast.makeText(this, R.string.error_choose_equipment, Toast.LENGTH_SHORT).show();
            return;
        }
        PlanRecommendation recommendation = new RecommendationEngine().recommend(selection);
        Intent intent = new Intent(this, RecommendationActivity.class);
        intent.putExtra(EXTRA_SELECTION, selection);
        intent.putExtra(EXTRA_RECOMMENDATION, recommendation);
        intent.putExtra(EXTRA_EDIT_ACTIVE_PLAN, editExistingPlan);
        startActivity(intent);
    }

    private void updateStep() {
        for (int i = 0; i < stepContainers.length; i++) {
            stepContainers[i].setVisibility(i == currentStep ? View.VISIBLE : View.GONE);
        }
        stepLabel.setText(getString(R.string.step_format, currentStep + 1));
        progressBar.setProgress(currentStep + 1);
        backButton.setEnabled(currentStep > 0);
        continueButton.setText(currentStep == 3
                ? R.string.see_recommendation
                : R.string.continue_label);
        scrollView.post(() -> scrollView.scrollTo(0, 0));
    }

    private boolean validateCurrentStep() {
        if (currentStep == 0) {
            if (((RadioGroup) findViewById(R.id.goal_group)).getCheckedRadioButtonId() == -1) {
                return showError(R.string.error_choose_goal);
            }
            if (((ChipGroup) findViewById(R.id.focus_group)).getCheckedChipId() == View.NO_ID) {
                return showError(R.string.error_choose_focus);
            }
            if (((ChipGroup) findViewById(R.id.timeframe_group)).getCheckedChipId() == View.NO_ID) {
                return showError(R.string.error_choose_timeframe);
            }
        } else if (currentStep == 1) {
            if (((RadioGroup) findViewById(R.id.intensity_group)).getCheckedRadioButtonId() == -1) {
                return showError(R.string.error_choose_intensity);
            }
        } else if (currentStep == 2) {
            if (((ChipGroup) findViewById(R.id.days_group)).getCheckedChipId() == View.NO_ID) {
                return showError(R.string.error_choose_days);
            }
            if (((ChipGroup) findViewById(R.id.duration_group)).getCheckedChipId() == View.NO_ID) {
                return showError(R.string.error_choose_duration);
            }
        } else {
            if (((ChipGroup) findViewById(R.id.equipment_group)).getCheckedChipIds().isEmpty()) {
                return showError(R.string.error_choose_equipment);
            }
            if (((ChipGroup) findViewById(R.id.space_group)).getCheckedChipId() == View.NO_ID) {
                return showError(R.string.error_choose_space);
            }
        }
        return true;
    }

    private boolean showError(int messageRes) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show();
        return false;
    }

    private PlanSelection collectSelection() {
        String goal = goalFromId(((RadioGroup) findViewById(R.id.goal_group)).getCheckedRadioButtonId());
        String focus = focusFromId(((ChipGroup) findViewById(R.id.focus_group)).getCheckedChipId());
        int weeks = weeksFromId(((ChipGroup) findViewById(R.id.timeframe_group)).getCheckedChipId());
        String intensity = intensityFromId(((RadioGroup) findViewById(R.id.intensity_group)).getCheckedRadioButtonId());
        int days = daysFromId(((ChipGroup) findViewById(R.id.days_group)).getCheckedChipId());
        int minutes = minutesFromId(((ChipGroup) findViewById(R.id.duration_group)).getCheckedChipId());
        Set<String> equipment = equipmentFromCheckedIds(
                ((ChipGroup) findViewById(R.id.equipment_group)).getCheckedChipIds());
        String space = spaceFromId(((ChipGroup) findViewById(R.id.space_group)).getCheckedChipId());
        return new PlanSelection(goal, focus, weeks, intensity, days, minutes, equipment, space);
    }

    /** Suggest a matching plan goal without changing saved plans or user selections. */
    private void preselectGoalFromProfile() {
        RadioGroup choices = findViewById(R.id.goal_group);
        if (choices.getCheckedRadioButtonId() != -1) return;
        String profileGoal = new ProfilePreferences(this).getGoal();
        if (profileGoal.equals(getString(R.string.profile_goal_lose_weight))) {
            choices.check(R.id.goal_fat_loss);
        } else if (profileGoal.equals(getString(R.string.profile_goal_build_muscle))) {
            choices.check(R.id.goal_build_muscle);
        } else if (profileGoal.equals(getString(R.string.profile_goal_maintain_weight))
                || profileGoal.equals(getString(R.string.profile_goal_general))) {
            choices.check(R.id.goal_stay_fit);
        }
        // Gain Weight and Improve Endurance have no exact planner equivalent;
        // let the user choose instead of making an unsupported assumption.
    }


    /** Restores the saved personal-plan answers so users can change individual choices. */
    private void fillSavedAnswers(PlanSelection saved) {
        int goalId = R.id.goal_stay_fit;
        if (PlanSelection.GOAL_FAT_LOSS.equals(saved.getGoal())) goalId = R.id.goal_fat_loss;
        if (PlanSelection.GOAL_BUILD_MUSCLE.equals(saved.getGoal())) goalId = R.id.goal_build_muscle;
        ((RadioGroup) findViewById(R.id.goal_group)).check(goalId);

        int focusId = R.id.focus_full_body;
        if (PlanSelection.FOCUS_UPPER_BODY.equals(saved.getFocusArea())) focusId = R.id.focus_upper_body;
        if (PlanSelection.FOCUS_LOWER_BODY.equals(saved.getFocusArea())) focusId = R.id.focus_lower_body;
        if (PlanSelection.FOCUS_CORE.equals(saved.getFocusArea())) focusId = R.id.focus_core;
        if (PlanSelection.FOCUS_CARDIO.equals(saved.getFocusArea())) focusId = R.id.focus_cardio;
        ((ChipGroup) findViewById(R.id.focus_group)).check(focusId);

        int weekId = R.id.weeks_4;
        if (saved.getTimeframeWeeks() == 2) weekId = R.id.weeks_2;
        if (saved.getTimeframeWeeks() == 6) weekId = R.id.weeks_6;
        if (saved.getTimeframeWeeks() == 8) weekId = R.id.weeks_8;
        ((ChipGroup) findViewById(R.id.timeframe_group)).check(weekId);

        int intensityId = R.id.intensity_moderate;
        if (PlanSelection.INTENSITY_LOW.equals(saved.getIntensity())) intensityId = R.id.intensity_low;
        if (PlanSelection.INTENSITY_HIGH.equals(saved.getIntensity())) intensityId = R.id.intensity_high;
        ((RadioGroup) findViewById(R.id.intensity_group)).check(intensityId);

        int dayId = R.id.days_4;
        if (saved.getDaysPerWeek() == 2) dayId = R.id.days_2;
        if (saved.getDaysPerWeek() == 3) dayId = R.id.days_3;
        if (saved.getDaysPerWeek() == 5) dayId = R.id.days_5;
        if (saved.getDaysPerWeek() == 6) dayId = R.id.days_6;
        ((ChipGroup) findViewById(R.id.days_group)).check(dayId);

        int durationId = R.id.minutes_30;
        if (saved.getSessionMinutes() == 15) durationId = R.id.minutes_15;
        if (saved.getSessionMinutes() == 45) durationId = R.id.minutes_45;
        if (saved.getSessionMinutes() == 60) durationId = R.id.minutes_60;
        ((ChipGroup) findViewById(R.id.duration_group)).check(durationId);

        Set<String> equipment = saved.getEquipment();
        if (equipment.contains(PlanSelection.EQUIPMENT_NONE)) {
            ((Chip) findViewById(R.id.equipment_none)).setChecked(true);
        } else {
            ((Chip) findViewById(R.id.equipment_mat)).setChecked(
                    equipment.contains(PlanSelection.EQUIPMENT_MAT));
            ((Chip) findViewById(R.id.equipment_bands)).setChecked(
                    equipment.contains(PlanSelection.EQUIPMENT_BANDS));
            ((Chip) findViewById(R.id.equipment_dumbbells)).setChecked(
                    equipment.contains(PlanSelection.EQUIPMENT_DUMBBELLS));
        }

        int spaceId = R.id.space_dorm;
        if (PlanSelection.SPACE_SMALL_ROOM.equals(saved.getSpace())) spaceId = R.id.space_small_room;
        if (PlanSelection.SPACE_LARGE.equals(saved.getSpace())) spaceId = R.id.space_large;
        ((ChipGroup) findViewById(R.id.space_group)).check(spaceId);
    }

    private void styleSectionHeadings() {
        Typeface headingFont = Typeface.DEFAULT_BOLD;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            headingFont = Typeface.create(Typeface.DEFAULT, 800, false);
        }
        int[] headingIds = {R.id.builder_goal_heading, R.id.builder_focus_heading,
                R.id.builder_timeframe_heading, R.id.builder_days_heading,
                R.id.builder_duration_heading, R.id.builder_equipment_heading,
                R.id.builder_space_heading};
        for (int headingId : headingIds) {
            TextView heading = findViewById(headingId);
            heading.setTypeface(headingFont);
        }
    }

    private void stylePlanOptions() {
        int[] groups = {R.id.focus_group, R.id.timeframe_group, R.id.days_group,
                R.id.duration_group, R.id.equipment_group, R.id.space_group};
        for (int groupId : groups) {
            ChipGroup group = findViewById(groupId);
            for (int index = 0; index < group.getChildCount(); index++) {
                Chip chip = (Chip) group.getChildAt(index);
                int accent = chip.getChipIconTint().getDefaultColor();
                int checkedAccent = ColorUtils.blendARGB(accent, Color.BLACK, 0.12f);
                chip.setChipBackgroundColor(optionStateColors(
                        optionFill(accent, OPTION_TINT), optionFill(accent, CHECKED_OPTION_TINT)));
                chip.setChipIconTint(optionStateColors(accent, checkedAccent));
                chip.setChipStrokeColor(optionStateColors(Color.TRANSPARENT, checkedAccent));
                chip.setChipStrokeWidthResource(R.dimen.stroke_width);
                chip.setRippleColor(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, 48)));
            }
        }

        styleRadioOption(R.id.goal_fat_loss, R.color.plan_icon_peach);
        styleRadioOption(R.id.goal_build_muscle, R.color.plan_icon_periwinkle);
        styleRadioOption(R.id.goal_stay_fit, R.color.plan_icon_rose);
        styleRadioOption(R.id.intensity_low, R.color.plan_icon_mint);
        styleRadioOption(R.id.intensity_moderate, R.color.plan_icon_sky);
        styleRadioOption(R.id.intensity_high, R.color.plan_icon_blush);
    }

    private void styleRadioOption(int id, int accentResource) {
        RadioButton option = findViewById(id);
        int accent = ContextCompat.getColor(this, accentResource);
        StateListDrawable fill = new StateListDrawable();
        fill.addState(CHECKED, roundedOptionFill(optionFill(accent, CHECKED_OPTION_TINT)));
        fill.addState(DEFAULT, roundedOptionFill(optionFill(accent, OPTION_TINT)));
        option.setBackground(new RippleDrawable(
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, 48)), fill, null));
    }

    private GradientDrawable roundedOptionFill(int color) {
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(color);
        fill.setCornerRadius(getResources().getDimension(R.dimen.button_radius));
        return fill;
    }

    private static int optionFill(int accent, float tint) {
        return ColorUtils.blendARGB(Color.WHITE, accent, tint);
    }

    private static ColorStateList optionStateColors(int normal, int checked) {
        return new ColorStateList(new int[][]{CHECKED, DEFAULT}, new int[]{checked, normal});
    }

    private void setupEquipmentRules() {
        Chip none = findViewById(R.id.equipment_none);
        Chip mat = findViewById(R.id.equipment_mat);
        Chip bands = findViewById(R.id.equipment_bands);
        Chip dumbbells = findViewById(R.id.equipment_dumbbells);

        none.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!isChecked || updatingEquipment) return;
            updatingEquipment = true;
            mat.setChecked(false);
            bands.setChecked(false);
            dumbbells.setChecked(false);
            updatingEquipment = false;
        });

        View.OnClickListener actualEquipmentClick = v -> {
            Chip chip = (Chip) v;
            if (chip.isChecked() && !updatingEquipment) {
                updatingEquipment = true;
                none.setChecked(false);
                updatingEquipment = false;
            }
        };
        mat.setOnClickListener(actualEquipmentClick);
        bands.setOnClickListener(actualEquipmentClick);
        dumbbells.setOnClickListener(actualEquipmentClick);
    }

    private String goalFromId(int id) {
        if (id == R.id.goal_fat_loss) return PlanSelection.GOAL_FAT_LOSS;
        if (id == R.id.goal_build_muscle) return PlanSelection.GOAL_BUILD_MUSCLE;
        return PlanSelection.GOAL_STAY_FIT;
    }

    private String focusFromId(int id) {
        if (id == R.id.focus_upper_body) return PlanSelection.FOCUS_UPPER_BODY;
        if (id == R.id.focus_lower_body) return PlanSelection.FOCUS_LOWER_BODY;
        if (id == R.id.focus_core) return PlanSelection.FOCUS_CORE;
        if (id == R.id.focus_cardio) return PlanSelection.FOCUS_CARDIO;
        return PlanSelection.FOCUS_FULL_BODY;
    }

    private int chipIdForFocus(@Nullable String focus) {
        if (PlanSelection.FOCUS_UPPER_BODY.equals(focus)) return R.id.focus_upper_body;
        if (PlanSelection.FOCUS_LOWER_BODY.equals(focus)) return R.id.focus_lower_body;
        if (PlanSelection.FOCUS_CORE.equals(focus)) return R.id.focus_core;
        if (PlanSelection.FOCUS_CARDIO.equals(focus)) return R.id.focus_cardio;
        if (PlanSelection.FOCUS_FULL_BODY.equals(focus)) return R.id.focus_full_body;
        return View.NO_ID;
    }

    private int weeksFromId(int id) {
        if (id == R.id.weeks_2) return 2;
        if (id == R.id.weeks_6) return 6;
        if (id == R.id.weeks_8) return 8;
        return 4;
    }

    private String intensityFromId(int id) {
        if (id == R.id.intensity_low) return PlanSelection.INTENSITY_LOW;
        if (id == R.id.intensity_high) return PlanSelection.INTENSITY_HIGH;
        return PlanSelection.INTENSITY_MODERATE;
    }

    private int daysFromId(int id) {
        if (id == R.id.days_2) return 2;
        if (id == R.id.days_3) return 3;
        if (id == R.id.days_5) return 5;
        if (id == R.id.days_6) return 6;
        return 4;
    }

    private int minutesFromId(int id) {
        if (id == R.id.minutes_15) return 15;
        if (id == R.id.minutes_45) return 45;
        if (id == R.id.minutes_60) return 60;
        return 30;
    }

    private Set<String> equipmentFromCheckedIds(java.util.List<Integer> ids) {
        Set<String> values = new LinkedHashSet<>();
        for (int id : ids) {
            if (id == R.id.equipment_none) values.add(PlanSelection.EQUIPMENT_NONE);
            if (id == R.id.equipment_mat) values.add(PlanSelection.EQUIPMENT_MAT);
            if (id == R.id.equipment_bands) values.add(PlanSelection.EQUIPMENT_BANDS);
            if (id == R.id.equipment_dumbbells) values.add(PlanSelection.EQUIPMENT_DUMBBELLS);
        }
        return values;
    }

    private String spaceFromId(int id) {
        if (id == R.id.space_small_room) return PlanSelection.SPACE_SMALL_ROOM;
        if (id == R.id.space_large) return PlanSelection.SPACE_LARGE;
        return PlanSelection.SPACE_DORM;
    }
}

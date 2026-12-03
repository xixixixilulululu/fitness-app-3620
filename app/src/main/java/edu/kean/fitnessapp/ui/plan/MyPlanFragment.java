package edu.kean.fitnessapp.ui.plan;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.ChipGroup;

import java.util.Locale;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.MusicPlanPreferences;
import edu.kean.fitnessapp.data.ProfilePreferences;
import edu.kean.fitnessapp.model.PlanExercise;
import edu.kean.fitnessapp.model.PlanSelection;
import edu.kean.fitnessapp.ui.plan.MuscleExercisePicker.Region;

public class MyPlanFragment extends Fragment {
    private static final String AVATAR_PREFERENCES = "fitness_avatar_preferences";
    private static final String KEY_FEMALE_AVATAR = "female_avatar";
    private static final String STATE_AVATAR_FOCUS = "avatar_focus";
    private static final String STATE_AVATAR_ROTATION = "avatar_rotation";
    private static final String STATE_EXERCISE_REGION = "exercise_region";
    private static final String STATE_EXERCISE_MUSCLE = "exercise_muscle";
    private static final String STATE_CALENDAR_DATE = "calendar_date";

    private AppPreferences preferences;
    private MusicPlanPreferences musicPlan;
    private ProfilePreferences profile;
    private TextView planName;
    private TextView planSummary;
    private TextView selectedMusic;
    private View editPlanButton;
    private WorkoutAvatarView avatar;
    private ChipGroup avatarFocus;
    private TextView armExercisesButton;
    private TextView legExercisesButton;
    private TextView trainingProgress;
    private MuscleExercisePicker muscleExercisePicker;
    private TextView editMeasurements;
    private MyPlanCalendarView calendar;
    private DatePickerDialog exerciseDateDialog;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_my_plan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        preferences = new AppPreferences(requireContext());
        musicPlan = new MusicPlanPreferences(requireContext());
        profile = new ProfilePreferences(requireContext());
        planName = view.findViewById(R.id.my_plan_name);
        planSummary = view.findViewById(R.id.my_plan_summary);
        selectedMusic = view.findViewById(R.id.selected_music_text);
        editPlanButton = view.findViewById(R.id.edit_plan_button);
        editPlanButton.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PlanBuilderActivity.class);
            intent.putExtra(PlanBuilderActivity.EXTRA_EDIT_ACTIVE_PLAN, true);
            startActivity(intent);
        });
        avatar = view.findViewById(R.id.workout_avatar);
        avatarFocus = view.findViewById(R.id.workout_avatar_focus);
        armExercisesButton = view.findViewById(R.id.arm_exercises_button);
        legExercisesButton = view.findViewById(R.id.leg_exercises_button);
        trainingProgress = view.findViewById(R.id.avatar_training_progress);
        muscleExercisePicker = view.findViewById(R.id.muscle_exercise_picker);
        editMeasurements = view.findViewById(R.id.workout_avatar_edit_measurements);
        calendar = view.findViewById(R.id.my_plan_calendar);
        initializeAvatarStyle(view.findViewById(R.id.workout_avatar_style));

        avatar.setOnFocusSelectedListener(this::selectAvatarFocus);
        avatar.setOnArmSelectedListener(() -> openMuscleExercises(Region.ARM));
        avatar.setOnLegSelectedListener(() -> openMuscleExercises(Region.LEG));
        avatarFocus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            String focus = getAvatarFocus();
            avatar.setSelectedFocus(focus);
            Region region = muscleExercisePicker.getRegion();
            if (region != null && !focusForRegion(region).equals(focus)) closeMuscleExercises();
        });
        armExercisesButton.setOnClickListener(v -> toggleMuscleExercises(Region.ARM));
        legExercisesButton.setOnClickListener(v -> toggleMuscleExercises(Region.LEG));
        muscleExercisePicker.setListener(new MuscleExercisePicker.Listener() {
            @Override
            public void onMuscleSelected(PlanExercise.Muscle muscle) {
                avatar.setHighlightedMuscle(muscle);
                boolean rear = muscle == PlanExercise.Muscle.TRICEPS
                        || muscle == PlanExercise.Muscle.HAMSTRINGS
                        || muscle == PlanExercise.Muscle.CALVES;
                avatar.setRotationDegrees(rear ? 158f : -18f);
            }

            @Override
            public void onExerciseSelected(PlanExercise exercise) {
                chooseExerciseDate(exercise);
            }
        });
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(STATE_CALENDAR_DATE)) {
                calendar.restoreDate(savedInstanceState.getLong(STATE_CALENDAR_DATE));
            }
            avatarFocus.check(savedInstanceState.getInt(STATE_AVATAR_FOCUS, View.NO_ID));
            if (savedInstanceState.containsKey(STATE_AVATAR_ROTATION)) {
                avatar.setRotationDegrees(savedInstanceState.getFloat(STATE_AVATAR_ROTATION));
            }
            String regionName = savedInstanceState.getString(STATE_EXERCISE_REGION);
            String muscleName = savedInstanceState.getString(STATE_EXERCISE_MUSCLE);
            if (regionName != null) {
                Region region = Region.valueOf(regionName);
                PlanExercise.Muscle muscle = muscleName == null ? null
                        : PlanExercise.Muscle.valueOf(muscleName);
                showMuscleExercises(region, muscle);
            }
        }

        editMeasurements.setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectNavigationItem(R.id.nav_profile);
            }
        });
        view.findViewById(R.id.build_plan_button).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PlanBuilderActivity.class);
            String focus = getAvatarFocus();
            if (focus != null) {
                intent.putExtra(PlanBuilderActivity.EXTRA_INITIAL_FOCUS, focus);
            }
            startActivity(intent);
        });
        view.findViewById(R.id.trainer_plans_button).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), TrainerPlansActivity.class)));
        view.findViewById(R.id.music_button).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), MusicActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (preferences != null) {
            refresh();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (getView() != null) {
            outState.putInt(STATE_AVATAR_FOCUS, avatarFocus.getCheckedChipId());
            outState.putFloat(STATE_AVATAR_ROTATION, avatar.getRotationDegrees());
            Region region = muscleExercisePicker.getRegion();
            if (region != null) {
                outState.putString(STATE_EXERCISE_REGION, region.name());
                PlanExercise.Muscle muscle = muscleExercisePicker.selectedMuscle();
                if (muscle != null) outState.putString(STATE_EXERCISE_MUSCLE, muscle.name());
            }
            outState.putLong(STATE_CALENDAR_DATE, calendar.selectedDateMillis());
        }
    }

    @Override
    public void onDestroyView() {
        if (exerciseDateDialog != null) exerciseDateDialog.dismiss();
        super.onDestroyView();
    }

    private void initializeAvatarStyle(ChipGroup styles) {
        SharedPreferences savedStyle = requireContext().getSharedPreferences(
                AVATAR_PREFERENCES, Context.MODE_PRIVATE);
        boolean female = savedStyle.getBoolean(KEY_FEMALE_AVATAR, false);
        styles.check(female ? R.id.workout_avatar_female : R.id.workout_avatar_male);
        avatar.setAvatarStyle(female ? WorkoutAvatarView.AvatarStyle.FEMALE
                : WorkoutAvatarView.AvatarStyle.MALE);
        styles.setOnCheckedStateChangeListener((group, checkedIds) -> {
            boolean femaleSelected = group.getCheckedChipId() == R.id.workout_avatar_female;
            avatar.setAvatarStyle(femaleSelected ? WorkoutAvatarView.AvatarStyle.FEMALE
                    : WorkoutAvatarView.AvatarStyle.MALE);
            savedStyle.edit().putBoolean(KEY_FEMALE_AVATAR, femaleSelected).apply();
        });
    }

    private void toggleMuscleExercises(Region region) {
        if (muscleExercisePicker.getRegion() == region) closeMuscleExercises();
        else openMuscleExercises(region);
    }

    private void openMuscleExercises(Region region) {
        selectAvatarFocus(focusForRegion(region));
        if (muscleExercisePicker.getRegion() != region) showMuscleExercises(region, null);
        View muscleChoices = muscleExercisePicker.findViewById(R.id.muscle_choices);
        muscleChoices.post(() -> {
            Rect bounds = new Rect();
            muscleChoices.getDrawingRect(bounds);
            muscleChoices.requestRectangleOnScreen(bounds, false);
        });
    }

    private String focusForRegion(Region region) {
        return region == Region.ARM ? PlanSelection.FOCUS_UPPER_BODY : PlanSelection.FOCUS_LOWER_BODY;
    }

    private void showMuscleExercises(Region region, @Nullable PlanExercise.Muscle muscle) {
        muscleExercisePicker.show(region, muscle);
        avatar.setHighlightedMuscle(muscle);
        updateMuscleButtons(region);
    }

    private void closeMuscleExercises() {
        muscleExercisePicker.hide();
        avatar.setHighlightedMuscle(null);
        updateMuscleButtons(null);
    }

    private void updateMuscleButtons(@Nullable Region region) {
        armExercisesButton.setText(region == Region.ARM
                ? R.string.arm_exercises_close : R.string.arm_exercises_open);
        legExercisesButton.setText(region == Region.LEG
                ? R.string.leg_exercises_close : R.string.leg_exercises_open);
    }

    private void chooseExerciseDate(PlanExercise exercise) {
        exerciseDateDialog = MyPlanDatePicker.show(requireContext(), calendar.selectedDateMillis(),
                R.string.arm_exercise_choose_date, dateMillis -> {
                    boolean added = calendar.addExercise(dateMillis, exercise);
                    refreshPlanSummary();
                    Toast.makeText(requireContext(), added ? R.string.arm_exercise_added
                            : R.string.arm_exercise_already_added, Toast.LENGTH_SHORT).show();
                    revealCalendar();
                });
        exerciseDateDialog.setOnDismissListener(dialog -> exerciseDateDialog = null);
    }

    private void revealCalendar() {
        ScrollView scroll = (ScrollView) getView();
        if (scroll == null) return;
        calendar.post(() -> {
            if (!calendar.isAttachedToWindow()) return;
            Rect bounds = new Rect();
            calendar.getDrawingRect(bounds);
            scroll.offsetDescendantRectToMyCoords(calendar, bounds);
            scroll.smoothScrollTo(0, bounds.top - getResources().getDimensionPixelSize(R.dimen.space_sm));
        });
    }

    private void selectAvatarFocus(String focus) {
        if (PlanSelection.FOCUS_UPPER_BODY.equals(focus)) {
            avatarFocus.check(R.id.workout_avatar_upper);
        } else if (PlanSelection.FOCUS_CORE.equals(focus)) {
            avatarFocus.check(R.id.workout_avatar_core);
        } else if (PlanSelection.FOCUS_LOWER_BODY.equals(focus)) {
            avatarFocus.check(R.id.workout_avatar_lower);
        }
    }

    @Nullable
    private String getAvatarFocus() {
        int selected = avatarFocus.getCheckedChipId();
        if (selected == R.id.workout_avatar_upper) return PlanSelection.FOCUS_UPPER_BODY;
        if (selected == R.id.workout_avatar_core) return PlanSelection.FOCUS_CORE;
        if (selected == R.id.workout_avatar_lower) return PlanSelection.FOCUS_LOWER_BODY;
        return null;
    }

    private void refresh() {
        // Preset trainer routines are read-only; only personal plans can be edited.
        editPlanButton.setVisibility(preferences.hasActivePlan()
                && AppPreferences.SOURCE_PERSONAL.equals(preferences.getPlanSource())
                && preferences.getSavedPersonalPlanSelection() != null
                ? View.VISIBLE : View.GONE);
        String height = profile.getHeightCm();
        String weight = profile.getWeightKg();
        avatar.setMeasurements(height, weight);
        int trainingLevel = preferences.getAvatarTrainingLevel();
        avatar.setTrainingLevel(trainingLevel);
        trainingProgress.setText(trainingLevel == 0 ? getString(R.string.avatar_training_start)
                : getString(R.string.avatar_training_week, trainingLevel));
        editMeasurements.setText(height.isEmpty() || weight.isEmpty()
                ? R.string.workout_avatar_add_measurements
                : R.string.workout_avatar_edit_measurements);

        refreshPlanSummary();
        calendar.refresh();

        String musicTitle = preferences.getSelectedMusicTitle();
        if (musicTitle.isEmpty()) {
            selectedMusic.setVisibility(View.GONE);
        } else {
            selectedMusic.setText(getString(R.string.selected_music_format, musicTitle));
            selectedMusic.setVisibility(View.VISIBLE);
        }
    }

    private void refreshPlanSummary() {
        if (preferences.hasActivePlan()) {
            planName.setText(preferences.getActivePlanName());
            String summary = getString(
                    R.string.plan_summary_format,
                    preferences.getDaysPerWeek(),
                    preferences.getSessionMinutes(),
                    displayIntensity(preferences.getIntensity())
            );
            if (AppPreferences.SOURCE_TRAINER.equals(preferences.getPlanSource())
                    && !preferences.getTrainerName().isEmpty()) {
                summary = getString(R.string.trainer_summary_format, preferences.getTrainerName(), summary);
            }
            planSummary.setText(summary);
        } else if (calendar.hasScheduledExercises()) {
            planName.setText(R.string.my_plan_calendar_exercises_title);
            planSummary.setText(R.string.my_plan_calendar_exercises_summary);
        } else if (preferences.hasScheduledTrainerVideos()) {
            planName.setText(R.string.my_plan_calendar_videos_only_title);
            planSummary.setText(R.string.my_plan_calendar_videos_only_summary);
        } else if (musicPlan.hasPlanEntries()) {
            planName.setText(R.string.music_title);
            planSummary.setText(R.string.music_plan_summary);
        } else {
            planName.setText(R.string.no_active_plan);
            planSummary.setText(R.string.no_active_plan_detail);
        }
    }

    private String displayIntensity(String value) {
        String lower = value == null ? "" : value.toLowerCase(Locale.US);
        if (lower.isEmpty()) return "Moderate";
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}

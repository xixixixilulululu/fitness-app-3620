package edu.kean.fitnessapp.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.util.TypedValue;
import java.text.SimpleDateFormat;
import java.util.Date;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;
import java.util.List;
import java.util.Collections;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.ProfilePreferences;
import edu.kean.fitnessapp.data.PlanRepository;
import edu.kean.fitnessapp.data.TrainerRepository;
import edu.kean.fitnessapp.model.TrainerPlan;
import edu.kean.fitnessapp.model.WorkoutPlan;

public class HomeFragment extends Fragment {
    private AppPreferences preferences;
    private TextView homeTitle;
    private TextView homeProfileSummary;
    private TextView goalProgressText;
    private TextView activitySummaryText;
    private TextView recentHistoryText;
    private TextView planName;
    private TextView planSummary;
    private TextView workoutName;
    private TextView progressText;
    private ProgressBar progressBar;
    private MaterialButton completeButton;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        preferences = new AppPreferences(requireContext());
        homeTitle = view.findViewById(R.id.home_title_text);
        homeProfileSummary = view.findViewById(R.id.home_profile_summary);
        goalProgressText = view.findViewById(R.id.home_goal_progress);
        activitySummaryText = view.findViewById(R.id.home_activity_summary);
        recentHistoryText = view.findViewById(R.id.home_recent_history);
        view.findViewById(R.id.home_view_history_button).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), WorkoutHistoryActivity.class)));
        planName = view.findViewById(R.id.home_plan_name);
        planSummary = view.findViewById(R.id.home_plan_summary);
        workoutName = view.findViewById(R.id.home_workout_name);
        progressText = view.findViewById(R.id.home_progress_text);
        progressBar = view.findViewById(R.id.home_progress_bar);
        completeButton = view.findViewById(R.id.home_complete_button);

        view.findViewById(R.id.home_open_plan_button).setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectNavigationItem(R.id.nav_my_plan);
            }
        });

        view.findViewById(R.id.home_open_profile_button).setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectNavigationItem(R.id.nav_profile);
            }
        });

        completeButton.setOnClickListener(v -> showCompletionDialog());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (preferences != null) {
            refresh();
        }
    }

    private void refresh() {
        ProfilePreferences profile = new ProfilePreferences(requireContext());
        String name = profile.getName();
        homeTitle.setText(name.isEmpty() ? getString(R.string.home_title)
                : getString(R.string.home_greeting, name));

        String weight = profile.getWeightLbs();
        String height = profile.getHeightInches();
        String goal = profile.getGoal();
        // Legacy profile versions stored freeform text (sometimes a number) as the goal.
        // Only display values supported by the current Profile dropdown.
        boolean knownGoal = false;
        for (String option : getResources().getStringArray(R.array.profile_goal_options)) {
            if (option.equals(goal)) {
                knownGoal = true;
                break;
            }
        }
        if (!knownGoal) goal = "";
        String target = profile.getTargetWeightLbs();
        String lifestyle = profile.getLifestyle();
        StringBuilder summary = new StringBuilder();
        if (!weight.isEmpty()) {
            summary.append(getString(R.string.home_profile_weight, weight));
        }
        if (!height.isEmpty()) {
            if (summary.length() > 0) summary.append("  •  ");
            summary.append(getString(R.string.home_profile_height, height));
        }
        if (!goal.isEmpty()) {
            if (summary.length() > 0) summary.append("  •  ");
            summary.append(getString(R.string.home_profile_goal, goal));
        }
        if (!target.isEmpty()) {
            if (summary.length() > 0) summary.append("  •  ");
            summary.append(getString(R.string.home_profile_target_weight, target));
        }
        if (!lifestyle.isEmpty()) {
            if (summary.length() > 0) summary.append("  •  ");
            summary.append(lifestyle);
        }
        homeProfileSummary.setText(summary.length() == 0
                ? getString(R.string.home_profile_empty) : summary.toString());
        updateWeightGoalProgress(goal, weight, target);
        activitySummaryText.setText(getString(R.string.home_activity_summary,
                preferences.getCompletedWorkouts(), preferences.getRewardPoints(),
                preferences.getStreakDays()));
        refreshHistoryPreview();
        if (!preferences.hasActivePlan()) {
            planName.setText(R.string.no_active_plan);
            planSummary.setText(R.string.no_active_plan_detail);
            workoutName.setText(R.string.workout_ready);
            completeButton.setEnabled(false);
            completeButton.setText(R.string.complete_workout);
            progressText.setText(getString(R.string.weekly_progress_format, 0, 0));
            progressBar.setMax(1);
            progressBar.setProgress(0);
            return;
        }

        int days = preferences.getDaysPerWeek();
        int minutes = preferences.getSessionMinutes();
        String intensity = displayIntensity(preferences.getIntensity());
        int weeklyCompleted = Math.min(
                preferences.getWeeklyCompletedWorkouts(),
                Math.max(1, days)
        );

        planName.setText(preferences.getActivePlanName());
        planSummary.setText(getString(R.string.plan_summary_format, days, minutes, intensity));
        workoutName.setText(resolveWorkoutTitle(minutes));
        progressText.setText(getString(R.string.weekly_progress_format, weeklyCompleted, days));
        progressBar.setMax(Math.max(1, days));
        progressBar.setProgress(weeklyCompleted);

        boolean completedToday = preferences.hasCompletedToday();
        completeButton.setEnabled(!completedToday);
        completeButton.setText(completedToday ? R.string.completed_today : R.string.complete_workout);
    }

    private void showCompletionDialog() {
        if (!preferences.hasActivePlan() || preferences.hasCompletedToday()) return;
        EditText noteInput = new EditText(requireContext());
        noteInput.setHint(R.string.workout_diary_note_hint);
        noteInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        noteInput.setMinLines(2);
        noteInput.setMaxLines(4);
        noteInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(350)});

        LinearLayout container = new LinearLayout(requireContext());
        int padding = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 20,
                getResources().getDisplayMetrics());
        container.setPadding(padding, 0, padding, 0);
        container.addView(noteInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Record the displayed workout title before advancing the plan to the next session.
        String currentTitle = workoutName.getText().toString();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.workout_diary_complete_title)
                .setMessage(R.string.workout_diary_complete_message)
                .setView(container)
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> {})
                .setPositiveButton(R.string.workout_diary_save_completion, (dialog, which) -> {
                    boolean completed = preferences.completeWorkout(currentTitle,
                            noteInput.getText().toString());
                    Toast.makeText(requireContext(), completed
                            ? R.string.workout_completed_message
                            : R.string.already_completed_today, Toast.LENGTH_SHORT).show();
                    refresh();
                }).show();
    }

    private void refreshHistoryPreview() {
        List<AppPreferences.WorkoutEntry> entries = preferences.getWorkoutHistory();
        if (entries.isEmpty()) {
            recentHistoryText.setText(R.string.workout_diary_empty);
            return;
        }
        SimpleDateFormat format = new SimpleDateFormat("MMM d", Locale.getDefault());
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < Math.min(3, entries.size()); i++) {
            AppPreferences.WorkoutEntry entry = entries.get(i);
            if (i > 0) summary.append("\n\n");
            summary.append(format.format(new Date(entry.timestamp)))
                    .append("  •  ")
                    .append(entry.workoutName.isEmpty() ? entry.planName : entry.workoutName);
            if (!entry.note.isEmpty()) {
                summary.append("\n").append(entry.note);
            }
        }
        recentHistoryText.setText(summary.toString());
    }

    /** Display a meaningful difference to the target, not a fabricated percent complete. */
    private void updateWeightGoalProgress(String goal, String currentLbs, String targetLbs) {
        goalProgressText.setVisibility(View.GONE);
        boolean isLose = goal.equals(getString(R.string.profile_goal_lose_weight));
        boolean isGain = goal.equals(getString(R.string.profile_goal_gain_weight));
        boolean isMaintain = goal.equals(getString(R.string.profile_goal_maintain_weight));
        if ((!isLose && !isGain && !isMaintain)
                || currentLbs.isEmpty() || targetLbs.isEmpty()) return;

        try {
            double current = Double.parseDouble(currentLbs);
            double target = Double.parseDouble(targetLbs);
            if (Double.isNaN(current) || Double.isInfinite(current) || current <= 0
                    || Double.isNaN(target) || Double.isInfinite(target) || target <= 0) return;

            double difference = Math.abs(current - target);
            int message;
            if (difference < 0.05 || (isLose && current < target)
                    || (isGain && current > target)) {
                goalProgressText.setText(R.string.home_goal_target_reached);
            } else {
                if (isLose) message = R.string.home_goal_to_lose;
                else if (isGain) message = R.string.home_goal_to_gain;
                else message = R.string.home_goal_to_maintain;
                goalProgressText.setText(getString(message, difference));
            }
            goalProgressText.setVisibility(View.VISIBLE);
        } catch (NumberFormatException ignored) {
            // Older saved measurements should not crash Home.
        }
    }

    private String resolveWorkoutTitle(int minutes) {
        List<String> sequence = Collections.emptyList();
        String planId = preferences.getActivePlanId();

        if (AppPreferences.SOURCE_TRAINER.equals(preferences.getPlanSource())) {
            TrainerPlan plan = TrainerRepository.findById(planId);
            if (plan != null) {
                sequence = plan.getWorkoutSequence();
            }
        } else {
            WorkoutPlan plan = PlanRepository.findById(planId);
            if (plan != null) {
                sequence = plan.getWorkoutSequence();
            }
        }

        if (sequence.isEmpty()) {
            return getString(
                    R.string.workout_session_format,
                    preferences.getActivePlanName(),
                    preferences.getCurrentWorkoutIndex() + 1
            );
        }

        int index = preferences.getCurrentWorkoutIndex() % sequence.size();
        return getString(R.string.workout_detail_format, sequence.get(index), minutes);
    }

    private String displayIntensity(String value) {
        String lower = value == null ? "" : value.toLowerCase(Locale.US);
        if (lower.isEmpty()) {
            return "Moderate";
        }
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}

package edu.kean.fitnessapp.ui.home;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.TextView;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.ExerciseTemplateRepository;

/** Records sets, workout duration and notes through the existing AppPreferences diary. */
public final class WorkoutTrackerActivity extends AppCompatActivity {
    public static final String EXTRA_WORKOUT_TITLE = "workout_title";
    public static final String EXTRA_PLAN_ID = "plan_id";
    public static final String EXTRA_WORKOUT_INDEX = "workout_index";

    private static final String STATE_CHECKS = "checked_sets";
    private static final String STATE_ACTUAL = "actual_values";
    private static final String STATE_ELAPSED = "elapsed_ms";
    private static final String STATE_RUNNING = "running";
    private static final String STATE_REST_END = "rest_end";

    private AppPreferences preferences;
    private String planId;
    private int workoutIndex;
    private String workoutTitle;
    private final List<CheckBox> setChecks = new ArrayList<>();
    private final List<EditText> actualInputs = new ArrayList<>();
    private final List<String> actualUnits = new ArrayList<>();
    private List<ExerciseTemplateRepository.Exercise> exercises;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView elapsedText;
    private TextView restText;
    private TextView progressText;
    private ProgressBar progressBar;
    private MaterialButton timerButton;
    private MaterialButton completeButton;
    private EditText noteInput;
    private boolean timerRunning;
    private long elapsedOnPause;
    private long stopwatchStart;
    private long restEnd;

    private final Runnable tick = this::onTimerTick;

    private void onTimerTick() {
        updateTimers();
        if (timerRunning || restEnd > 0) {
            handler.postDelayed(tick, 250);
        }
    }

    // Named listener avoids the anonymous inner class that the old D8 compiler failed on.
    private static final class ProgressWatcher implements TextWatcher {
        private final WorkoutTrackerActivity activity;

        ProgressWatcher(WorkoutTrackerActivity activity) {
            this.activity = activity;
        }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
            activity.updateProgress();
        }
        @Override public void afterTextChanged(Editable s) { }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workout_tracker);
        preferences = new AppPreferences(this);
        planId = getIntent().getStringExtra(EXTRA_PLAN_ID);
        workoutIndex = getIntent().getIntExtra(EXTRA_WORKOUT_INDEX, -1);
        workoutTitle = getIntent().getStringExtra(EXTRA_WORKOUT_TITLE);

        // Prevent a stale screen from recording against a changed plan.
        if (!isSamePendingWorkout()) {
            Toast.makeText(this, R.string.tracker_session_changed, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (workoutTitle == null || workoutTitle.trim().isEmpty()) {
            workoutTitle = preferences.getActivePlanName();
        }
        String sessionName = workoutTitle;
        int suffix = sessionName.lastIndexOf(" • ");
        if (suffix > 0) sessionName = sessionName.substring(0, suffix);
        exercises = ExerciseTemplateRepository.forSession(sessionName);

        ((TextView) findViewById(R.id.tracker_session_title)).setText(workoutTitle);
        ((TextView) findViewById(R.id.tracker_plan_name)).setText(preferences.getActivePlanName());
        elapsedText = findViewById(R.id.tracker_elapsed);
        restText = findViewById(R.id.tracker_rest_time);
        progressText = findViewById(R.id.tracker_progress_text);
        progressBar = findViewById(R.id.tracker_progress_bar);
        timerButton = findViewById(R.id.tracker_timer_button);
        completeButton = findViewById(R.id.tracker_complete_button);
        noteInput = findViewById(R.id.tracker_notes);
        findViewById(R.id.tracker_back_button).setOnClickListener(v -> finish());
        timerButton.setOnClickListener(v -> toggleTimer());
        findViewById(R.id.tracker_rest_button).setOnClickListener(v -> startRest());
        completeButton.setOnClickListener(v -> confirmCompletion());

        LinearLayout exerciseList = findViewById(R.id.tracker_exercise_list);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (ExerciseTemplateRepository.Exercise exercise : exercises) {
            View card = inflater.inflate(R.layout.item_tracker_exercise, exerciseList, false);
            ((TextView) card.findViewById(R.id.tracker_exercise_name)).setText(exercise.name);
            ((TextView) card.findViewById(R.id.tracker_exercise_target)).setText(
                    getString(R.string.tracker_exercise_target_format,
                            exercise.sets, exercise.perSetTarget));
            LinearLayout checks = card.findViewById(R.id.tracker_set_list);
            // Each row records the actual completed reps/seconds, not just the target.
            String unit = actualUnit(exercise.perSetTarget);
            String suggestedCount = firstNumber(exercise.perSetTarget);
            for (int i = 0; i < exercise.sets; i++) {
                LinearLayout setRow = new LinearLayout(this);
                setRow.setOrientation(LinearLayout.HORIZONTAL);
                setRow.setGravity(Gravity.CENTER_VERTICAL);
                setRow.setMinimumHeight(dp(52));
                CheckBox checkBox = new CheckBox(this);
                checkBox.setText(getString(R.string.tracker_set_number, i + 1));
                setRow.addView(checkBox, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                EditText actual = new EditText(this);
                actual.setSingleLine(true);
                actual.setInputType(InputType.TYPE_CLASS_NUMBER);
                actual.setText(suggestedCount);
                actual.setSelectAllOnFocus(true);
                actual.setHint(R.string.tracker_actual_hint);
                actual.setContentDescription(getString(R.string.tracker_actual_description,
                        exercise.name, i + 1));
                setRow.addView(actual, new LinearLayout.LayoutParams(dp(58), dp(48)));
                TextView label = new TextView(this);
                label.setText(unit);
                label.setPadding(dp(7), 0, 0, 0);
                setRow.addView(label);
                checkBox.setOnCheckedChangeListener((button, checked) -> updateProgress());
                actual.addTextChangedListener(new ProgressWatcher(this));
                checks.addView(setRow);
                setChecks.add(checkBox);
                actualInputs.add(actual);
                actualUnits.add(unit);
            }
            exerciseList.addView(card);
        }

        if (savedInstanceState != null) {
            ArrayList<String> actualValues = savedInstanceState.getStringArrayList(STATE_ACTUAL);
            if (actualValues != null && actualValues.size() == actualInputs.size()) {
                for (int i = 0; i < actualValues.size(); i++) {
                    actualInputs.get(i).setText(actualValues.get(i));
                }
            }
            boolean[] savedChecks = savedInstanceState.getBooleanArray(STATE_CHECKS);
            if (savedChecks != null && savedChecks.length == setChecks.size()) {
                for (int i = 0; i < savedChecks.length; i++) {
                    setChecks.get(i).setChecked(savedChecks[i]);
                }
            }
            elapsedOnPause = savedInstanceState.getLong(STATE_ELAPSED, 0L);
            timerRunning = savedInstanceState.getBoolean(STATE_RUNNING, false);
            restEnd = savedInstanceState.getLong(STATE_REST_END, 0L);
            if (timerRunning) stopwatchStart = SystemClock.elapsedRealtime() - elapsedOnPause;
        }
        updateProgress();
        updateTimers();
    }

    @Override protected void onResume() {
        super.onResume();
        if (preferences != null && !isSamePendingWorkout()) {
            finish();
            return;
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(tick);
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBooleanArray(STATE_CHECKS, getCheckedSets());
        ArrayList<String> values = new ArrayList<>();
        for (EditText edit : actualInputs) values.add(edit.getText().toString());
        state.putStringArrayList(STATE_ACTUAL, values);
        state.putLong(STATE_ELAPSED, getElapsedMs());
        state.putBoolean(STATE_RUNNING, timerRunning);
        state.putLong(STATE_REST_END, restEnd);
        super.onSaveInstanceState(state);
    }

    private boolean isSamePendingWorkout() {
        return preferences.hasActivePlan()
                && !preferences.hasCompletedToday()
                && planId != null && planId.equals(preferences.getActivePlanId())
                && workoutIndex == preferences.getCurrentWorkoutIndex();
    }

    private boolean[] getCheckedSets() {
        boolean[] checks = new boolean[setChecks.size()];
        for (int i = 0; i < checks.length; i++) checks[i] = setChecks.get(i).isChecked();
        return checks;
    }

    private void updateProgress() {
        int checked = 0;
        boolean valid = true;
        for (int i = 0; i < setChecks.size(); i++) {
            if (setChecks.get(i).isChecked()) checked++;
            try {
                int actual = Integer.parseInt(actualInputs.get(i).getText().toString().trim());
                if (actual < 1 || actual > 10000) valid = false;
            } catch (NumberFormatException e) {
                valid = false;
            }
        }
        int total = setChecks.size();
        progressBar.setMax(Math.max(1, total));
        progressBar.setProgress(checked);
        progressText.setText(getString(R.string.tracker_progress_format, checked, total));
        completeButton.setEnabled(total > 0 && checked == total && valid);
    }

    private void toggleTimer() {
        if (timerRunning) {
            elapsedOnPause = getElapsedMs();
            timerRunning = false;
        } else {
            stopwatchStart = SystemClock.elapsedRealtime() - elapsedOnPause;
            timerRunning = true;
        }
        updateTimers();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    private long getElapsedMs() {
        return timerRunning ? Math.max(0L, SystemClock.elapsedRealtime() - stopwatchStart)
                : elapsedOnPause;
    }

    private void startRest() {
        restEnd = SystemClock.elapsedRealtime() + 60_000L;
        updateTimers();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    private void updateTimers() {
        elapsedText.setText(formatClock(getElapsedMs() / 1000L));
        timerButton.setText(timerRunning ? R.string.tracker_pause_timer : R.string.tracker_start_timer);
        if (restEnd > 0) {
            long remaining = restEnd - SystemClock.elapsedRealtime();
            if (remaining <= 0) {
                restEnd = 0;
                restText.setText(R.string.tracker_rest_complete);
            } else {
                restText.setText(formatClock((remaining + 999L) / 1000L));
            }
        }
    }

    private static String firstNumber(String target) {
        java.util.regex.Matcher match = java.util.regex.Pattern.compile("\\d+").matcher(target);
        return match.find() ? match.group() : "1";
    }

    private static String actualUnit(String target) {
        String lower = target.toLowerCase(Locale.US);
        if (lower.contains("seconds")) return "sec";
        if (lower.contains("minutes")) return "min";
        if (lower.contains("per side")) return "reps/side";
        return "reps";
    }

    private static String formatClock(long seconds) {
        return String.format(Locale.getDefault(), "%02d:%02d:%02d",
                seconds / 3600L, (seconds / 60L) % 60L, seconds % 60L);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void confirmCompletion() {
        if (!isSamePendingWorkout() || !completeButton.isEnabled()) {
            Toast.makeText(this, R.string.tracker_session_changed, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.tracker_confirm_title)
                .setMessage(R.string.tracker_confirm_message)
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> {})
                .setPositiveButton(R.string.tracker_save_workout, (dialog, which) -> saveCompletedWorkout())
                .show();
    }

    private void saveCompletedWorkout() {
        if (!isSamePendingWorkout()) return;
        StringBuilder summary = new StringBuilder();
        int position = 0;
        for (ExerciseTemplateRepository.Exercise exercise : exercises) {
            if (summary.length() > 0) summary.append("\n");
            summary.append(exercise.name).append(" — ");
            for (int i = 0; i < exercise.sets; i++) {
                if (i > 0) summary.append(", ");
                summary.append(actualInputs.get(position).getText().toString().trim())
                        .append(" ").append(actualUnits.get(position));
                position++;
            }
        }
        int durationSeconds = (int) Math.min(Integer.MAX_VALUE, getElapsedMs() / 1000L);
        boolean saved = preferences.completeWorkout(workoutTitle, noteInput.getText().toString(),
                durationSeconds, summary.toString());
        Toast.makeText(this, saved ? R.string.workout_completed_message
                : R.string.already_completed_today, Toast.LENGTH_SHORT).show();
        if (saved) finish();
    }
}

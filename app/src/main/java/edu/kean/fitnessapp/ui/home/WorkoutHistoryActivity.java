package edu.kean.fitnessapp.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;

/** An on-device history of confirmed workouts, including optional diary notes. */
public class WorkoutHistoryActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workout_history);
        findViewById(R.id.history_back_button).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderHistory();
    }

    private void renderHistory() {
        LinearLayout list = findViewById(R.id.workout_history_list);
        TextView empty = findViewById(R.id.workout_history_empty);
        list.removeAllViews();
        List<AppPreferences.WorkoutEntry> entries = new AppPreferences(this).getWorkoutHistory();
        empty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        SimpleDateFormat date = new SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault());
        LayoutInflater inflater = LayoutInflater.from(this);
        for (AppPreferences.WorkoutEntry entry : entries) {
            View row = inflater.inflate(R.layout.item_workout_history, list, false);
            TextView title = row.findViewById(R.id.history_item_title);
            TextView dateText = row.findViewById(R.id.history_item_date);
            TextView noteText = row.findViewById(R.id.history_item_note);
            title.setText(entry.workoutName.isEmpty() ? entry.planName : entry.workoutName);
            dateText.setText(date.format(new Date(entry.timestamp)) + "  •  " + entry.planName);
            TextView durationText = row.findViewById(R.id.history_item_duration);
            TextView exercisesText = row.findViewById(R.id.history_item_exercises);
            if (entry.durationSeconds > 0) {
                String elapsed = String.format(Locale.getDefault(), "%d:%02d",
                        entry.durationSeconds / 60, entry.durationSeconds % 60);
                durationText.setText(getString(R.string.tracker_history_duration, elapsed));
                durationText.setVisibility(View.VISIBLE);
            }
            if (!entry.exerciseSummary.isEmpty()) {
                exercisesText.setText(getString(R.string.tracker_history_exercises)
                        + "\n" + entry.exerciseSummary);
                exercisesText.setVisibility(View.VISIBLE);
            }
            if (entry.note.isEmpty()) {
                noteText.setVisibility(View.GONE);
            } else {
                noteText.setText(entry.note);
            }
            list.addView(row);
        }
    }
}

package edu.kean.fitnessapp.ui.plan;

import android.app.DatePickerDialog;
import android.content.Context;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Calendar;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.MusicPlanPreferences;

final class MusicPlanDatePicker {
    private MusicPlanDatePicker() { }

    static DatePickerDialog show(Context context, MusicPlanPreferences plan, String trackId,
                                 Runnable onPlanChanged) {
        Calendar today = Calendar.getInstance();
        return MyPlanDatePicker.show(context, today.getTimeInMillis(), R.string.music_plan_date_title,
                millis -> {
                    Calendar date = Calendar.getInstance();
                    date.setTimeInMillis(millis);
                    boolean added = plan.addTrack(date, trackId);
                    String label = DateFormat.getDateInstance(DateFormat.MEDIUM).format(date.getTime());
                    Toast.makeText(context, context.getString(added
                            ? R.string.music_added_on_date : R.string.music_already_on_date, label),
                            Toast.LENGTH_SHORT).show();
                    if (added) onPlanChanged.run();
                });
    }
}

package edu.kean.fitnessapp.ui.plan;

import android.app.DatePickerDialog;
import android.content.Context;

import androidx.annotation.StringRes;

import java.util.Calendar;

final class MyPlanDatePicker {
    interface Listener {
        void onDatePicked(long millis);
    }

    private MyPlanDatePicker() { }

    static DatePickerDialog show(Context context, long initialMillis, @StringRes int title,
                                 Listener listener) {
        Calendar initial = Calendar.getInstance();
        initial.setTimeInMillis(initialMillis);
        DatePickerDialog picker = new DatePickerDialog(context, (view, year, month, day) -> {
            Calendar date = Calendar.getInstance();
            date.clear();
            date.set(year, month, day, 12, 0);
            listener.onDatePicked(date.getTimeInMillis());
        }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));
        picker.setTitle(title);
        picker.show();
        return picker;
    }
}

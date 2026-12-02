package edu.kean.fitnessapp.ui.plan;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.logic.WeeklyTrainingSchedule;
import edu.kean.fitnessapp.model.TrainerVideo;

public final class MyPlanCalendarView extends LinearLayout {
    private final Calendar selectedDate = Calendar.getInstance();
    private final AppPreferences preferences;
    private final LayoutInflater inflater;
    private final LinearLayout weekDays;
    private final LinearLayout videoSessions;
    private final int primary;
    private final int textColor;
    private final int secondary;

    public MyPlanCalendarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        inflater = LayoutInflater.from(context);
        inflater.inflate(R.layout.view_my_plan_calendar, this, true);
        preferences = new AppPreferences(context);
        weekDays = findViewById(R.id.my_plan_calendar_days);
        videoSessions = findViewById(R.id.my_plan_calendar_video_sessions);
        primary = ContextCompat.getColor(context, R.color.color_primary);
        textColor = ContextCompat.getColor(context, R.color.color_text_primary);
        secondary = ContextCompat.getColor(context, R.color.color_text_secondary);
        findViewById(R.id.my_plan_calendar_previous).setOnClickListener(v -> moveWeek(-1));
        findViewById(R.id.my_plan_calendar_next).setOnClickListener(v -> moveWeek(1));
    }

    void restoreDate(long millis) {
        selectedDate.setTimeInMillis(millis);
    }

    long selectedDateMillis() {
        return selectedDate.getTimeInMillis();
    }

    void refresh() {
        if (!preferences.hasActivePlan() && !preferences.hasScheduledTrainerVideos()) {
            setVisibility(GONE);
            return;
        }
        setVisibility(VISIBLE);
        Calendar today = Calendar.getInstance();
        Calendar start = mondayFor(selectedDate);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_YEAR, 6);
        TextView weekTitle = findViewById(R.id.my_plan_calendar_week);
        weekTitle.setText(isSameDay(start, mondayFor(today))
                ? getContext().getString(R.string.my_plan_calendar_this_week)
                : getContext().getString(R.string.my_plan_calendar_other_week, format(start, "MMM d")));
        TextView weekRange = findViewById(R.id.my_plan_calendar_range);
        weekRange.setText(getContext().getString(R.string.my_plan_calendar_week_range,
                format(start, "MMM d"), format(end, "MMM d")));

        weekDays.removeAllViews();
        for (int offset = 0; offset < 7; offset++) {
            Calendar date = (Calendar) start.clone();
            date.add(Calendar.DAY_OF_YEAR, offset);
            weekDays.addView(dayCell(date, today), new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        }
        showSelectedDay(today);
    }

    private View dayCell(Calendar date, Calendar today) {
        boolean isToday = isSameDay(date, today);
        boolean selected = isSameDay(date, selectedDate);
        boolean hasWorkout = WeeklyTrainingSchedule.workoutForDay(preferences, date) != null
                || !preferences.getTrainerVideosForDate(date).isEmpty();
        LinearLayout cell = new LinearLayout(getContext());
        cell.setOrientation(VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setMinimumHeight(dp(56));
        cell.setPadding(0, dp(2), 0, dp(2));
        cell.setFocusable(true);
        cell.setSelected(selected);
        String fullDate = format(date, "EEEE, MMMM d");
        cell.setContentDescription(isToday ? getContext().getString(
                R.string.my_plan_calendar_today_accessibility, fullDate) : fullDate);
        cell.setOnClickListener(v -> {
            selectedDate.setTimeInMillis(date.getTimeInMillis());
            refresh();
        });

        TextView day = calendarText(format(date, "EEE"), 11, secondary, false);
        cell.addView(day, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        TextView number = calendarText(format(date, "d"), 14, isToday ? Color.WHITE : textColor,
                isToday || selected);
        if (isToday || selected) {
            GradientDrawable highlight = new GradientDrawable();
            highlight.setShape(GradientDrawable.OVAL);
            highlight.setColor(isToday ? primary : ContextCompat.getColor(getContext(), R.color.color_mint));
            if (selected && !isToday) highlight.setStroke(dp(1), primary);
            number.setBackground(highlight);
        }
        LayoutParams numberParams = new LayoutParams(dp(29), dp(29));
        numberParams.topMargin = dp(2);
        cell.addView(number, numberParams);
        View dot = new View(getContext());
        GradientDrawable dotShape = new GradientDrawable();
        dotShape.setShape(GradientDrawable.OVAL);
        dotShape.setColor(primary);
        dot.setBackground(dotShape);
        dot.setVisibility(hasWorkout ? VISIBLE : INVISIBLE);
        LayoutParams dotParams = new LayoutParams(dp(4), dp(4));
        dotParams.topMargin = dp(3);
        cell.addView(dot, dotParams);
        return cell;
    }

    private void showSelectedDay(Calendar today) {
        TextView label = findViewById(R.id.my_plan_calendar_selected_date);
        String date = format(selectedDate, "EEE, MMM d");
        label.setText(isSameDay(selectedDate, today)
                ? getContext().getString(R.string.my_plan_calendar_today, date) : date);
        String workout = WeeklyTrainingSchedule.workoutForDay(preferences, selectedDate);
        List<TrainerVideo> videos = preferences.getTrainerVideosForDate(selectedDate);
        TextView title = findViewById(R.id.my_plan_calendar_workout);
        TextView duration = findViewById(R.id.my_plan_calendar_duration);
        if (workout == null) {
            title.setText(preferences.hasActivePlan() ? R.string.my_plan_calendar_rest_day
                    : R.string.my_plan_calendar_no_workout);
            title.setVisibility(videos.isEmpty() ? VISIBLE : GONE);
            duration.setVisibility(GONE);
        } else {
            title.setText(workout);
            title.setVisibility(VISIBLE);
            duration.setText(getContext().getString(R.string.my_plan_calendar_duration,
                    preferences.getSessionMinutes()));
            duration.setVisibility(VISIBLE);
        }

        videoSessions.removeAllViews();
        for (TrainerVideo video : videos) {
            View item = inflater.inflate(R.layout.item_my_plan_calendar_video, videoSessions, false);
            TextView videoTitle = item.findViewById(R.id.my_plan_calendar_video_title);
            TextView videoMeta = item.findViewById(R.id.my_plan_calendar_video_meta);
            videoTitle.setText(video.getTitle());
            String creator = video.getCreator().isEmpty()
                    ? getContext().getString(R.string.trainer_video_source) : video.getCreator();
            videoMeta.setText(video.getMinutes() == 0 ? creator : getContext().getString(
                    R.string.my_plan_calendar_video_detail, creator, video.getMinutes()));
            TrainerVideoMedia.loadCover((ImageView) item.findViewById(R.id.my_plan_calendar_video_cover), video);
            item.setContentDescription(getContext().getString(
                    R.string.trainer_video_watch_description, video.getTitle()));
            item.setOnClickListener(v -> TrainerVideoMedia.open(getContext(), video));
            videoSessions.addView(item);
        }
    }

    private TextView calendarText(String value, int size, int color, boolean bold) {
        TextView text = new TextView(getContext());
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER);
        text.setIncludeFontPadding(false);
        text.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (bold) text.setTypeface(Typeface.DEFAULT_BOLD);
        return text;
    }

    private void moveWeek(int weeks) {
        selectedDate.add(Calendar.WEEK_OF_YEAR, weeks);
        refresh();
    }

    private static Calendar mondayFor(Calendar date) {
        Calendar monday = (Calendar) date.clone();
        int offset = (date.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7;
        monday.add(Calendar.DAY_OF_YEAR, -offset);
        return monday;
    }

    private static boolean isSameDay(Calendar first, Calendar second) {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
                && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
    }

    private static String format(Calendar date, String pattern) {
        SimpleDateFormat formatter = new SimpleDateFormat(pattern, Locale.getDefault());
        formatter.setTimeZone(date.getTimeZone());
        return formatter.format(date.getTime());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

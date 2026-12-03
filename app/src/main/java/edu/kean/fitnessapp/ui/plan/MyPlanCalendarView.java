package edu.kean.fitnessapp.ui.plan;

import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.format.DateUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.MusicLinkRepository;
import edu.kean.fitnessapp.data.MusicPlanPreferences;
import edu.kean.fitnessapp.data.MusicRepository;
import edu.kean.fitnessapp.data.PlanExerciseRepository;
import edu.kean.fitnessapp.data.PlanSchedulePreferences;
import edu.kean.fitnessapp.logic.WeeklyTrainingSchedule;
import edu.kean.fitnessapp.model.MusicTrack;
import edu.kean.fitnessapp.model.PlanExercise;
import edu.kean.fitnessapp.model.TrainerVideo;

public final class MyPlanCalendarView extends LinearLayout {
    private final Calendar selectedDate = Calendar.getInstance();
    private final AppPreferences preferences;
    private final PlanSchedulePreferences schedule;
    private final MusicPlanPreferences musicPlan;
    private final List<MusicTrack> bundledTracks = MusicRepository.getTracks();
    private final LayoutInflater inflater;
    private final LinearLayout weekDays;
    private final LinearLayout workoutSessions;
    private final LinearLayout videoSessions;
    private final View musicSection;
    private final TextView musicDuration;
    private final LinearLayout musicSessions;
    private final int primary;
    private final int textColor;
    private final int secondary;
    @Nullable private DatePickerDialog moveDatePicker;

    public MyPlanCalendarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        inflater = LayoutInflater.from(context);
        inflater.inflate(R.layout.view_my_plan_calendar, this, true);
        preferences = new AppPreferences(context);
        schedule = new PlanSchedulePreferences(context);
        musicPlan = new MusicPlanPreferences(context);
        weekDays = findViewById(R.id.my_plan_calendar_days);
        workoutSessions = findViewById(R.id.my_plan_calendar_workout_sessions);
        videoSessions = findViewById(R.id.my_plan_calendar_video_sessions);
        musicSection = findViewById(R.id.my_plan_calendar_music_section);
        musicDuration = findViewById(R.id.my_plan_calendar_music_duration);
        musicSessions = findViewById(R.id.my_plan_calendar_music_sessions);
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

    public boolean hasScheduledExercises() {
        return schedule.hasScheduledExercises();
    }

    public boolean addExercise(long dateMillis, PlanExercise exercise) {
        Calendar date = Calendar.getInstance();
        date.setTimeInMillis(dateMillis);
        boolean added = schedule.addExercise(date, exercise.getId());
        restoreDate(dateMillis);
        refresh();
        return added;
    }

    @Override
    protected void onDetachedFromWindow() {
        if (moveDatePicker != null) {
            moveDatePicker.dismiss();
            moveDatePicker = null;
        }
        super.onDetachedFromWindow();
    }

    void refresh() {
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
        boolean hasActivity = !schedule.getWorkoutOriginsForDate(preferences, date).isEmpty()
                || !schedule.getExerciseIds(date).isEmpty()
                || !preferences.getTrainerVideosForDate(date).isEmpty()
                || !musicPlan.getTrackIds(date).isEmpty()
                || musicPlan.getWorkoutMillis(date) > 0L;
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
        dot.setVisibility(hasActivity ? VISIBLE : INVISIBLE);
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
        showWorkouts((Calendar) selectedDate.clone());
        List<TrainerVideo> videos = preferences.getTrainerVideosForDate(selectedDate);
        TextView title = findViewById(R.id.my_plan_calendar_workout);
        title.setText(preferences.hasActivePlan() ? R.string.my_plan_calendar_rest_day
                : R.string.my_plan_calendar_no_workout);
        title.setVisibility(workoutSessions.getChildCount() == 0 && videos.isEmpty() ? VISIBLE : GONE);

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
        showMusic(selectedDate);
    }

    private void showMusic(Calendar date) {
        musicSessions.removeAllViews();
        List<String> trackIds = musicPlan.getTrackIds(date);
        if (!trackIds.isEmpty()) {
            Map<String, TrainerVideo> links = new HashMap<>();
            for (TrainerVideo track : musicPlan.getImportedTracks()) {
                links.put(track.getId(), track);
            }
            for (TrainerVideo track : MusicLinkRepository.getFeaturedTracks()) {
                links.put(track.getId(), track);
            }
            for (String id : trackIds) {
                MusicTrack bundled = findBundledTrack(id);
                TrainerVideo linked = links.get(id);
                if (bundled != null) {
                    addMusicRow(id, bundled.getTitle(), getContext().getString(
                            R.string.my_plan_calendar_music_bpm, bundled.getBpm()), null);
                } else if (linked != null) {
                    String detail = linked.getCreator().isEmpty()
                            ? getContext().getString(R.string.trainer_video_source)
                            : getContext().getString(R.string.my_plan_calendar_music_creator,
                                    linked.getCreator());
                    addMusicRow(id, linked.getTitle(), detail, linked);
                }
            }
        }

        long millis = musicPlan.getWorkoutMillis(date);
        boolean hasWorkoutTime = millis > 0L;
        musicDuration.setVisibility(hasWorkoutTime ? VISIBLE : GONE);
        if (hasWorkoutTime) {
            musicDuration.setText(getContext().getString(R.string.my_plan_calendar_music_logged_time,
                    DateUtils.formatElapsedTime(millis / 1000L)));
        }
        musicSection.setVisibility(hasWorkoutTime || musicSessions.getChildCount() > 0
                ? VISIBLE : GONE);
    }

    @Nullable
    private MusicTrack findBundledTrack(String id) {
        for (MusicTrack track : bundledTracks) {
            if (track.getId().equals(id)) {
                return track;
            }
        }
        return null;
    }

    private void addMusicRow(String id, String title, String detail, @Nullable TrainerVideo link) {
        View item = inflater.inflate(R.layout.item_my_plan_calendar_music, musicSessions, false);
        TextView titleView = item.findViewById(R.id.my_plan_calendar_music_title);
        TextView detailView = item.findViewById(R.id.my_plan_calendar_music_detail);
        titleView.setText(title);
        detailView.setText(detail);
        if (link != null) {
            TrainerVideoMedia.loadCover(item.findViewById(R.id.my_plan_calendar_music_cover), link);
        }
        item.setContentDescription(getContext().getString(
                R.string.my_plan_calendar_open_music_accessibility, title, detail));
        item.setOnClickListener(view -> getContext().startActivity(
                MusicActivity.createIntent(getContext(), id)));
        musicSessions.addView(item);
    }

    private void showWorkouts(Calendar date) {
        workoutSessions.removeAllViews();
        String planIdentity = PlanSchedulePreferences.workoutPlanIdentity(preferences);
        String duration = getContext().getString(R.string.my_plan_calendar_duration,
                preferences.getSessionMinutes());
        for (Calendar origin : schedule.getWorkoutOriginsForDate(preferences, date)) {
            String workout = WeeklyTrainingSchedule.workoutForDay(preferences, origin);
            if (workout == null) {
                continue;
            }
            String detail = isSameDay(origin, date) ? duration : getContext().getString(
                    R.string.my_plan_calendar_moved_detail, duration, format(origin, "MMM d"));
            addWorkoutRow(workout, detail, date, target -> {
                if (!planIdentity.equals(PlanSchedulePreferences.workoutPlanIdentity(preferences))
                        || !schedule.moveWorkout(preferences, origin, date, target)) {
                    return R.string.my_plan_calendar_move_unavailable;
                }
                return 0;
            });
        }
        for (String id : schedule.getExerciseIds(date)) {
            PlanExercise exercise = PlanExerciseRepository.findById(id);
            if (exercise == null) {
                continue;
            }
            addWorkoutRow(getContext().getString(exercise.getNameResId()),
                    getContext().getString(R.string.my_plan_calendar_added_exercise), date, target -> {
                        if (schedule.getExerciseIds(target).contains(id)) {
                            return R.string.my_plan_calendar_move_duplicate;
                        }
                        return schedule.moveExercise(date, target, id)
                                ? 0 : R.string.my_plan_calendar_move_unavailable;
                    });
        }
    }

    private void addWorkoutRow(String title, String detail, Calendar date, WorkoutMove move) {
        View row = inflater.inflate(R.layout.item_my_plan_calendar_workout, workoutSessions, false);
        TextView titleView = row.findViewById(R.id.my_plan_calendar_item_title);
        TextView detailView = row.findViewById(R.id.my_plan_calendar_item_detail);
        titleView.setText(title);
        detailView.setText(detail);
        View moveButton = row.findViewById(R.id.my_plan_calendar_move);
        moveButton.setContentDescription(getContext().getString(
                R.string.my_plan_calendar_move_accessibility, title));
        moveButton.setOnClickListener(v -> showMoveDatePicker(date, move));
        workoutSessions.addView(row);
    }

    private void showMoveDatePicker(Calendar date, WorkoutMove move) {
        moveDatePicker = MyPlanDatePicker.show(getContext(), date.getTimeInMillis(),
                R.string.my_plan_calendar_move_title, millis -> {
                    Calendar target = Calendar.getInstance();
                    target.setTimeInMillis(millis);
                    int error = isSameDay(date, target) ? R.string.my_plan_calendar_move_same_day
                            : move.apply(target);
                    if (error != 0) {
                        Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    restoreDate(millis);
                    refresh();
                    Toast.makeText(getContext(), getContext().getString(
                            R.string.my_plan_calendar_move_success, format(target, "MMM d")),
                            Toast.LENGTH_SHORT).show();
                });
        moveDatePicker.setOnDismissListener(dialog -> {
            if (moveDatePicker == dialog) {
                moveDatePicker = null;
            }
        });
    }

    private interface WorkoutMove {
        int apply(Calendar target);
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

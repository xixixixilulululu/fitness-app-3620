package edu.kean.fitnessapp.ui.plan;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.ChipGroup;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.PlanExerciseRepository;
import edu.kean.fitnessapp.model.PlanExercise;
import edu.kean.fitnessapp.model.PlanSelection;

public final class MuscleExercisePicker extends LinearLayout {
    enum Region { ARM, LEG }

    interface Listener {
        void onMuscleSelected(PlanExercise.Muscle muscle);
        void onExerciseSelected(PlanExercise exercise);
    }

    private static final Option[] ARM_OPTIONS = {
            new Option(PlanExercise.Muscle.BICEPS, R.id.arm_muscle_biceps, R.string.arm_muscle_biceps),
            new Option(PlanExercise.Muscle.TRICEPS, R.id.arm_muscle_triceps, R.string.arm_muscle_triceps),
            new Option(PlanExercise.Muscle.FOREARM, R.id.arm_muscle_forearm, R.string.arm_muscle_forearm)
    };
    private static final Option[] LEG_OPTIONS = {
            new Option(PlanExercise.Muscle.QUADRICEPS, R.id.leg_muscle_quadriceps, R.string.leg_muscle_quadriceps),
            new Option(PlanExercise.Muscle.HAMSTRINGS, R.id.leg_muscle_hamstrings, R.string.leg_muscle_hamstrings),
            new Option(PlanExercise.Muscle.CALVES, R.id.leg_muscle_calves, R.string.leg_muscle_calves)
    };

    private final LayoutInflater inflater;
    private final LinearLayout muscleChoices;
    private final ChipGroup equipmentChoices;
    private final View options;
    private final LinearLayout results;
    @Nullable private Region region;
    @Nullable private PlanExercise.Muscle selectedMuscle;
    private Listener listener;

    public MuscleExercisePicker(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        inflater = LayoutInflater.from(context);
        inflater.inflate(R.layout.view_muscle_exercise_picker, this, true);
        muscleChoices = findViewById(R.id.muscle_choices);
        equipmentChoices = findViewById(R.id.arm_equipment_choices);
        options = findViewById(R.id.arm_exercise_options);
        results = findViewById(R.id.arm_exercise_results);
        equipmentChoices.setOnCheckedStateChangeListener((group, checked) -> refreshExercises());
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    @Nullable
    Region getRegion() {
        return getVisibility() == VISIBLE ? region : null;
    }

    @Nullable
    PlanExercise.Muscle selectedMuscle() {
        return selectedMuscle;
    }

    void show(Region region, @Nullable PlanExercise.Muscle selection) {
        this.region = region;
        this.selectedMuscle = selection;
        setVisibility(VISIBLE);
        muscleChoices.removeAllViews();
        Option[] available = region == Region.ARM ? ARM_OPTIONS : LEG_OPTIONS;
        int gap = getResources().getDimensionPixelSize(R.dimen.space_xs);
        for (int index = 0; index < available.length; index++) {
            Option option = available[index];
            MaterialCardView card = (MaterialCardView) inflater.inflate(
                    R.layout.item_muscle_choice, muscleChoices, false);
            card.setId(option.id);
            card.setTag(option.muscle);
            card.setContentDescription(getContext().getString(option.label));
            ((TextView) card.findViewById(R.id.muscle_choice_label)).setText(option.label);
            ((MuscleDiagramView) card.findViewById(R.id.muscle_choice_diagram)).setMuscle(option.muscle);
            card.setOnClickListener(v -> {
                selectedMuscle = option.muscle;
                updateMuscleCards();
                refreshExercises();
                if (listener != null) listener.onMuscleSelected(option.muscle);
            });
            LayoutParams layout = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            if (index != 0) layout.setMarginStart(gap);
            muscleChoices.addView(card, layout);
        }
        updateMuscleCards();
        refreshExercises();
    }

    void hide() {
        setVisibility(GONE);
    }

    private void updateMuscleCards() {
        for (int index = 0; index < muscleChoices.getChildCount(); index++) {
            MaterialCardView card = (MaterialCardView) muscleChoices.getChildAt(index);
            boolean checked = card.getTag() == selectedMuscle;
            card.setChecked(checked);
            card.setCardBackgroundColor(ContextCompat.getColor(getContext(),
                    checked ? R.color.color_selection : R.color.color_app_background));
            card.setStrokeColor(ContextCompat.getColor(getContext(),
                    checked ? R.color.color_primary : R.color.color_border));
        }
    }

    private void refreshExercises() {
        results.removeAllViews();
        options.setVisibility(selectedMuscle == null ? GONE : VISIBLE);
        if (selectedMuscle == null) return;

        String equipment = selectedEquipment();
        for (PlanExercise exercise : PlanExerciseRepository.forMuscle(selectedMuscle)) {
            if (equipment == null || equipment.equals(exercise.getEquipment())) {
                addResult(exercise);
            }
        }
    }

    private void addResult(PlanExercise exercise) {
        View row = inflater.inflate(R.layout.item_muscle_exercise, results, false);
        TextView name = row.findViewById(R.id.arm_exercise_name);
        TextView equipment = row.findViewById(R.id.arm_exercise_equipment);
        name.setText(exercise.getNameResId());
        equipment.setText(equipmentLabel(exercise.getEquipment()));
        View add = row.findViewById(R.id.arm_exercise_add);
        add.setContentDescription(getContext().getString(R.string.arm_exercise_add_description,
                name.getText()));
        add.setOnClickListener(v -> {
            if (listener != null) listener.onExerciseSelected(exercise);
        });
        results.addView(row);
    }

    @Nullable
    private String selectedEquipment() {
        int selected = equipmentChoices.getCheckedChipId();
        if (selected == R.id.arm_equipment_none) return PlanSelection.EQUIPMENT_NONE;
        if (selected == R.id.arm_equipment_bands) return PlanSelection.EQUIPMENT_BANDS;
        if (selected == R.id.arm_equipment_dumbbells) return PlanSelection.EQUIPMENT_DUMBBELLS;
        return null;
    }

    private int equipmentLabel(String equipment) {
        if (PlanSelection.EQUIPMENT_BANDS.equals(equipment)) return R.string.equipment_bands;
        if (PlanSelection.EQUIPMENT_DUMBBELLS.equals(equipment)) return R.string.equipment_dumbbells;
        return R.string.equipment_none;
    }

    private static final class Option {
        private final PlanExercise.Muscle muscle;
        private final int id;
        private final int label;

        private Option(PlanExercise.Muscle muscle, int id, int label) {
            this.muscle = muscle;
            this.id = id;
            this.label = label;
        }
    }
}

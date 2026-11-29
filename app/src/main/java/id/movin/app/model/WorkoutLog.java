package id.movin.app.model;

import id.movin.app.util.WorkoutLogic;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A single recorded workout result for one exercise on one day.
 */
public final class WorkoutLog {
    public final String id;
    public final String exerciseId;
    public final String exerciseName;
    public final String category;
    public final String type;
    public final String date;
    public final int sets;
    public final int reps;
    public final double weightKg;
    public final int durationMin;
    public final double distanceKm;
    public final String notes;

    public WorkoutLog(String id, String exerciseId, String exerciseName, String category, String type,
                      String date, int sets, int reps, double weightKg,
                      int durationMin, double distanceKm, String notes) {
        this.id = (id == null || id.trim().isEmpty()) ? newId() : id.trim();
        this.exerciseId = exerciseId == null ? "" : exerciseId;
        this.exerciseName = exerciseName == null ? "" : exerciseName;
        this.category = category == null ? "" : category;
        this.type = ExerciseItem.TYPE_DURATION.equals(type) ? ExerciseItem.TYPE_DURATION : ExerciseItem.TYPE_SETS_REPS;
        this.date = date == null ? "" : date;
        this.sets = Math.max(0, sets);
        this.reps = Math.max(0, reps);
        this.weightKg = Math.max(0.0, weightKg);
        this.durationMin = Math.max(0, durationMin);
        this.distanceKm = Math.max(0.0, distanceKm);
        this.notes = notes == null ? "" : WorkoutLogic.cleanText(notes, WorkoutLogic.MAX_NOTES_LEN);
    }

    public static String newId() {
        return "log_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    public boolean isSetsReps() {
        return ExerciseItem.TYPE_SETS_REPS.equals(type);
    }

    public int getTotalReps() {
        return Math.max(0, sets) * Math.max(0, reps);
    }

    public double getVolumeKg() {
        return weightKg > 0 ? getTotalReps() * weightKg : 0.0;
    }

    public String getResultSummary() {
        if (isSetsReps()) {
            String s = sets + " set × " + reps + " rep";
            if (weightKg > 0) s += " • " + WorkoutLogic.formatDecimal(weightKg) + " kg";
            return s;
        }
        String s = durationMin + " mnt";
        if (distanceKm > 0) s += " • " + WorkoutLogic.formatDecimal(distanceKm) + " km";
        return s;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("exerciseId", exerciseId);
        m.put("exerciseName", exerciseName);
        m.put("category", category);
        m.put("type", type);
        m.put("date", date);
        m.put("sets", sets);
        m.put("reps", reps);
        m.put("weightKg", weightKg);
        m.put("durationMin", durationMin);
        m.put("distanceKm", distanceKm);
        m.put("notes", notes);
        return m;
    }

    public static WorkoutLog fromMap(Map<String, Object> map) {
        if (map == null) return null;
        String date = ExerciseItem.asString(map.get("date"));
        if (!date.matches("^\\d{4}-\\d{2}-\\d{2}$")) return null;
        String exerciseId = ExerciseItem.asString(map.get("exerciseId"));
        String name = WorkoutLogic.cleanText(ExerciseItem.asString(map.get("exerciseName")), WorkoutLogic.MAX_NAME_LEN);
        if (name.isEmpty()) return null;
        return new WorkoutLog(
                ExerciseItem.asString(map.get("id")),
                exerciseId,
                name,
                ExerciseItem.asString(map.get("category")),
                ExerciseItem.asString(map.get("type")),
                date,
                (int) Math.round(ExerciseItem.asNumber(map.get("sets"))),
                (int) Math.round(ExerciseItem.asNumber(map.get("reps"))),
                ExerciseItem.asNumber(map.get("weightKg")),
                (int) Math.round(ExerciseItem.asNumber(map.get("durationMin"))),
                ExerciseItem.asNumber(map.get("distanceKm")),
                ExerciseItem.asString(map.get("notes")));
    }
}

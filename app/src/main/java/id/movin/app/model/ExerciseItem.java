package id.movin.app.model;

import id.movin.app.util.WorkoutLogic;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A single exercise in the user's workout program, scheduled on a specific day of the week
 * (or every day) and ordered by priority.
 */
public final class ExerciseItem {
    public static final String TYPE_SETS_REPS = "sets_reps";
    public static final String TYPE_DURATION = "duration";
    public static final String DAY_EVERYDAY = "Setiap Hari";

    public final String id;
    public final String name;
    public final String category;
    public final String type;
    public final int targetSets;
    public final int targetReps;
    public final double targetWeightKg;
    public final int targetDurationMin;
    public final double targetDistanceKm;
    public final String session;
    public final String day;

    public ExerciseItem(String id, String name, String category, String type,
                        int targetSets, int targetReps, double targetWeightKg,
                        int targetDurationMin, double targetDistanceKm, String session) {
        this(id, name, category, type, targetSets, targetReps, targetWeightKg,
                targetDurationMin, targetDistanceKm, session, DAY_EVERYDAY);
    }

    public ExerciseItem(String id, String name, String category, String type,
                        int targetSets, int targetReps, double targetWeightKg,
                        int targetDurationMin, double targetDistanceKm, String session, String day) {
        this.id = (id == null || id.trim().isEmpty()) ? newId() : id.trim();
        this.name = name == null ? "" : name;
        this.category = WorkoutLogic.CATEGORIES.contains(category) ? category : WorkoutLogic.CATEGORIES.get(0);
        this.type = TYPE_DURATION.equals(type) ? TYPE_DURATION : TYPE_SETS_REPS;
        this.targetSets = Math.max(0, targetSets);
        this.targetReps = Math.max(0, targetReps);
        this.targetWeightKg = Math.max(0.0, targetWeightKg);
        this.targetDurationMin = Math.max(0, targetDurationMin);
        this.targetDistanceKm = Math.max(0.0, targetDistanceKm);
        this.session = (session != null && WorkoutLogic.SESSIONS.contains(session)) ? session : "";
        this.day = WorkoutLogic.normalizeScheduleDay(day);
    }

    public static String newId() {
        return "ex_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    public boolean isSetsReps() {
        return TYPE_SETS_REPS.equals(type);
    }

    public boolean isDuration() {
        return TYPE_DURATION.equals(type);
    }

    public boolean isScheduledForDay(String indonesianDayName) {
        if (DAY_EVERYDAY.equals(day) || day.isEmpty()) return true;
        return indonesianDayName != null && day.equalsIgnoreCase(indonesianDayName.trim());
    }

    public String getTargetSummary() {
        if (isSetsReps()) {
            String s = targetSets + " set × " + targetReps + " rep";
            if (targetWeightKg > 0) s += " • " + WorkoutLogic.formatDecimal(targetWeightKg) + " kg";
            return s;
        }
        String s = targetDurationMin + " mnt";
        if (targetDistanceKm > 0) s += " • " + WorkoutLogic.formatDecimal(targetDistanceKm) + " km";
        return s;
    }

    public String getMetaLabel() {
        String s = day + " • " + category + " • " + getTargetSummary();
        if (!session.isEmpty()) s += " • " + session;
        return s;
    }

    public ExerciseItem withSpec(String newName, String newCategory, String newType,
                                 int sets, int reps, double weightKg,
                                 int durationMin, double distanceKm, String newSession) {
        return withSpec(newName, newCategory, newType, sets, reps, weightKg,
                durationMin, distanceKm, newSession, this.day);
    }

    public ExerciseItem withSpec(String newName, String newCategory, String newType,
                                 int sets, int reps, double weightKg,
                                 int durationMin, double distanceKm, String newSession, String newDay) {
        return new ExerciseItem(id, newName, newCategory, newType, sets, reps, weightKg,
                durationMin, distanceKm, newSession, newDay);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("category", category);
        m.put("type", type);
        m.put("targetSets", targetSets);
        m.put("targetReps", targetReps);
        m.put("targetWeightKg", targetWeightKg);
        m.put("targetDurationMin", targetDurationMin);
        m.put("targetDistanceKm", targetDistanceKm);
        m.put("session", session);
        m.put("day", day);
        return m;
    }

    public static ExerciseItem fromMap(Map<String, Object> map) {
        if (map == null) return null;
        String name = WorkoutLogic.cleanText(asString(map.get("name")), WorkoutLogic.MAX_NAME_LEN);
        if (name.isEmpty()) return null;
        return new ExerciseItem(
                asString(map.get("id")),
                name,
                asString(map.get("category")),
                asString(map.get("type")),
                (int) Math.round(asNumber(map.get("targetSets"))),
                (int) Math.round(asNumber(map.get("targetReps"))),
                asNumber(map.get("targetWeightKg")),
                (int) Math.round(asNumber(map.get("targetDurationMin"))),
                asNumber(map.get("targetDistanceKm")),
                asString(map.get("session")),
                asString(map.get("day")));
    }

    static String asString(Object o) {
        return o instanceof String ? ((String) o).trim() : "";
    }

    static double asNumber(Object o) {
        if (o instanceof Number) {
            double d = ((Number) o).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) return 0.0;
            return d;
        }
        return 0.0;
    }
}

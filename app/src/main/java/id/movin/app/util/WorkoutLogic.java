package id.movin.app.util;

import id.movin.app.model.ExerciseItem;
import id.movin.app.model.WorkoutLog;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure domain logic for Movin' (no Android dependencies): dates, streaks, PRs, progress, ordering.
 */
public final class WorkoutLogic {
    public static final int MAX_EXERCISES = 200;
    public static final int MAX_LOGS = 5000;
    public static final int MAX_USERNAME_LEN = 25;
    public static final int MAX_NAME_LEN = 80;
    public static final int MAX_NOTES_LEN = 160;
    public static final int DEFAULT_WEEKLY_GOAL = 4;

    public static final List<String> CATEGORIES = Collections.unmodifiableList(
            Arrays.asList("Kekuatan", "Kardio", "Core", "Fleksibilitas"));
    public static final List<String> SESSIONS = Collections.unmodifiableList(
            Arrays.asList("Pagi", "Siang", "Sore", "Malam"));

    private static final String[] MONTHS_ID = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };
    private static final String[] MONTHS_SHORT_ID = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };
    private static final String[] DAYS_SHORT_ID = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
    private static final double EPS = 1e-9;

    public static final class DayStat {
        public final String dateKey;
        public final String shortDayLabel;
        public final int count;
        public final boolean isToday;

        public DayStat(String dateKey, String shortDayLabel, int count, boolean isToday) {
            this.dateKey = dateKey;
            this.shortDayLabel = shortDayLabel;
            this.count = count;
            this.isToday = isToday;
        }
    }

    public static final class ExerciseProgress {
        public final String exerciseId;
        public final String exerciseName;
        public final String category;
        public final String type;
        public final int totalSessions;
        public final String prLabel;
        public final String lastLabel;
        public final String trendLabel;
        public final int trendDirection;

        public ExerciseProgress(String exerciseId, String exerciseName, String category, String type,
                                int totalSessions, String prLabel, String lastLabel,
                                String trendLabel, int trendDirection) {
            this.exerciseId = exerciseId;
            this.exerciseName = exerciseName;
            this.category = category;
            this.type = type;
            this.totalSessions = totalSessions;
            this.prLabel = prLabel;
            this.lastLabel = lastLabel;
            this.trendLabel = trendLabel;
            this.trendDirection = trendDirection;
        }
    }

    private WorkoutLogic() {}

    /* ---------------- Dates ---------------- */

    public static String getLocalDateKey(LocalDate date) {
        LocalDate d = date != null ? date : LocalDate.now();
        return String.format(Locale.US, "%04d-%02d-%02d",
                d.getYear(), d.getMonthValue(), d.getDayOfMonth());
    }

    public static LocalDate parseDateKey(String key) {
        if (key == null || !key.matches("^\\d{4}-\\d{2}-\\d{2}$")) return null;
        try {
            return LocalDate.parse(key);
        } catch (Exception e) {
            return null;
        }
    }

    public static String getGreetingByHour(int hour) {
        if (hour >= 4 && hour < 11) return "Selamat Pagi";
        if (hour >= 11 && hour < 15) return "Selamat Siang";
        if (hour >= 15 && hour < 18) return "Selamat Sore";
        return "Selamat Malam";
    }

    public static String formatIndonesianDate(LocalDate date) {
        LocalDate d = date != null ? date : LocalDate.now();
        String dayName = dayNameId(d.getDayOfWeek());
        return dayName + ", " + d.getDayOfMonth() + " " + MONTHS_ID[d.getMonthValue() - 1] + " " + d.getYear();
    }

    public static String getIndonesianDayName(LocalDate date) {
        LocalDate d = date != null ? date : LocalDate.now();
        return dayNameId(d.getDayOfWeek());
    }

    public static String formatCompactIndonesianDate(LocalDate date) {
        LocalDate d = date != null ? date : LocalDate.now();
        return d.getDayOfMonth() + " " + MONTHS_SHORT_ID[d.getMonthValue() - 1] + " " + d.getYear();
    }

    public static String formatShortDateId(String dateKey, LocalDate today) {
        LocalDate d = parseDateKey(dateKey);
        if (d == null) return dateKey == null ? "" : dateKey;
        LocalDate t = today != null ? today : LocalDate.now();
        if (d.equals(t)) return "Hari Ini";
        if (d.equals(t.minusDays(1))) return "Kemarin";
        return d.getDayOfMonth() + " " + MONTHS_SHORT_ID[d.getMonthValue() - 1];
    }

    private static String dayNameId(DayOfWeek dow) {
        switch (dow) {
            case MONDAY: return "Senin";
            case TUESDAY: return "Selasa";
            case WEDNESDAY: return "Rabu";
            case THURSDAY: return "Kamis";
            case FRIDAY: return "Jumat";
            case SATURDAY: return "Sabtu";
            default: return "Minggu";
        }
    }

    /* ---------------- Numbers & text ---------------- */

    public static String formatDecimal(double val) {
        if (Math.abs(val - Math.rint(val)) < 0.005) {
            return String.valueOf((long) Math.rint(val));
        }
        String s = String.format(Locale.US, "%.2f", val);
        if (s.indexOf('.') >= 0) {
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    /**
     * Parses a non-negative decimal using either ',' or '.' as separator.
     * Returns 0.0 for empty input and Double.NaN when invalid, negative, or above maxVal.
     */
    public static double parsePositiveDouble(String raw, double maxVal) {
        if (raw == null) return 0.0;
        String s = raw.trim().replace(',', '.');
        if (s.isEmpty()) return 0.0;
        if (!s.matches("^\\d{0,7}(\\.\\d{0,3})?$") || s.equals(".")) return Double.NaN;
        try {
            double v = Double.parseDouble(s);
            if (Double.isNaN(v) || Double.isInfinite(v) || v < 0 || v > maxVal) return Double.NaN;
            return v;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /** Parses a non-negative integer. Returns 0 for empty input and -1 when invalid or above maxVal. */
    public static int parsePositiveInt(String raw, int maxVal) {
        if (raw == null) return 0;
        String s = raw.trim();
        if (s.isEmpty()) return 0;
        if (!s.matches("^\\d{1,6}$")) return -1;
        int v = Integer.parseInt(s);
        return v > maxVal ? -1 : v;
    }

    public static String cleanText(String raw, int maxLen) {
        if (raw == null) return "";
        String collapsed = raw.replaceAll("\\s+", " ").trim();
        if (collapsed.length() <= maxLen) return collapsed;
        int end = collapsed.offsetByCodePoints(0,
                Math.min(maxLen, collapsed.codePointCount(0, collapsed.length())));
        if (end > maxLen) {
            end = maxLen;
            if (end > 0 && Character.isHighSurrogate(collapsed.charAt(end - 1))) {
                end--;
            }
        }
        return collapsed.substring(0, end).trim();
    }

    public static String getMotivation(int totalExercises, int doneToday, int currentStreak) {
        if (totalExercises <= 0) return "Belum ada latihan. Tambahkan latihan pertamamu!";
        if (doneToday >= totalExercises) return "Luar biasa! Semua latihan hari ini tuntas. The Champ!";
        int left = totalExercises - doneToday;
        if (doneToday <= 0) {
            if (currentStreak > 0) {
                return "Streak " + currentStreak + " hari! Jangan putus, mulai latihan pertamamu hari ini.";
            }
            return "Saatnya bergerak! Mulai dari latihan #1 hari ini.";
        }
        if (currentStreak > 0) {
            return "Streak " + currentStreak + " hari aktif! Tinggal " + left + " latihan lagi hari ini.";
        }
        return "Bagus! Tinggal " + left + " latihan lagi hari ini. Teruskan!";
    }

    /* ---------------- Streaks & weekly stats ---------------- */

    private static Set<LocalDate> uniqueDates(List<WorkoutLog> logs) {
        Set<LocalDate> set = new HashSet<>();
        if (logs == null) return set;
        for (WorkoutLog l : logs) {
            LocalDate d = parseDateKey(l.date);
            if (d != null) set.add(d);
        }
        return set;
    }

    public static int calculateCurrentStreak(List<WorkoutLog> logs, LocalDate today) {
        LocalDate t = today != null ? today : LocalDate.now();
        Set<LocalDate> dates = uniqueDates(logs);
        LocalDate cursor = dates.contains(t) ? t : t.minusDays(1);
        int streak = 0;
        while (dates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    public static int calculateBestStreak(List<WorkoutLog> logs) {
        List<LocalDate> sorted = new ArrayList<>(uniqueDates(logs));
        Collections.sort(sorted);
        int best = 0;
        int run = 0;
        LocalDate prev = null;
        for (LocalDate d : sorted) {
            if (prev != null && prev.plusDays(1).equals(d)) {
                run++;
            } else {
                run = 1;
            }
            if (run > best) best = run;
            prev = d;
        }
        return best;
    }

    private static LocalDate mondayOf(LocalDate d) {
        return d.minusDays(d.getDayOfWeek().getValue() - 1);
    }

    public static int countActiveDaysInCurrentWeek(List<WorkoutLog> logs, LocalDate today) {
        LocalDate t = today != null ? today : LocalDate.now();
        LocalDate mon = mondayOf(t);
        LocalDate sun = mon.plusDays(6);
        int n = 0;
        for (LocalDate d : uniqueDates(logs)) {
            if (!d.isBefore(mon) && !d.isAfter(sun)) n++;
        }
        return n;
    }

    private static Map<LocalDate, Integer> countPerDate(List<WorkoutLog> logs) {
        Map<LocalDate, Integer> map = new HashMap<>();
        if (logs == null) return map;
        for (WorkoutLog l : logs) {
            LocalDate d = parseDateKey(l.date);
            if (d == null) continue;
            Integer c = map.get(d);
            map.put(d, c == null ? 1 : c + 1);
        }
        return map;
    }

    public static List<DayStat> getCurrentWeekActivity(List<WorkoutLog> logs, LocalDate today) {
        LocalDate t = today != null ? today : LocalDate.now();
        LocalDate mon = mondayOf(t);
        Map<LocalDate, Integer> counts = countPerDate(logs);
        List<DayStat> out = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            LocalDate d = mon.plusDays(i);
            Integer c = counts.get(d);
            out.add(new DayStat(getLocalDateKey(d), DAYS_SHORT_ID[i], c == null ? 0 : c, d.equals(t)));
        }
        return out;
    }

    public static List<DayStat> getLast7DaysStats(List<WorkoutLog> logs, LocalDate today) {
        LocalDate t = today != null ? today : LocalDate.now();
        Map<LocalDate, Integer> counts = countPerDate(logs);
        List<DayStat> out = new ArrayList<>(7);
        for (int i = 6; i >= 0; i--) {
            LocalDate d = t.minusDays(i);
            Integer c = counts.get(d);
            out.add(new DayStat(getLocalDateKey(d), DAYS_SHORT_ID[d.getDayOfWeek().getValue() - 1],
                    c == null ? 0 : c, i == 0));
        }
        return out;
    }

    /* ---------------- Personal records & progress ---------------- */

    public static boolean isNewPersonalRecord(ExerciseItem ex, WorkoutLog candidate,
                                              List<WorkoutLog> existingLogsForExercise) {
        if (candidate == null || existingLogsForExercise == null || existingLogsForExercise.isEmpty()) {
            return false;
        }
        boolean setsReps = ex != null ? ex.isSetsReps() : candidate.isSetsReps();
        if (setsReps) {
            double maxWeight = 0.0;
            for (WorkoutLog l : existingLogsForExercise) {
                if (l.weightKg > maxWeight) maxWeight = l.weightKg;
            }
            int maxRepsAtMax = 0;
            for (WorkoutLog l : existingLogsForExercise) {
                if (Math.abs(l.weightKg - maxWeight) < EPS && l.getTotalReps() > maxRepsAtMax) {
                    maxRepsAtMax = l.getTotalReps();
                }
            }
            if (candidate.weightKg > maxWeight + EPS) return true;
            return Math.abs(candidate.weightKg - maxWeight) < EPS && candidate.getTotalReps() > maxRepsAtMax;
        }
        double maxDist = 0.0;
        int maxDur = 0;
        for (WorkoutLog l : existingLogsForExercise) {
            if (l.distanceKm > maxDist) maxDist = l.distanceKm;
            if (l.durationMin > maxDur) maxDur = l.durationMin;
        }
        return (candidate.distanceKm > 0 && candidate.distanceKm > maxDist + EPS) || candidate.durationMin > maxDur;
    }

    private static String signed(double diff, String unit) {
        return (diff > 0 ? "+" : "-") + formatDecimal(Math.abs(diff)) + " " + unit;
    }

    public static ExerciseProgress computeExerciseProgress(ExerciseItem ex, List<WorkoutLog> allLogs) {
        List<WorkoutLog> mine = new ArrayList<>();
        if (allLogs != null) {
            for (WorkoutLog l : allLogs) {
                if (l.exerciseId.equals(ex.id)) mine.add(l);
            }
        }
        Collections.sort(mine, new Comparator<WorkoutLog>() {
            @Override
            public int compare(WorkoutLog a, WorkoutLog b) {
                return a.date.compareTo(b.date);
            }
        });

        if (mine.isEmpty()) {
            return new ExerciseProgress(ex.id, ex.name, ex.category, ex.type, 0,
                    "Belum ada rekor", "-", "Belum ada data", 0);
        }

        WorkoutLog last = mine.get(mine.size() - 1);
        String prLabel;
        if (ex.isSetsReps()) {
            WorkoutLog best = mine.get(0);
            for (WorkoutLog l : mine) {
                if (l.weightKg > best.weightKg + EPS
                        || (Math.abs(l.weightKg - best.weightKg) < EPS && l.getTotalReps() > best.getTotalReps())) {
                    best = l;
                }
            }
            if (best.weightKg > 0) {
                prLabel = "Maks " + formatDecimal(best.weightKg) + " kg (" + best.sets + "×" + best.reps + ")";
            } else {
                prLabel = "Maks " + best.getTotalReps() + " rep (" + best.sets + "×" + best.reps + ")";
            }
        } else {
            WorkoutLog bestDist = null;
            WorkoutLog bestDur = mine.get(0);
            for (WorkoutLog l : mine) {
                if (l.distanceKm > 0 && (bestDist == null || l.distanceKm > bestDist.distanceKm + EPS)) bestDist = l;
                if (l.durationMin > bestDur.durationMin) bestDur = l;
            }
            if (bestDist != null) {
                prLabel = "Maks " + formatDecimal(bestDist.distanceKm) + " km • " + bestDist.durationMin + " mnt";
            } else {
                prLabel = "Maks " + bestDur.durationMin + " mnt";
            }
        }

        String trendLabel;
        int dir = 0;
        if (mine.size() < 2) {
            trendLabel = "Sesi pertama";
        } else {
            WorkoutLog prev = mine.get(mine.size() - 2);
            double diff;
            String unit;
            if (ex.isSetsReps()) {
                if ((last.weightKg > 0 || prev.weightKg > 0) && Math.abs(last.weightKg - prev.weightKg) > EPS) {
                    diff = last.weightKg - prev.weightKg;
                    unit = "kg";
                } else {
                    diff = last.getTotalReps() - prev.getTotalReps();
                    unit = "rep";
                }
            } else {
                if ((last.distanceKm > 0 || prev.distanceKm > 0) && Math.abs(last.distanceKm - prev.distanceKm) > EPS) {
                    diff = last.distanceKm - prev.distanceKm;
                    unit = "km";
                } else {
                    diff = last.durationMin - prev.durationMin;
                    unit = "mnt";
                }
            }
            if (Math.abs(diff) < EPS) {
                trendLabel = "Stabil";
            } else {
                trendLabel = signed(diff, unit);
                dir = diff > 0 ? 1 : -1;
            }
        }
        return new ExerciseProgress(ex.id, ex.name, ex.category, ex.type, mine.size(),
                prLabel, last.getResultSummary(), trendLabel, dir);
    }

    /* ---------------- Ordering & defaults ---------------- */

    public static List<ExerciseItem> reorderByIds(List<ExerciseItem> items, List<String> orderedIds) {
        Map<String, ExerciseItem> byId = new LinkedHashMap<>();
        for (ExerciseItem item : items) {
            byId.put(item.id, item);
        }
        Set<String> used = new HashSet<>();
        List<ExerciseItem> result = new ArrayList<>(items.size());
        if (orderedIds != null) {
            for (String id : orderedIds) {
                ExerciseItem match = byId.get(id);
                if (match != null && used.add(id)) {
                    result.add(match);
                }
            }
        }
        for (ExerciseItem item : items) {
            if (used.add(item.id)) {
                result.add(item);
            }
        }
        return result;
    }

    public static List<ExerciseItem> defaultStarterExercises() {
        List<ExerciseItem> list = new ArrayList<>();
        list.add(new ExerciseItem(null, "Push-Up", "Kekuatan", ExerciseItem.TYPE_SETS_REPS, 3, 15, 0, 0, 0, "Pagi"));
        list.add(new ExerciseItem(null, "Squat", "Kekuatan", ExerciseItem.TYPE_SETS_REPS, 3, 20, 0, 0, 0, "Pagi"));
        list.add(new ExerciseItem(null, "Plank", "Core", ExerciseItem.TYPE_DURATION, 0, 0, 0, 3, 0, "Pagi"));
        list.add(new ExerciseItem(null, "Jogging / Lari", "Kardio", ExerciseItem.TYPE_DURATION, 0, 0, 0, 25, 3.0, "Sore"));
        list.add(new ExerciseItem(null, "Peregangan / Stretching", "Fleksibilitas", ExerciseItem.TYPE_DURATION, 0, 0, 0, 10, 0, "Malam"));
        return list;
    }
}

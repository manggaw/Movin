import id.movin.app.model.ExerciseItem;
import id.movin.app.model.WorkoutLog;
import id.movin.app.util.JsonMini;
import id.movin.app.util.WorkoutLogic;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TestSuite {
    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("Test failed: " + msg);
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        // 1. Local date, Indonesian formatting, short date labels & decimal helpers
        LocalDate today = LocalDate.of(2026, 11, 28);
        check("2026-11-28".equals(WorkoutLogic.getLocalDateKey(today)), "date key");
        check("Sabtu, 28 November 2026".equals(WorkoutLogic.formatIndonesianDate(today)), "Indonesian date");
        check("Sabtu".equals(WorkoutLogic.getIndonesianDayName(today)), "day name");
        check("28 Nov 2026".equals(WorkoutLogic.formatCompactIndonesianDate(today)), "compact date");
        check("Hari Ini".equals(WorkoutLogic.formatShortDateId("2026-11-28", today)), "today label");
        check("Kemarin".equals(WorkoutLogic.formatShortDateId("2026-11-27", today)), "yesterday label");
        check("25 Nov".equals(WorkoutLogic.formatShortDateId("2026-11-25", today)), "older short label");
        check("20".equals(WorkoutLogic.formatDecimal(20.0)), "whole decimal");
        check("22.5".equals(WorkoutLogic.formatDecimal(22.5)), "fraction decimal");
        check(Math.abs(WorkoutLogic.parsePositiveDouble("22,5", 999) - 22.5) < 1e-6, "comma decimal parse");
        check(Double.isNaN(WorkoutLogic.parsePositiveDouble("abc", 999)), "invalid decimal");

        // 2. Greeting pools (120 custom greetings) & motivation
        check("Selamat Pagi".equals(WorkoutLogic.getGreetingByHour(6)), "morning");
        check("Selamat Siang".equals(WorkoutLogic.getGreetingByHour(12)), "noon");
        check("Selamat Sore".equals(WorkoutLogic.getGreetingByHour(16)), "afternoon");
        check("Selamat Malam".equals(WorkoutLogic.getGreetingByHour(21)), "night");
        check(WorkoutLogic.GREETINGS_MORNING.size() == 30, "30 morning greetings");
        check(WorkoutLogic.GREETINGS_NOON.size() == 30, "30 noon greetings");
        check(WorkoutLogic.GREETINGS_AFTERNOON.size() == 30, "30 afternoon greetings");
        check(WorkoutLogic.GREETINGS_NIGHT.size() == 30, "30 night greetings");
        java.util.Random rng = new java.util.Random(42L);
        int prevIdx = 5;
        for (int k = 0; k < 50; k++) {
            int nextIdx = WorkoutLogic.pickRandomGreetingIndex(WorkoutLogic.PERIOD_MORNING, prevIdx, rng);
            check(nextIdx >= 0 && nextIdx < 30 && nextIdx != prevIdx, "non-repeating random greeting");
            prevIdx = nextIdx;
        }
        check(WorkoutLogic.getMotivation(5, 5, 3).contains("The Champ!"), "all done motivation");

        // 3. ExerciseItem summaries & weekly day schedule
        ExerciseItem pushUp = new ExerciseItem("ex1", "Push-Up", "Kekuatan",
                ExerciseItem.TYPE_SETS_REPS, 3, 15, 0, 0, 0, "Pagi", "Senin");
        ExerciseItem bench = new ExerciseItem("ex2", "Bench Press", "Kekuatan",
                ExerciseItem.TYPE_SETS_REPS, 4, 10, 42.5, 0, 0, "", "Kamis");
        ExerciseItem run = new ExerciseItem("ex3", "Lari", "Kardio",
                ExerciseItem.TYPE_DURATION, 0, 0, 0, 25, 4.5, "Sore", ExerciseItem.DAY_EVERYDAY);
        check("Senin".equals(pushUp.day) && pushUp.isScheduledForDay("Senin") && !pushUp.isScheduledForDay("Selasa"),
                "Monday schedule");
        check(run.isScheduledForDay("Senin") && run.isScheduledForDay("Minggu"), "everyday schedule");
        check("Hari Senin".equals(WorkoutLogic.getDayContainerTitle("Senin")), "container title Senin");
        check("Setiap Hari".equals(WorkoutLogic.getDayContainerTitle(ExerciseItem.DAY_EVERYDAY)), "container title everyday");
        check("3 set × 15 rep".equals(pushUp.getTargetSummary()), "bodyweight summary");
        check("4 set × 10 rep • 42.5 kg".equals(bench.getTargetSummary()), "weighted summary");
        check("25 mnt • 4.5 km".equals(run.getTargetSummary()), "cardio summary");

        // 4. Streaks (ongoing from yesterday + active today + best streak) & weekly stats
        WorkoutLog l1 = new WorkoutLog("l1", "ex1", "Push-Up", "Kekuatan",
                ExerciseItem.TYPE_SETS_REPS, "2026-11-25", 3, 15, 0, 0, 0, "");
        WorkoutLog l2 = new WorkoutLog("l2", "ex1", "Push-Up", "Kekuatan",
                ExerciseItem.TYPE_SETS_REPS, "2026-11-26", 3, 16, 0, 0, 0, "");
        WorkoutLog l3 = new WorkoutLog("l3", "ex1", "Push-Up", "Kekuatan",
                ExerciseItem.TYPE_SETS_REPS, "2026-11-27", 3, 18, 0, 0, 0, "");
        List<WorkoutLog> logsYesterday = Arrays.asList(l1, l2, l3);
        check(WorkoutLogic.calculateCurrentStreak(logsYesterday, today) == 3, "streak kept before today's workout");

        WorkoutLog l4 = new WorkoutLog("l4", "ex3", "Lari", "Kardio",
                ExerciseItem.TYPE_DURATION, "2026-11-28", 0, 0, 0, 30, 5.2, "Mantap");
        List<WorkoutLog> logsToday = Arrays.asList(l1, l2, l3, l4);
        check(WorkoutLogic.calculateCurrentStreak(logsToday, today) == 4, "streak incremented today");
        check(WorkoutLogic.calculateBestStreak(logsToday) == 4, "best streak");
        check(WorkoutLogic.countActiveDaysInCurrentWeek(logsToday, today) == 4, "active days in week");
        List<WorkoutLogic.DayStat> stats7 = WorkoutLogic.getLast7DaysStats(logsToday, today);
        check(stats7.size() == 7 && stats7.get(6).isToday && stats7.get(6).count == 1, "last 7 days stats");

        // 5. PR detection & progress trend
        WorkoutLog newPr = new WorkoutLog("l5", "ex1", "Push-Up", "Kekuatan",
                ExerciseItem.TYPE_SETS_REPS, "2026-11-28", 3, 20, 0, 0, 0, "");
        check(WorkoutLogic.isNewPersonalRecord(pushUp, newPr, logsYesterday), "bodyweight PR detected");
        check(!WorkoutLogic.isNewPersonalRecord(pushUp, l1, Collections.<WorkoutLog>emptyList()), "first log not PR");

        WorkoutLogic.ExerciseProgress prog = WorkoutLogic.computeExerciseProgress(pushUp, logsYesterday);
        check(prog.totalSessions == 3, "progress session count");
        check(prog.trendDirection > 0 && "+6 rep".equals(prog.trendLabel), "positive rep trend: " + prog.trendLabel);

        // 6. Reorder
        List<ExerciseItem> reordered = WorkoutLogic.reorderByIds(
                Arrays.asList(pushUp, bench, run),
                Arrays.asList("ex3", "ex1")
        );
        check(reordered.size() == 3
                && "ex3".equals(reordered.get(0).id)
                && "ex1".equals(reordered.get(1).id)
                && "ex2".equals(reordered.get(2).id), "reorder order");

        // 7. JSON v2 roundtrip with special characters
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("version", 2);
        root.put("app", "Movin'");
        root.put("username", "Angga \"The Champ\" \\ Test");
        root.put("weeklyGoal", 5);
        root.put("exercises", Arrays.asList(bench.toMap()));
        root.put("logs", Arrays.asList(l4.toMap()));

        String json = JsonMini.stringify(root, true);
        Map<String, Object> parsed = (Map<String, Object>) JsonMini.parse(json);
        check("Angga \"The Champ\" \\ Test".equals(parsed.get("username")), "username roundtrip");
        List<Object> exList = (List<Object>) parsed.get("exercises");
        ExerciseItem restoredEx = ExerciseItem.fromMap((Map<String, Object>) exList.get(0));
        check(restoredEx != null && Math.abs(restoredEx.targetWeightKg - 42.5) < 1e-6
                && "Kamis".equals(restoredEx.day), "exercise roundtrip with day");
        List<Object> logList = (List<Object>) parsed.get("logs");
        WorkoutLog restoredLog = WorkoutLog.fromMap((Map<String, Object>) logList.get(0));
        check(restoredLog != null && "30 mnt • 5.2 km".equals(restoredLog.getResultSummary()), "log roundtrip");

        // 8. Daily grouped history summaries (performed + missed exercises per day)
        List<WorkoutLogic.DayHistorySummary> hist = WorkoutLogic.buildDailyHistorySummaries(
                Arrays.asList(pushUp, bench, run),
                logsToday,
                today,
                "2026-11-26");
        check(hist.size() >= 6, "includes Mon..Sat of current week");
        WorkoutLogic.DayHistorySummary satSummary = hist.get(0);
        check("2026-11-28".equals(satSummary.dateKey) && "Hari Sabtu".equals(satSummary.containerTitle),
                "newest day first is Sabtu");
        check(satSummary.doneLogs.size() == 1 && satSummary.missedExercises.isEmpty(),
                "Sabtu has Lari done and 0 missed");
        WorkoutLogic.DayHistorySummary thuSummary = null;
        for (WorkoutLogic.DayHistorySummary dhs : hist) {
            if ("2026-11-26".equals(dhs.dateKey)) thuSummary = dhs;
        }
        check(thuSummary != null && "Hari Kamis".equals(thuSummary.containerTitle), "Kamis exists");
        check(thuSummary.doneLogs.size() == 1 && thuSummary.missedExercises.size() == 2,
                "Kamis shows 1 done (Push-Up log) and 2 missed scheduled (Bench Press + Lari)");

        System.out.println("JAVA_UNIT_TESTS_PASSED");
    }
}

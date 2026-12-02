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
import java.util.Random;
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

    public static final int PERIOD_MORNING = 0;
    public static final int PERIOD_NOON = 1;
    public static final int PERIOD_AFTERNOON = 2;
    public static final int PERIOD_NIGHT = 3;

    public static final List<String> CATEGORIES = Collections.unmodifiableList(
            Arrays.asList("Kekuatan", "Kardio", "Core", "Fleksibilitas"));
    public static final List<String> SESSIONS = Collections.unmodifiableList(
            Arrays.asList("Pagi", "Siang", "Sore", "Malam"));
    public static final List<String> WEEK_DAYS = Collections.unmodifiableList(
            Arrays.asList("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"));
    public static final List<String> SCHEDULE_DAYS = Collections.unmodifiableList(
            Arrays.asList("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu",
                    ExerciseItem.DAY_EVERYDAY));

    public static final List<String> GREETINGS_MORNING = Collections.unmodifiableList(Arrays.asList(
            "Pagi Sir, mood aman kan? 😿",
            "Izin hadir tepat waktu Sir! 😺",
            "Kopinya sudah siap Sir? ☕🐈",
            "Pagi Sir, jangan galak-galak dulu ya 🙀",
            "Siap menerima arahan pagi, Sir! 😼",
            "Wah, pagi-pagi aura bosnya udah keluar",
            "Pagi Sir! Semoga hari ini tanpa revisi 😺",
            "Masih ngantuk, tapi takut telat Sir 🐈\u200D⬛",
            "Lapor Sir, nyawa baru terkumpul 50% 🐱",
            "Pagi cerah, semanis senyum Sir (semoga) 😼",
            "Absen pagi sebelum dicariin Sir! 🐾",
            "Pagi Sir, hari ini aman terkendali?",
            "Udah sarapan Sir? Biar nggak galak 😺",
            "Pagi Sir! Siap kerja, siap salah 🙀",
            "Semangat pagi Sir, bawahan siap siaga 🐈",
            "Pagi-pagi udah rapi aja nih Sir",
            "Izin melintas pagi-pagi, Sir 🐈\u200D⬛",
            "Pagi Sir, mata masih sepet tapi hati taat 😿",
            "Halo pagi Sir, ada misi rahasia hari ini? 😼",
            "Pagi Sir! Jangan kasih tugas dadakan ya hehe 😺",
            "Kucing aja masih tidur, kita udah kerja Sir 🐈",
            "Pagi Sir, aura produktifnya bikin merinding",
            "Laporan pagi: kopi aman, mental siap Sir! 🐱",
            "Pagi Sir, hari ini nggak marah-marah kan? 🙀",
            "Selamat pagi Sir, izin numpang cari rezeki 😼",
            "Pagi Sir! Keren banget hari ini (biar aman) 😺",
            "Baru melek langsung inget kerjaan Sir 🐈\u200D⬛",
            "Pagi Sir, semoga sinyal dan mood sama-sama bagus",
            "Siap tempur pagi ini Sir! (gemeter dikit) 😿",
            "Pagi Sir, semangat mencari cuan! 🐾"
    ));

    public static final List<String> GREETINGS_NOON = Collections.unmodifiableList(Arrays.asList(
            "Siang Sir! Sudah makan biar nggak sensi? 😺",
            "Panas banget Sir, sepanas deadline 🙀",
            "Izin bernapas sebentar, siang Sir! 🐈",
            "Siang Sir, masih kuat kan? Saya hampir tumbang 😿",
            "Makan siang apa nih Sir? Traktir? Bercanda Sir 😼",
            "Siang Sir! Aman, saya nggak tidur kok 🐈\u200D⬛",
            "Jam rawan ngantuk nih Sir, izin melek 🐱",
            "Siang Sir, muka saya tegang karena fokus ya",
            "Halo siang Sir, belum ada revisi susulan kan? 🙀",
            "Semangat siang Sir! Jangan lupa minum air 😺",
            "Siang-siang gini enaknya... ya tetep kerja Sir 😼",
            "Lapor siang Sir, progres aman (semoga) 🐾",
            "Siang Sir, auranya makin menyala kayak matahari",
            "Izin isi bensin perut dulu ya Sir 🐈",
            "Siang Sir! Kalau saya melamun, itu lagi mikir 😺",
            "Ngantuk banget Sir, tapi lebih takut dipelototin 🙀",
            "Siang Sir, mood siang ini masih hijau kan? 🐱",
            "Kerja keras bagai kucing kejar laser, siang Sir! 🐈\u200D⬛",
            "Siang Sir! Ada yang bisa saya bantu? (jangan berat-berat) 😿",
            "Istirahat siang dulu Sir, biar nggak ngegas 😼",
            "Siang Sir, AC dingin tapi tetep keringetan nih",
            "Halo Sir, siang-siang gini kopinya nambah? ☕😺",
            "Siang Sir! Saya standby sebelum dipanggil 🐾",
            "Udah tengah hari Sir, bertahan dikit lagi! 🐈",
            "Siang Sir, izin setor muka biar nggak dikira kabur 🙀",
            "Panas di luar, adem di hati kalau nggak dimarahin Sir 😼",
            "Siang Sir! Semoga siang ini damai sentosa",
            "Lapor Sir, mata 5 watt tapi siap perintah 🐈\u200D⬛",
            "Siang Sir, makan dulu yuk (saya di pojokan aja) 😿",
            "Tetap semangat siang ini Sir! 😺"
    ));

    public static final List<String> GREETINGS_AFTERNOON = Collections.unmodifiableList(Arrays.asList(
            "Sore Sir! Nggak ada lembur kan hari ini? 🙀",
            "Sore Sir, jam pulang sudah memanggil-manggil 😺",
            "Semangat sore Sir! Baterai saya tinggal 10% 🐈",
            "Sore Sir, jangan kasih tugas jam segini ya hehe 😿",
            "Izin beres-beres mental buat pulang, sore Sir! 😼",
            "Sore-sore gini enaknya ngopi santai, Sir ☕🐱",
            "Sore Sir! Masih semangat banget, nggak capek?",
            "Lapor sore Sir, kerjaan aman, jiwa mulai melayang 🐈\u200D⬛",
            "Sore Sir, senja indah tapi lebih indah pulang tepat waktu 😺",
            "Jangan lembur-lembur Sir, kasihan saya—eh kasihan Sir 🙀",
            "Sore Sir! Ada pesan terakhir sebelum pulang? 🐾",
            "Muka lelah tapi tetep hormat, sore Sir! 😿",
            "Sore Sir, izin melirik jam dinding dikit 😼",
            "Udah sore aja nih Sir, cepet banget (alhamdulillah)",
            "Sore Sir! Semoga pulang tanpa bawa beban pikiran 🐈",
            "Halo sore Sir, kucing di rumah udah nungguin nih 🐱",
            "Sore Sir, mood sore ini masih ramah di kantong kan? 😺",
            "Siap closing hari ini Sir! Tanpa drama ya 🙀",
            "Sore Sir! Butuh cemilan sore biar makin santai? 😼",
            "Izin peregangan dulu Sir, punggung udah bunyi 🐈\u200D⬛",
            "Sore Sir, kalau saya jalan cepet itu bukan kabur ya 😿",
            "Menuju garis finis hari ini, sore Sir! 🐾",
            "Sore Sir! Hari ini saya lulus ujian kan? 😺",
            "Sore-sore kok Sir makin fokus, saya jadi takut 🙀",
            "Sore Sir, izin pamit dari kelelahan sebentar",
            "Semangat sore Sir, dikit lagi rebahan! 🐈",
            "Sore Sir! Terima kasih hari ini nggak terlalu seram 😼",
            "Udah jam rawan kangen kasur nih Sir 🐱",
            "Sore Sir, laporan beres, izin siap-siap meluncur? 😺",
            "Selamat sore Sir, sehat-sehat selalu biar tetap baik! 🐈\u200D⬛"
    ));

    public static final List<String> GREETINGS_NIGHT = Collections.unmodifiableList(Arrays.asList(
            "Malam Sir! Chat malam-malam bikin deg-degan nih 🙀",
            "Malam Sir, belum tidur atau lagi cari mangsa? 😼",
            "Izin hadir malam-malam Sir, aman kan? 😿",
            "Malam Sir! Jangan bilang ada revisi jam segini 🐈\u200D⬛",
            "Halo malam Sir, masih lembur? Salut sih 😺",
            "Malam Sir, mata udah merem tapi HP tetep standby 🐱",
            "Kaget ada notif malam dari Sir, langsung melek! 🙀",
            "Malam Sir! Istirahat dong, jangan kerja terus 🐈",
            "Izin muncul sebentar sebelum hibernasi, malam Sir 😼",
            "Malam Sir, semoga ini bukan chat tugas dadakan ya 😿",
            "Selamat malam Sir, waktunya mematikan mode garang 😺",
            "Malam-malam begadang mikirin apa nih Sir?",
            "Malam Sir! Siap terima perintah, asal besok ngerjainnya 🐾",
            "Halo malam Sir, suara jangkrik kalah serem sama notif Sir 🙀",
            "Malam Sir, jangan lupa tidur biar besok nggak galak 😼",
            "Masih melek Sir? Sama, tapi saya lagi overthinking 🐈\u200D⬛",
            "Malam Sir! Izin rebahan dengan penuh rasa hormat 😺",
            "Selamat malam Sir, hari ini sudah hebat banget! 🐱",
            "Malam Sir, kalau saya slowres berarti ketiduran ya 😿",
            "Udah malam Sir, laptopnya juga butuh istirahat 🐈",
            "Malam Sir! Aura bosnya tetap kerasa sampai malam",
            "Izin pamit ke alam mimpi dulu ya Sir 😼",
            "Malam Sir, notif dari Sir lebih ampuh dari kopi 🙀",
            "Selamat malam Sir, semoga mimpi indah tanpa kerjaan 😺",
            "Malam-malam gini masih produktif, ngeri banget Sir 🐈\u200D⬛",
            "Malam Sir! Aman, saya belum hilang dari peredaran 🐾",
            "Istirahat yang cukup Sir, biar besok mood-nya cerah 🐱",
            "Malam Sir, izin off mode kerja dulu ya (kalau boleh) 😿",
            "Selamat malam Sir, sampai ketemu besok dengan mental baru! 😼",
            "Malam Sir! Jangan lupa tidur, besok kita berjuang lagi 🐈"
    ));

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

    public static final class DayHistorySummary {
        public final String dateKey;
        public final String dayName;
        public final String containerTitle;
        public final String dateLabel;
        public final boolean isToday;
        public final boolean isFuture;
        public final List<WorkoutLog> doneLogs;
        public final List<ExerciseItem> missedExercises;

        public DayHistorySummary(String dateKey, String dayName, String containerTitle, String dateLabel,
                                 boolean isToday, boolean isFuture,
                                 List<WorkoutLog> doneLogs, List<ExerciseItem> missedExercises) {
            this.dateKey = dateKey;
            this.dayName = dayName;
            this.containerTitle = containerTitle;
            this.dateLabel = dateLabel;
            this.isToday = isToday;
            this.isFuture = isFuture;
            this.doneLogs = doneLogs;
            this.missedExercises = missedExercises;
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

    public static int getGreetingPeriod(int hour) {
        if (hour >= 4 && hour < 11) return PERIOD_MORNING;
        if (hour >= 11 && hour < 15) return PERIOD_NOON;
        if (hour >= 15 && hour < 18) return PERIOD_AFTERNOON;
        return PERIOD_NIGHT;
    }

    public static List<String> getGreetingsForPeriod(int period) {
        switch (period) {
            case PERIOD_MORNING: return GREETINGS_MORNING;
            case PERIOD_NOON: return GREETINGS_NOON;
            case PERIOD_AFTERNOON: return GREETINGS_AFTERNOON;
            default: return GREETINGS_NIGHT;
        }
    }

    public static int pickRandomGreetingIndex(int period, int previousIndex, Random rng) {
        List<String> pool = getGreetingsForPeriod(period);
        int size = pool.size();
        if (size <= 1) return 0;
        Random r = rng != null ? rng : new Random();
        int idx = r.nextInt(size);
        if (idx == previousIndex) {
            idx = (idx + 1 + r.nextInt(size - 1)) % size;
        }
        return idx;
    }

    public static String getGreetingAt(int period, int index) {
        List<String> pool = getGreetingsForPeriod(period);
        if (pool.isEmpty()) return "Halo Sir!";
        int safe = ((index % pool.size()) + pool.size()) % pool.size();
        return pool.get(safe);
    }

    public static String normalizeScheduleDay(String raw) {
        if (raw == null) return ExerciseItem.DAY_EVERYDAY;
        String t = raw.trim();
        for (String d : WEEK_DAYS) {
            if (d.equalsIgnoreCase(t)) return d;
        }
        return ExerciseItem.DAY_EVERYDAY;
    }

    public static String getDayContainerTitle(String scheduleDay) {
        String norm = normalizeScheduleDay(scheduleDay);
        if (ExerciseItem.DAY_EVERYDAY.equals(norm)) {
            return ExerciseItem.DAY_EVERYDAY;
        }
        return "Hari " + norm;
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

    /**
     * Groups workout history strictly by calendar day (newest first), combining performed workouts
     * and unperformed scheduled exercises for each day so the History screen can render read-only
     * day-by-day breakdowns.
     */
    public static List<DayHistorySummary> buildDailyHistorySummaries(
            List<ExerciseItem> exercises, List<WorkoutLog> logs, LocalDate today, String focusDateKey) {
        LocalDate t = today != null ? today : LocalDate.now();
        LocalDate mon = mondayOf(t);

        Set<LocalDate> dateSet = new HashSet<>();
        LocalDate cursor = mon;
        while (!cursor.isAfter(t)) {
            dateSet.add(cursor);
            cursor = cursor.plusDays(1);
        }

        Map<String, List<WorkoutLog>> logsByDate = new HashMap<>();
        if (logs != null) {
            for (WorkoutLog l : logs) {
                LocalDate d = parseDateKey(l.date);
                if (d == null) continue;
                dateSet.add(d);
                List<WorkoutLog> bucket = logsByDate.get(l.date);
                if (bucket == null) {
                    bucket = new ArrayList<>();
                    logsByDate.put(l.date, bucket);
                }
                bucket.add(l);
            }
        }

        LocalDate focusDate = parseDateKey(focusDateKey);
        if (focusDate != null) {
            dateSet.add(focusDate);
        }

        List<LocalDate> sortedDates = new ArrayList<>(dateSet);
        Collections.sort(sortedDates, new Comparator<LocalDate>() {
            @Override
            public int compare(LocalDate a, LocalDate b) {
                return b.compareTo(a);
            }
        });

        List<DayHistorySummary> result = new ArrayList<>(sortedDates.size());
        for (LocalDate d : sortedDates) {
            String dk = getLocalDateKey(d);
            String dayName = getIndonesianDayName(d);
            List<WorkoutLog> done = logsByDate.containsKey(dk)
                    ? new ArrayList<>(logsByDate.get(dk))
                    : new ArrayList<WorkoutLog>();
            Set<String> doneIds = new HashSet<>();
            for (WorkoutLog l : done) {
                doneIds.add(l.exerciseId);
            }

            List<ExerciseItem> missed = new ArrayList<>();
            if (exercises != null) {
                for (ExerciseItem ex : exercises) {
                    if (ex.isScheduledForDay(dayName) && !doneIds.contains(ex.id)) {
                        missed.add(ex);
                    }
                }
            }

            String dateLabel;
            if (d.equals(t)) {
                dateLabel = "Hari Ini • " + formatCompactIndonesianDate(d);
            } else if (d.equals(t.minusDays(1))) {
                dateLabel = "Kemarin • " + formatCompactIndonesianDate(d);
            } else {
                dateLabel = formatCompactIndonesianDate(d);
            }

            result.add(new DayHistorySummary(
                    dk,
                    dayName,
                    getDayContainerTitle(dayName),
                    dateLabel,
                    d.equals(t),
                    d.isAfter(t),
                    Collections.unmodifiableList(done),
                    Collections.unmodifiableList(missed)));
        }
        return result;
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
        list.add(new ExerciseItem(null, "Push-Up", "Kekuatan", ExerciseItem.TYPE_SETS_REPS,
                3, 15, 0, 0, 0, "Pagi", "Senin"));
        list.add(new ExerciseItem(null, "Squat", "Kekuatan", ExerciseItem.TYPE_SETS_REPS,
                3, 20, 0, 0, 0, "Pagi", "Rabu"));
        list.add(new ExerciseItem(null, "Plank", "Core", ExerciseItem.TYPE_DURATION,
                0, 0, 0, 3, 0, "Pagi", "Jumat"));
        list.add(new ExerciseItem(null, "Jogging / Lari", "Kardio", ExerciseItem.TYPE_DURATION,
                0, 0, 0, 25, 3.0, "Sore", "Sabtu"));
        list.add(new ExerciseItem(null, "Peregangan / Stretching", "Fleksibilitas", ExerciseItem.TYPE_DURATION,
                0, 0, 0, 10, 0, "Malam", ExerciseItem.DAY_EVERYDAY));
        return list;
    }
}

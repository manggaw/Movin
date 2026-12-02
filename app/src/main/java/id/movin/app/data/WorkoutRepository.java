package id.movin.app.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;
import id.movin.app.model.ExerciseItem;
import id.movin.app.model.WorkoutLog;
import id.movin.app.util.JsonMini;
import id.movin.app.util.WorkoutLogic;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Local offline storage repository backed by Android SharedPreferences.
 */
public final class WorkoutRepository {
    private static final String PREFS_NAME = "movin_workout_store_v1";
    private static final String KEY_STATE_JSON = "state_json";
    private static final String AVATAR_FILENAME = "profile_avatar.jpg";
    private static final String DEFAULT_USERNAME = "Champ";

    public static final class DeletedExercise {
        public final ExerciseItem item;
        public final int index;

        public DeletedExercise(ExerciseItem item, int index) {
            this.item = item;
            this.index = index;
        }
    }

    public static final class DeletedLogs {
        public final List<WorkoutLog> removed;

        public DeletedLogs(List<WorkoutLog> removed) {
            this.removed = removed;
        }
    }

    public static final class LogResult {
        public final WorkoutLog log;
        public final boolean isPersonalRecord;

        public LogResult(WorkoutLog log, boolean isPersonalRecord) {
            this.log = log;
            this.isPersonalRecord = isPersonalRecord;
        }
    }

    public static final class ImportResult {
        public final int exerciseCount;
        public final int logCount;

        public ImportResult(int exerciseCount, int logCount) {
            this.exerciseCount = exerciseCount;
            this.logCount = logCount;
        }
    }

    private final Context appContext;
    private final SharedPreferences prefs;
    private final File avatarFile;
    private final Random greetingRandom = new Random();
    private Bitmap avatarBitmap = null;
    private String username = DEFAULT_USERNAME;
    private int weeklyGoal = WorkoutLogic.DEFAULT_WEEKLY_GOAL;
    private final List<ExerciseItem> exercises = new ArrayList<>();
    private final List<WorkoutLog> logs = new ArrayList<>();

    public WorkoutRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.avatarFile = new File(context.getFilesDir(), AVATAR_FILENAME);
        load();
        loadAvatarFromDisk();
    }

    @SuppressWarnings("unchecked")
    private void load() {
        String raw = prefs.getString(KEY_STATE_JSON, null);
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                Object parsed = JsonMini.parse(raw);
                if (parsed instanceof Map) {
                    applyParsedState((Map<String, Object>) parsed);
                    return;
                }
            } catch (Exception ignored) {
                // Fall back to clean defaults if corrupted
            }
        }
        resetToDefaults();
        persist();
    }

    private void resetToDefaults() {
        username = DEFAULT_USERNAME;
        weeklyGoal = WorkoutLogic.DEFAULT_WEEKLY_GOAL;
        exercises.clear();
        exercises.addAll(WorkoutLogic.defaultStarterExercises());
        logs.clear();
    }

    @SuppressWarnings("unchecked")
    private ImportResult applyParsedState(Map<String, Object> root) {
        Object rawExercises = root.get("exercises");
        if (!(rawExercises instanceof List)) {
            throw new IllegalArgumentException("Format daftar latihan tidak ditemukan.");
        }
        Object rawName = root.get("username");
        String cleanName = WorkoutLogic.cleanText(rawName == null ? "" : String.valueOf(rawName),
                WorkoutLogic.MAX_USERNAME_LEN);
        if (cleanName.isEmpty()) cleanName = DEFAULT_USERNAME;

        int goal = WorkoutLogic.DEFAULT_WEEKLY_GOAL;
        Object rawGoal = root.get("weeklyGoal");
        if (rawGoal instanceof Number) {
            goal = Math.max(1, Math.min(7, ((Number) rawGoal).intValue()));
        }

        List<ExerciseItem> nextEx = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (Object elem : (List<Object>) rawExercises) {
            if (nextEx.size() >= WorkoutLogic.MAX_EXERCISES) break;
            if (elem instanceof Map) {
                ExerciseItem item = ExerciseItem.fromMap((Map<String, Object>) elem);
                if (item != null) {
                    String uniqueId = seenIds.add(item.id) ? item.id : ExerciseItem.newId();
                    seenIds.add(uniqueId);
                    nextEx.add(new ExerciseItem(uniqueId, item.name, item.category, item.type,
                            item.targetSets, item.targetReps, item.targetWeightKg,
                            item.targetDurationMin, item.targetDistanceKm, item.session, item.day));
                }
            }
        }

        List<WorkoutLog> nextLogs = new ArrayList<>();
        Set<String> seenLogIds = new HashSet<>();
        Object rawLogs = root.get("logs");
        if (rawLogs instanceof List) {
            for (Object elem : (List<Object>) rawLogs) {
                if (nextLogs.size() >= WorkoutLogic.MAX_LOGS) break;
                if (elem instanceof Map) {
                    WorkoutLog l = WorkoutLog.fromMap((Map<String, Object>) elem);
                    if (l != null) {
                        if (!seenLogIds.add(l.id)) {
                            l = new WorkoutLog(WorkoutLog.newId(), l.exerciseId, l.exerciseName, l.category,
                                    l.type, l.date, l.sets, l.reps, l.weightKg, l.durationMin,
                                    l.distanceKm, l.notes);
                        }
                        nextLogs.add(l);
                    }
                }
            }
        }

        this.username = cleanName;
        this.weeklyGoal = goal;
        this.exercises.clear();
        this.exercises.addAll(nextEx);
        this.logs.clear();
        this.logs.addAll(nextLogs);
        return new ImportResult(nextEx.size(), nextLogs.size());
    }

    private void persist() {
        String json = JsonMini.stringify(toStateMap(), false);
        prefs.edit().putString(KEY_STATE_JSON, json).apply();
    }

    private Map<String, Object> toStateMap() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("version", 2);
        root.put("app", "Movin'");
        root.put("username", username);
        root.put("weeklyGoal", weeklyGoal);
        List<Object> exArr = new ArrayList<>(exercises.size());
        for (ExerciseItem e : exercises) exArr.add(e.toMap());
        root.put("exercises", exArr);
        List<Object> logArr = new ArrayList<>(logs.size());
        for (WorkoutLog l : logs) logArr.add(l.toMap());
        root.put("logs", logArr);
        return root;
    }

    private static String today() {
        return WorkoutLogic.getLocalDateKey(LocalDate.now());
    }

    /* ---------------- Profile & goal ---------------- */

    public String getUsername() {
        return username;
    }

    public void setUsername(String rawName) {
        String clean = WorkoutLogic.cleanText(rawName, WorkoutLogic.MAX_USERNAME_LEN);
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Username tidak boleh kosong.");
        }
        this.username = clean;
        persist();
    }

    public boolean hasAvatar() {
        return avatarBitmap != null && !avatarBitmap.isRecycled();
    }

    public Bitmap getAvatarBitmap() {
        return hasAvatar() ? avatarBitmap : null;
    }

    private void loadAvatarFromDisk() {
        if (!avatarFile.isFile()) {
            avatarBitmap = null;
            return;
        }
        try {
            avatarBitmap = BitmapFactory.decodeFile(avatarFile.getAbsolutePath());
        } catch (Exception e) {
            avatarBitmap = null;
        }
    }

    public void setAvatarFromUri(Uri uri) {
        if (uri == null) throw new IllegalArgumentException("Foto tidak valid.");
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = appContext.getContentResolver().openInputStream(uri)) {
                if (is == null) throw new IllegalArgumentException("Gagal membaca foto.");
                BitmapFactory.decodeStream(is, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw new IllegalArgumentException("Format gambar tidak didukung.");
            }

            int rotation = 0;
            try (InputStream exifIn = appContext.getContentResolver().openInputStream(uri)) {
                if (exifIn != null) {
                    ExifInterface exif = new ExifInterface(exifIn);
                    int ori = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                    if (ori == ExifInterface.ORIENTATION_ROTATE_90) rotation = 90;
                    else if (ori == ExifInterface.ORIENTATION_ROTATE_180) rotation = 180;
                    else if (ori == ExifInterface.ORIENTATION_ROTATE_270) rotation = 270;
                }
            } catch (Exception ignored) {
                // Ignore missing EXIF metadata
            }

            int sample = 1;
            int minDim = Math.min(bounds.outWidth, bounds.outHeight);
            while (minDim / (sample * 2) >= 320) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap decoded;
            try (InputStream is2 = appContext.getContentResolver().openInputStream(uri)) {
                if (is2 == null) throw new IllegalArgumentException("Gagal membuka gambar.");
                decoded = BitmapFactory.decodeStream(is2, null, opts);
            }
            if (decoded == null) {
                throw new IllegalArgumentException("Gagal memproses gambar.");
            }

            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                Bitmap rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), m, true);
                if (rotated != decoded) decoded.recycle();
                decoded = rotated;
            }

            int side = Math.min(decoded.getWidth(), decoded.getHeight());
            int cropX = (decoded.getWidth() - side) / 2;
            int cropY = (decoded.getHeight() - side) / 2;
            Bitmap square = Bitmap.createBitmap(decoded, cropX, cropY, side, side);
            if (square != decoded) decoded.recycle();

            Bitmap scaled = Bitmap.createScaledBitmap(square, 256, 256, true);
            if (scaled != square) square.recycle();

            try (FileOutputStream fos = new FileOutputStream(avatarFile)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                fos.flush();
            }
            this.avatarBitmap = scaled;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Gagal menyimpan foto profil.");
        }
    }

    public void clearAvatar() {
        if (avatarFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            avatarFile.delete();
        }
        avatarBitmap = null;
    }

    public int getWeeklyGoal() {
        return weeklyGoal;
    }

    public void setWeeklyGoal(int goal) {
        this.weeklyGoal = Math.max(1, Math.min(7, goal));
        persist();
    }

    /* ---------------- Queries ---------------- */

    public List<ExerciseItem> getExercises() {
        return Collections.unmodifiableList(new ArrayList<>(exercises));
    }

    public ExerciseItem getExerciseById(String id) {
        for (ExerciseItem e : exercises) {
            if (e.id.equals(id)) return e;
        }
        return null;
    }

    public int getTotalExerciseCount() {
        return exercises.size();
    }

    public List<WorkoutLog> getLogs() {
        return Collections.unmodifiableList(new ArrayList<>(logs));
    }

    public int getTotalLogCount() {
        return logs.size();
    }

    public boolean isExerciseDoneOn(String exerciseId, String dateKey) {
        for (WorkoutLog l : logs) {
            if (l.exerciseId.equals(exerciseId) && l.date.equals(dateKey)) return true;
        }
        return false;
    }

    public WorkoutLog getTodayLogForExercise(String exerciseId) {
        String today = today();
        for (int i = logs.size() - 1; i >= 0; i--) {
            WorkoutLog l = logs.get(i);
            if (l.exerciseId.equals(exerciseId) && l.date.equals(today)) return l;
        }
        return null;
    }

    public int getDoneTodayCount() {
        String today = today();
        int count = 0;
        for (ExerciseItem e : exercises) {
            if (isExerciseDoneOn(e.id, today)) count++;
        }
        return count;
    }

    public List<ExerciseItem> getTodayScheduledExercises() {
        String todayDay = WorkoutLogic.getIndonesianDayName(LocalDate.now());
        List<ExerciseItem> list = new ArrayList<>();
        for (ExerciseItem e : exercises) {
            if (e.isScheduledForDay(todayDay)) {
                list.add(e);
            }
        }
        return list;
    }

    public int getTodayScheduledCount() {
        return getTodayScheduledExercises().size();
    }

    public int getDoneTodayScheduledCount() {
        String today = today();
        int count = 0;
        for (ExerciseItem e : getTodayScheduledExercises()) {
            if (isExerciseDoneOn(e.id, today)) count++;
        }
        return count;
    }

    /**
     * Picks a fresh random greeting for the given hour's time period, guaranteed not to repeat
     * the immediately preceding greeting shown in that same period.
     */
    public String rollNextGreeting(int hour) {
        int period = WorkoutLogic.getGreetingPeriod(hour);
        String key = "last_greeting_idx_" + period;
        int prev = prefs.getInt(key, -1);
        int next = WorkoutLogic.pickRandomGreetingIndex(period, prev, greetingRandom);
        prefs.edit().putInt(key, next).apply();
        return WorkoutLogic.getGreetingAt(period, next);
    }

    /* ---------------- Exercise CRUD ---------------- */

    private String validateSpec(String excludeId, String rawName, String type, int sets, int reps,
                                int durationMin, String day) {
        String name = WorkoutLogic.cleanText(rawName, WorkoutLogic.MAX_NAME_LEN);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Nama latihan tidak boleh kosong.");
        }
        String normDay = WorkoutLogic.normalizeScheduleDay(day);
        for (ExerciseItem e : exercises) {
            if (!e.id.equals(excludeId)
                    && e.day.equalsIgnoreCase(normDay)
                    && e.name.equalsIgnoreCase(name)) {
                throw new IllegalArgumentException(
                        "Latihan ini sudah ada pada jadwal " + WorkoutLogic.getDayContainerTitle(normDay) + ".");
            }
        }
        if (ExerciseItem.TYPE_DURATION.equals(type)) {
            if (durationMin < 1) throw new IllegalArgumentException("Durasi target minimal 1 menit.");
        } else {
            if (sets < 1) throw new IllegalArgumentException("Jumlah set minimal 1.");
            if (reps < 1) throw new IllegalArgumentException("Jumlah repetisi minimal 1.");
        }
        return name;
    }

    public ExerciseItem addExercise(String rawName, String category, String type, int sets, int reps,
                                    double weightKg, int durationMin, double distanceKm,
                                    String session, String day, boolean placeAtTop) {
        if (exercises.size() >= WorkoutLogic.MAX_EXERCISES) {
            throw new IllegalArgumentException("Batas maksimum latihan tercapai.");
        }
        String normDay = WorkoutLogic.normalizeScheduleDay(day);
        String name = validateSpec(null, rawName, type, sets, reps, durationMin, normDay);
        ExerciseItem created = new ExerciseItem(null, name, category, type, sets, reps, weightKg,
                durationMin, distanceKm, session, normDay);
        if (placeAtTop) {
            exercises.add(0, created);
        } else {
            exercises.add(created);
        }
        persist();
        return created;
    }

    public ExerciseItem updateExercise(String id, String rawName, String category, String type, int sets,
                                       int reps, double weightKg, int durationMin, double distanceKm,
                                       String session, String day) {
        String normDay = WorkoutLogic.normalizeScheduleDay(day);
        for (int i = 0; i < exercises.size(); i++) {
            ExerciseItem cur = exercises.get(i);
            if (cur.id.equals(id)) {
                String name = validateSpec(id, rawName, type, sets, reps, durationMin, normDay);
                ExerciseItem updated = cur.withSpec(name, category, type, sets, reps, weightKg,
                        durationMin, distanceKm, session, normDay);
                exercises.set(i, updated);
                persist();
                return updated;
            }
        }
        throw new IllegalArgumentException("Latihan tidak ditemukan.");
    }

    public DeletedExercise deleteExercise(String id) {
        for (int i = 0; i < exercises.size(); i++) {
            if (exercises.get(i).id.equals(id)) {
                ExerciseItem removed = exercises.remove(i);
                persist();
                return new DeletedExercise(removed, i);
            }
        }
        return null;
    }

    public void restoreExercise(DeletedExercise rec) {
        if (rec == null || rec.item == null) return;
        for (ExerciseItem existing : exercises) {
            if (existing.id.equals(rec.item.id)) return;
        }
        int idx = Math.max(0, Math.min(rec.index, exercises.size()));
        exercises.add(idx, rec.item);
        persist();
    }

    public void reorderExercises(List<String> orderedIds) {
        List<ExerciseItem> next = WorkoutLogic.reorderByIds(exercises, orderedIds);
        exercises.clear();
        exercises.addAll(next);
        persist();
    }

    public boolean moveExerciseStep(String id, int delta) {
        int idx = -1;
        for (int i = 0; i < exercises.size(); i++) {
            if (exercises.get(i).id.equals(id)) {
                idx = i;
                break;
            }
        }
        int target = idx + delta;
        if (idx < 0 || target < 0 || target >= exercises.size()) return false;
        ExerciseItem item = exercises.remove(idx);
        exercises.add(target, item);
        persist();
        return true;
    }

    public void deleteAllExercises() {
        exercises.clear();
        persist();
    }

    /* ---------------- Workout logging ---------------- */

    public LogResult logWorkoutToday(String exerciseId, int sets, int reps, double weightKg,
                                     int durationMin, double distanceKm, String notes) {
        ExerciseItem ex = getExerciseById(exerciseId);
        if (ex == null) throw new IllegalArgumentException("Latihan tidak ditemukan.");
        if (ex.isSetsReps()) {
            if (sets < 1) throw new IllegalArgumentException("Jumlah set minimal 1.");
            if (reps < 1) throw new IllegalArgumentException("Jumlah repetisi minimal 1.");
        } else {
            if (durationMin < 1) throw new IllegalArgumentException("Durasi minimal 1 menit.");
        }

        String today = today();
        int replaceIdx = -1;
        String reuseId = null;
        List<WorkoutLog> previous = new ArrayList<>();
        for (int i = 0; i < logs.size(); i++) {
            WorkoutLog l = logs.get(i);
            if (!l.exerciseId.equals(ex.id)) continue;
            if (l.date.equals(today)) {
                replaceIdx = i;
                reuseId = l.id;
            } else {
                previous.add(l);
            }
        }

        WorkoutLog created = new WorkoutLog(reuseId, ex.id, ex.name, ex.category, ex.type, today,
                ex.isSetsReps() ? sets : 0, ex.isSetsReps() ? reps : 0,
                ex.isSetsReps() ? weightKg : 0.0,
                ex.isDuration() ? durationMin : 0, ex.isDuration() ? distanceKm : 0.0,
                notes);
        boolean pr = WorkoutLogic.isNewPersonalRecord(ex, created, previous);

        if (replaceIdx >= 0) {
            logs.set(replaceIdx, created);
        } else {
            logs.add(created);
        }
        // Drop any additional duplicates for today (defensive)
        boolean seen = false;
        for (Iterator<WorkoutLog> it = logs.iterator(); it.hasNext(); ) {
            WorkoutLog l = it.next();
            if (l.exerciseId.equals(ex.id) && l.date.equals(today)) {
                if (seen) {
                    it.remove();
                } else {
                    seen = true;
                }
            }
        }
        while (logs.size() > WorkoutLogic.MAX_LOGS) {
            logs.remove(0);
        }
        persist();
        return new LogResult(created, pr);
    }

    public LogResult quickCompleteToday(String exerciseId) {
        ExerciseItem ex = getExerciseById(exerciseId);
        if (ex == null) throw new IllegalArgumentException("Latihan tidak ditemukan.");
        return logWorkoutToday(ex.id,
                Math.max(1, ex.targetSets), Math.max(1, ex.targetReps), ex.targetWeightKg,
                Math.max(1, ex.targetDurationMin), ex.targetDistanceKm, "");
    }

    public DeletedLogs unlogToday(String exerciseId) {
        String today = today();
        List<WorkoutLog> removed = new ArrayList<>();
        for (Iterator<WorkoutLog> it = logs.iterator(); it.hasNext(); ) {
            WorkoutLog l = it.next();
            if (l.exerciseId.equals(exerciseId) && l.date.equals(today)) {
                removed.add(l);
                it.remove();
            }
        }
        if (!removed.isEmpty()) persist();
        return new DeletedLogs(removed);
    }

    public void restoreLogs(DeletedLogs rec) {
        if (rec == null || rec.removed == null) return;
        for (WorkoutLog l : rec.removed) {
            restoreSingleLogNoPersist(l);
        }
        persist();
    }

    private void restoreSingleLogNoPersist(WorkoutLog log) {
        if (log == null) return;
        for (WorkoutLog existing : logs) {
            if (existing.id.equals(log.id)) return;
        }
        // Insert in chronological position (stable by date)
        int idx = logs.size();
        while (idx > 0 && logs.get(idx - 1).date.compareTo(log.date) > 0) idx--;
        logs.add(idx, log);
    }

    public WorkoutLog deleteLog(String logId) {
        for (int i = 0; i < logs.size(); i++) {
            if (logs.get(i).id.equals(logId)) {
                WorkoutLog removed = logs.remove(i);
                persist();
                return removed;
            }
        }
        return null;
    }

    public void restoreSingleLog(WorkoutLog log) {
        restoreSingleLogNoPersist(log);
        persist();
    }

    public void resetTodayLogs() {
        String today = today();
        boolean changed = false;
        for (Iterator<WorkoutLog> it = logs.iterator(); it.hasNext(); ) {
            if (it.next().date.equals(today)) {
                it.remove();
                changed = true;
            }
        }
        if (changed) persist();
    }

    /* ---------------- Backup ---------------- */

    public String exportBackupJson() {
        Map<String, Object> map = toStateMap();
        if (avatarFile.isFile() && avatarFile.length() > 0 && avatarFile.length() < 512_000) {
            try (FileInputStream fis = new FileInputStream(avatarFile);
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                byte[] buf = new byte[4096];
                int r;
                while ((r = fis.read(buf)) != -1) bos.write(buf, 0, r);
                map.put("avatarBase64", Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP));
            } catch (Exception ignored) {
                // Export text state even if avatar read fails
            }
        }
        return JsonMini.stringify(map, true);
    }

    @SuppressWarnings("unchecked")
    public ImportResult importBackupJson(String jsonText) {
        Object parsed = JsonMini.parse(jsonText);
        if (!(parsed instanceof Map)) {
            throw new IllegalArgumentException("File backup tidak valid.");
        }
        Map<String, Object> root = (Map<String, Object>) parsed;
        ImportResult res = applyParsedState(root);
        Object rawAvatar = root.get("avatarBase64");
        if (rawAvatar instanceof String && !((String) rawAvatar).trim().isEmpty()) {
            try {
                byte[] bytes = Base64.decode(((String) rawAvatar).trim(), Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) {
                    try (FileOutputStream fos = new FileOutputStream(avatarFile)) {
                        bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                        fos.flush();
                    }
                    this.avatarBitmap = bmp;
                }
            } catch (Exception ignored) {
                // Keep existing avatar if optional avatar field fails
            }
        }
        persist();
        return res;
    }
}

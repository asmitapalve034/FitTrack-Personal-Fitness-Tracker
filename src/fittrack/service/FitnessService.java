package fittrack.service;

import fittrack.exception.FitnessException;
import fittrack.model.UserProfile;
import fittrack.model.Workout;
import fittrack.storage.Storage;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Business logic. Sits between the screens and the storage. */
public class FitnessService {
    /** Used for calorie estimates until a profile is saved. */
    public static final double DEFAULT_WEIGHT_KG = 60;

    private final Storage storage;

    public FitnessService(Storage storage) {
        this.storage = storage;
    }

    public List<Workout> getWorkouts() throws FitnessException { return storage.getWorkouts(); }
    public void add(Workout w) throws FitnessException { storage.addWorkout(w); }
    public void update(Workout w) throws FitnessException { storage.updateWorkout(w); }
    public void delete(int id) throws FitnessException { storage.deleteWorkout(id); }
    public UserProfile getProfile() throws FitnessException { return storage.loadProfile(); }
    public void saveProfile(UserProfile p) throws FitnessException { storage.saveProfile(p); }

    public double weightKg() throws FitnessException {
        UserProfile p = storage.loadProfile();
        return p == null ? DEFAULT_WEIGHT_KG : p.getWeightKg();
    }

    /** Progress = completed / target x 100. */
    public static double progress(double completed, double target) {
        return target <= 0 ? 0 : completed / target * 100;
    }

    private boolean inWeek(Workout w, LocalDate today) {
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return !w.getDate().isBefore(monday) && !w.getDate().isAfter(monday.plusDays(6));
    }

    public int weeklyMinutes(LocalDate today) throws FitnessException {
        int total = 0;
        for (Workout w : getWorkouts()) {
            if (inWeek(w, today)) total += w.getMinutes();
        }
        return total;
    }

    public double weeklyCalories(LocalDate today) throws FitnessException {
        double weight = weightKg();
        double total = 0;
        for (Workout w : getWorkouts()) {
            if (inWeek(w, today)) total += w.caloriesBurned(weight);
        }
        return total;
    }

    /** Total minutes per workout type, using a Map. */
    public Map<String, Integer> minutesByType() throws FitnessException {
        Map<String, Integer> totals = new TreeMap<>();
        for (Workout w : getWorkouts()) {
            totals.merge(w.getType(), w.getMinutes(), Integer::sum);
        }
        return totals;
    }

    /** File handling: writes all workouts to a CSV report. */
    public void exportReport(Path file) throws FitnessException {
        List<Workout> workouts = getWorkouts();
        double weight = weightKg();
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.println("Date,Type,Activity,Minutes,Calories");
            for (Workout w : workouts) {
                String name = w.getActivity().replace("\"", "\"\"");
                // Stop spreadsheet apps from treating a name as a formula.
                if ("=+-@".indexOf(name.charAt(0)) >= 0) name = "'" + name;
                out.println(w.getDate() + "," + w.getType() + ",\"" + name + "\","
                        + w.getMinutes() + "," + Math.round(w.caloriesBurned(weight)));
            }
            if (out.checkError()) {
                throw new IOException("Write failed");
            }
        } catch (IOException e) {
            throw new FitnessException("Cannot export report.", e);
        }
    }
}

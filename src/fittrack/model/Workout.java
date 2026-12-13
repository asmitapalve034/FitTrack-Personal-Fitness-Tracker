package fittrack.model;

import fittrack.exception.FitnessException;
import java.time.LocalDate;

/** Abstract base class for every workout. */
public abstract class Workout {
    private int id;
    private final LocalDate date;
    private final String activity;
    private final int minutes;

    protected Workout(int id, LocalDate date, String activity, int minutes) throws FitnessException {
        if (date == null) {
            throw new FitnessException("Date is required.");
        }
        if (activity == null || activity.trim().isEmpty()) {
            throw new FitnessException("Activity name is required.");
        }
        if (activity.contains(",") || activity.contains("\n")) {
            throw new FitnessException("Activity name cannot contain commas or line breaks.");
        }
        if (activity.trim().length() > 50) {
            throw new FitnessException("Activity name must be 50 characters or fewer.");
        }
        if (minutes <= 0 || minutes > 1440) {
            throw new FitnessException("Duration must be between 1 and 1440 minutes.");
        }
        this.id = id;
        this.date = date;
        this.activity = activity.trim();
        this.minutes = minutes;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public LocalDate getDate() { return date; }
    public String getActivity() { return activity; }
    public int getMinutes() { return minutes; }

    /** "Cardio" or "Strength". */
    public abstract String getType();

    /** Metabolic equivalent: how intense this kind of workout is. */
    protected abstract double getMet();

    /** Estimate: calories = MET x body weight (kg) x hours. */
    public double caloriesBurned(double weightKg) {
        return getMet() * weightKg * (minutes / 60.0);
    }
}

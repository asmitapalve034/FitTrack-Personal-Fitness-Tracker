package fittrack.model;

import fittrack.exception.FitnessException;
import java.time.LocalDate;

/** Creates the correct Workout subclass from its type name. */
public final class WorkoutFactory {
    public static final String[] TYPES = {"Cardio", "Strength"};

    private WorkoutFactory() { }

    public static Workout create(String type, int id, LocalDate date, String activity, int minutes)
            throws FitnessException {
        if (type == null) {
            throw new FitnessException("Workout type is required.");
        }
        switch (type) {
            case "Cardio":
                return new CardioWorkout(id, date, activity, minutes);
            case "Strength":
                return new StrengthWorkout(id, date, activity, minutes);
            default:
                throw new FitnessException("Unknown workout type: " + type);
        }
    }
}

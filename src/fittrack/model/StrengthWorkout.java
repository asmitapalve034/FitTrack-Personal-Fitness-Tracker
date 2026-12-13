package fittrack.model;

import fittrack.exception.FitnessException;
import java.time.LocalDate;

/** Weight training, push-ups, squats and similar. */
public class StrengthWorkout extends Workout {
    public StrengthWorkout(int id, LocalDate date, String activity, int minutes) throws FitnessException {
        super(id, date, activity, minutes);
    }

    @Override
    public String getType() { return "Strength"; }

    @Override
    protected double getMet() { return 5.0; }
}

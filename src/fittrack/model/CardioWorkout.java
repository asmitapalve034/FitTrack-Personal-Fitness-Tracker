package fittrack.model;

import fittrack.exception.FitnessException;
import java.time.LocalDate;

/** Running, cycling, swimming and similar. */
public class CardioWorkout extends Workout {
    public CardioWorkout(int id, LocalDate date, String activity, int minutes) throws FitnessException {
        super(id, date, activity, minutes);
    }

    @Override
    public String getType() { return "Cardio"; }

    @Override
    protected double getMet() { return 7.0; }
}

package fittrack.storage;

import fittrack.exception.FitnessException;
import fittrack.model.UserProfile;
import fittrack.model.Workout;
import java.util.List;

/** What any storage must be able to do (CRUD on workouts, plus the profile). */
public interface Storage {
    void addWorkout(Workout workout) throws FitnessException;
    List<Workout> getWorkouts() throws FitnessException;
    void updateWorkout(Workout workout) throws FitnessException;
    void deleteWorkout(int id) throws FitnessException;

    /** Returns null if no profile has been saved yet. */
    UserProfile loadProfile() throws FitnessException;
    void saveProfile(UserProfile profile) throws FitnessException;
}

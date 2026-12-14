package fittrack.storage;

import fittrack.exception.FitnessException;
import fittrack.model.UserProfile;
import fittrack.model.Workout;
import fittrack.model.WorkoutFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Keeps data in text files, so the app runs without a database. */
public class FileStorage implements Storage {
    private final Path workoutFile;
    private final Path profileFile;

    public FileStorage(String folder) throws FitnessException {
        try {
            Path dir = Files.createDirectories(Paths.get(folder));
            workoutFile = dir.resolve("workouts.csv");
            profileFile = dir.resolve("profile.txt");
        } catch (IOException e) {
            throw new FitnessException("Cannot create data folder: " + folder, e);
        }
    }

    @Override
    public void addWorkout(Workout workout) throws FitnessException {
        List<Workout> all = getWorkouts();
        int maxId = 0;
        for (Workout w : all) {
            maxId = Math.max(maxId, w.getId());
        }
        workout.setId(maxId + 1);
        all.add(workout);
        writeAll(all);
    }

    @Override
    public List<Workout> getWorkouts() throws FitnessException {
        List<Workout> list = new ArrayList<>();
        if (!Files.exists(workoutFile)) {
            return list;
        }
        try (BufferedReader reader = Files.newBufferedReader(workoutFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] p = line.split(",");
                if (p.length != 5) {
                    throw new FitnessException("Damaged line in " + workoutFile + ": " + line);
                }
                list.add(WorkoutFactory.create(p[1].trim(), Integer.parseInt(p[0].trim()),
                        LocalDate.parse(p[2].trim()), p[3].trim(), Integer.parseInt(p[4].trim())));
            }
        } catch (IOException | NumberFormatException | DateTimeParseException e) {
            throw new FitnessException("Cannot read " + workoutFile, e);
        }
        return list;
    }

    @Override
    public void updateWorkout(Workout workout) throws FitnessException {
        List<Workout> all = getWorkouts();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() == workout.getId()) {
                all.set(i, workout);
                writeAll(all);
                return;
            }
        }
        throw new FitnessException("Workout not found.");
    }

    @Override
    public void deleteWorkout(int id) throws FitnessException {
        List<Workout> all = getWorkouts();
        if (!all.removeIf(w -> w.getId() == id)) {
            throw new FitnessException("Workout not found.");
        }
        writeAll(all);
    }

    @Override
    public UserProfile loadProfile() throws FitnessException {
        if (!Files.exists(profileFile)) {
            return null;
        }
        try {
            List<String> l = Files.readAllLines(profileFile, StandardCharsets.UTF_8);
            if (l.size() < 5) {
                throw new FitnessException("Damaged profile file: " + profileFile);
            }
            return new UserProfile(l.get(0), Double.parseDouble(l.get(1)), Double.parseDouble(l.get(2)),
                    Integer.parseInt(l.get(3)), Integer.parseInt(l.get(4)));
        } catch (IOException | NumberFormatException e) {
            throw new FitnessException("Cannot read " + profileFile, e);
        }
    }

    @Override
    public void saveProfile(UserProfile p) throws FitnessException {
        List<String> lines = new ArrayList<>();
        lines.add(p.getName());
        lines.add(String.valueOf(p.getHeightCm()));
        lines.add(String.valueOf(p.getWeightKg()));
        lines.add(String.valueOf(p.getWeeklyMinutesTarget()));
        lines.add(String.valueOf(p.getWeeklyCaloriesTarget()));
        Path temp = profileFile.resolveSibling("profile.tmp");
        try {
            Files.write(temp, lines, StandardCharsets.UTF_8);
            moveAtomically(temp, profileFile);
        } catch (IOException e) {
            throw new FitnessException("Cannot save profile.", e);
        }
    }

    /** Writes to a temporary file first, so a failed save does not destroy old data. */
    private void writeAll(List<Workout> workouts) throws FitnessException {
        Path temp = workoutFile.resolveSibling("workouts.tmp");
        try {
            try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(temp, StandardCharsets.UTF_8))) {
                for (Workout w : workouts) {
                    out.println(w.getId() + "," + w.getType() + "," + w.getDate() + ","
                            + w.getActivity() + "," + w.getMinutes());
                }
                if (out.checkError()) {
                    throw new IOException("Write failed");
                }
            }
            moveAtomically(temp, workoutFile);
        } catch (IOException e) {
            throw new FitnessException("Cannot save workouts.", e);
        }
    }

    private void moveAtomically(Path source, Path target) throws IOException {
        IOException lastError = null;
        for (int attempt = 0; attempt < 4; attempt++) {
            try {
                Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException e) {
                lastError = e;
                try {
                    Thread.sleep(10);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
        throw lastError;
    }
}

package fittrack.storage;

import fittrack.exception.FitnessException;
import fittrack.model.UserProfile;
import fittrack.model.Workout;
import fittrack.model.WorkoutFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Keeps data in MySQL through JDBC. Needs MySQL Connector/J on the classpath. */
public class JdbcStorage implements Storage {
    private final String url;
    private final String user;
    private final String password;

    public JdbcStorage(String configFile) throws FitnessException {
        Properties config = new Properties();
        try (InputStream in = Files.newInputStream(Paths.get(configFile))) {
            config.load(in);
        } catch (IOException e) {
            throw new FitnessException("Cannot read " + configFile
                    + ". Copy db.properties.example to db.properties first.", e);
        }
        url = config.getProperty("db.url");
        user = config.getProperty("db.user");
        password = config.getProperty("db.password");
        try (Connection c = connect()) {
            // Fail at start-up if the database cannot be reached.
        } catch (SQLException e) {
            throw new FitnessException("Cannot connect to MySQL: " + e.getMessage(), e);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    @Override
    public void addWorkout(Workout w) throws FitnessException {
        String sql = "INSERT INTO workouts (type, workout_date, activity, minutes) VALUES (?, ?, ?, ?)";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, w);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    w.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new FitnessException("Cannot add workout: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Workout> getWorkouts() throws FitnessException {
        String sql = "SELECT id, type, workout_date, activity, minutes FROM workouts ORDER BY id";
        List<Workout> list = new ArrayList<>();
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(WorkoutFactory.create(rs.getString("type"), rs.getInt("id"),
                        rs.getDate("workout_date").toLocalDate(),
                        rs.getString("activity"), rs.getInt("minutes")));
            }
        } catch (SQLException e) {
            throw new FitnessException("Cannot load workouts: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public void updateWorkout(Workout w) throws FitnessException {
        String sql = "UPDATE workouts SET type = ?, workout_date = ?, activity = ?, minutes = ? WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, w);
            ps.setInt(5, w.getId());
            if (ps.executeUpdate() == 0) {
                throw new FitnessException("Workout not found.");
            }
        } catch (SQLException e) {
            throw new FitnessException("Cannot update workout: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteWorkout(int id) throws FitnessException {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM workouts WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new FitnessException("Workout not found.");
            }
        } catch (SQLException e) {
            throw new FitnessException("Cannot delete workout: " + e.getMessage(), e);
        }
    }

    @Override
    public UserProfile loadProfile() throws FitnessException {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM profile WHERE id = 1");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            return new UserProfile(rs.getString("name"), rs.getDouble("height_cm"),
                    rs.getDouble("weight_kg"), rs.getInt("minutes_target"), rs.getInt("calories_target"));
        } catch (SQLException e) {
            throw new FitnessException("Cannot load profile: " + e.getMessage(), e);
        }
    }

    @Override
    public void saveProfile(UserProfile p) throws FitnessException {
        String sql = "REPLACE INTO profile (id, name, height_cm, weight_kg, minutes_target, calories_target) "
                + "VALUES (1, ?, ?, ?, ?, ?)";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setDouble(2, p.getHeightCm());
            ps.setDouble(3, p.getWeightKg());
            ps.setInt(4, p.getWeeklyMinutesTarget());
            ps.setInt(5, p.getWeeklyCaloriesTarget());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new FitnessException("Cannot save profile: " + e.getMessage(), e);
        }
    }

    private void fill(PreparedStatement ps, Workout w) throws SQLException {
        ps.setString(1, w.getType());
        ps.setDate(2, Date.valueOf(w.getDate()));
        ps.setString(3, w.getActivity());
        ps.setInt(4, w.getMinutes());
    }
}

package fittrack.model;

import fittrack.exception.FitnessException;

/** The user's body details and weekly targets. */
public class UserProfile {
    private final String name;
    private final double heightCm;
    private final double weightKg;
    private final int weeklyMinutesTarget;
    private final int weeklyCaloriesTarget;

    public UserProfile(String name, double heightCm, double weightKg,
                       int weeklyMinutesTarget, int weeklyCaloriesTarget) throws FitnessException {
        if (name == null || name.trim().isEmpty() || name.trim().length() > 50 || name.contains("\n")) {
            throw new FitnessException("Name must be 1 to 50 characters.");
        }
        // Written with !(in range) so that NaN is rejected too.
        if (!(heightCm >= 50 && heightCm <= 272)) {
            throw new FitnessException("Height must be between 50 and 272 cm.");
        }
        if (!(weightKg >= 20 && weightKg <= 400)) {
            throw new FitnessException("Weight must be between 20 and 400 kg.");
        }
        if (weeklyMinutesTarget <= 0 || weeklyCaloriesTarget <= 0) {
            throw new FitnessException("Targets must be greater than zero.");
        }
        this.name = name.trim();
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.weeklyMinutesTarget = weeklyMinutesTarget;
        this.weeklyCaloriesTarget = weeklyCaloriesTarget;
    }

    public String getName() { return name; }
    public double getHeightCm() { return heightCm; }
    public double getWeightKg() { return weightKg; }
    public int getWeeklyMinutesTarget() { return weeklyMinutesTarget; }
    public int getWeeklyCaloriesTarget() { return weeklyCaloriesTarget; }

    public double bmi() {
        double metres = heightCm / 100.0;
        return weightKg / (metres * metres);
    }

    /** Standard adult BMI categories (WHO). */
    public String bmiCategory() {
        double bmi = bmi();
        if (bmi < 18.5) return "Underweight";
        if (bmi < 25) return "Normal";
        if (bmi < 30) return "Overweight";
        return "Obese";
    }
}

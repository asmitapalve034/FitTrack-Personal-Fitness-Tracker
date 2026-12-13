package fittrack.ui;

import fittrack.exception.FitnessException;
import fittrack.model.UserProfile;
import fittrack.service.FitnessService;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;

/** Edit personal details and see BMI. */
public class ProfilePanel extends JPanel {
    private final JTextField name = new JTextField(20);
    private final JTextField height = new JTextField();
    private final JTextField weight = new JTextField();
    private final JTextField minutes = new JTextField("150");
    private final JTextField calories = new JTextField("1000");
    private final JLabel bmi = new JLabel("Save your profile to see your BMI.");

    public ProfilePanel(FitnessService service, Runnable onSaved) throws FitnessException {
        super(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        addRow(form, "Name", name);
        addRow(form, "Height (cm)", height);
        addRow(form, "Weight (kg)", weight);
        addRow(form, "Weekly minutes target", minutes);
        addRow(form, "Weekly calories target", calories);

        JButton save = new JButton("Save Profile");
        save.addActionListener(e -> {
            try {
                UserProfile p = new UserProfile(name.getText(),
                        Double.parseDouble(height.getText().trim()),
                        Double.parseDouble(weight.getText().trim()),
                        Integer.parseInt(minutes.getText().trim()),
                        Integer.parseInt(calories.getText().trim()));
                service.saveProfile(p);
                showBmi(p);
                onSaved.run();
            } catch (NumberFormatException ex) {
                showError("Height, weight and targets must be numbers.");
            } catch (FitnessException ex) {
                showError(ex.getMessage());
            }
        });
        form.add(save);
        form.add(bmi);
        add(form, BorderLayout.NORTH);

        UserProfile p = service.getProfile();
        if (p != null) {
            name.setText(p.getName());
            height.setText(String.valueOf(p.getHeightCm()));
            weight.setText(String.valueOf(p.getWeightKg()));
            minutes.setText(String.valueOf(p.getWeeklyMinutesTarget()));
            calories.setText(String.valueOf(p.getWeeklyCaloriesTarget()));
            showBmi(p);
        }
    }

    private void addRow(JPanel form, String label, JTextField field) {
        form.add(new JLabel(label));
        form.add(field);
    }

    private void showBmi(UserProfile p) {
        bmi.setText(String.format("BMI: %.1f (%s, adult scale)", p.bmi(), p.bmiCategory()));
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}

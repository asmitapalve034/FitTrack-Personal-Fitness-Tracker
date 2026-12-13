package fittrack.ui;

import fittrack.exception.FitnessException;
import fittrack.model.UserProfile;
import fittrack.service.FitnessService;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.Map;
import javax.swing.*;

/** Weekly progress towards the targets. */
public class ProgressPanel extends JPanel {
    private final FitnessService service;
    private final JProgressBar minutesBar = new JProgressBar(0, 100);
    private final JProgressBar caloriesBar = new JProgressBar(0, 100);
    private final JLabel totals = new JLabel();

    public ProgressPanel(FitnessService service) {
        super(new BorderLayout());
        this.service = service;
        JPanel box = new JPanel(new GridLayout(0, 1, 8, 8));
        box.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        minutesBar.setStringPainted(true);
        caloriesBar.setStringPainted(true);
        box.add(new JLabel("This week: workout minutes"));
        box.add(minutesBar);
        box.add(new JLabel("This week: calories burned (estimate)"));
        box.add(caloriesBar);
        box.add(totals);
        add(box, BorderLayout.NORTH);
    }

    void refreshSafely() {
        try {
            UserProfile p = service.getProfile();
            if (p == null) {
                totals.setText("Save your profile first to set targets.");
                return;
            }
            LocalDate today = LocalDate.now();
            update(minutesBar, service.weeklyMinutes(today), p.getWeeklyMinutesTarget(), "min");
            update(caloriesBar, service.weeklyCalories(today), p.getWeeklyCaloriesTarget(), "kcal");
            Map<String, Integer> byType = service.minutesByType();
            StringBuilder text = new StringBuilder("All-time minutes by type:  ");
            if (byType.isEmpty()) {
                text.append("none yet");
            } else {
                for (Map.Entry<String, Integer> e : byType.entrySet()) {
                    text.append(e.getKey()).append(": ").append(e.getValue()).append("   ");
                }
            }
            totals.setText(text.toString());
        } catch (FitnessException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void update(JProgressBar bar, double done, double target, String unit) {
        double percent = FitnessService.progress(done, target);
        bar.setValue((int) Math.min(percent, 100));
        bar.setString(String.format("%.0f / %.0f %s (%.0f%%)", done, target, unit, percent));
    }
}

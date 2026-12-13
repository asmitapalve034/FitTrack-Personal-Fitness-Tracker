package fittrack.ui;

import fittrack.exception.FitnessException;
import fittrack.service.FitnessService;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

/** Main window with three tabs. */
public class MainFrame extends JFrame {
    public MainFrame(FitnessService service) throws FitnessException {
        super("FitTrack - Personal Fitness Tracker");

        ProgressPanel progress = new ProgressPanel(service);
        WorkoutPanel workouts = new WorkoutPanel(service);
        ProfilePanel profile = new ProfilePanel(service, workouts::refreshSafely);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Workouts", workouts);
        tabs.addTab("Profile & BMI", profile);
        tabs.addTab("Progress", progress);
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() == progress) progress.refreshSafely();
        });

        add(tabs);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(760, 520);
        setLocationRelativeTo(null);
    }
}

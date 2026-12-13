package fittrack.ui;

import fittrack.exception.FitnessException;
import fittrack.model.Workout;
import fittrack.model.WorkoutFactory;
import fittrack.service.FitnessService;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Add, view, update and delete workouts. */
public class WorkoutPanel extends JPanel {
    private final FitnessService service;
    private final JTextField dateField = new JTextField(LocalDate.now().toString());
    private final JComboBox<String> typeBox = new JComboBox<>(WorkoutFactory.TYPES);
    private final JTextField activityField = new JTextField();
    private final JTextField minutesField = new JTextField();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Date", "Type", "Activity", "Minutes", "Calories"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private List<Workout> shown = new ArrayList<>();

    public WorkoutPanel(FitnessService service) throws FitnessException {
        super(new BorderLayout(8, 8));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(2, 4, 8, 4));
        form.add(new JLabel("Date (YYYY-MM-DD)"));
        form.add(new JLabel("Type"));
        form.add(new JLabel("Activity"));
        form.add(new JLabel("Minutes"));
        form.add(dateField);
        form.add(typeBox);
        form.add(activityField);
        form.add(minutesField);
        add(form, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillForm();
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.add(button("Add", this::addWorkout));
        buttons.add(button("Update", this::updateWorkout));
        buttons.add(button("Delete", this::deleteWorkout));
        buttons.add(button("Clear", this::clearForm));
        buttons.add(button("Export CSV", this::export));
        add(buttons, BorderLayout.SOUTH);

        refresh();
    }

    private interface Action {
        void run() throws FitnessException;
    }

    private JButton button(String text, Action action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (FitnessException ex) {
                showError(ex.getMessage());
            }
        });
        return b;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private Workout readForm(int id) throws FitnessException {
        try {
            return WorkoutFactory.create((String) typeBox.getSelectedItem(), id,
                    LocalDate.parse(dateField.getText().trim()), activityField.getText(),
                    Integer.parseInt(minutesField.getText().trim()));
        } catch (DateTimeParseException e) {
            throw new FitnessException("Enter the date as YYYY-MM-DD.", e);
        } catch (NumberFormatException e) {
            throw new FitnessException("Minutes must be a whole number.", e);
        }
    }

    private Workout selected() throws FitnessException {
        int row = table.getSelectedRow();
        if (row < 0) throw new FitnessException("Select a workout in the table first.");
        return shown.get(row);
    }

    private void fillForm() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        Workout w = shown.get(row);
        dateField.setText(w.getDate().toString());
        typeBox.setSelectedItem(w.getType());
        activityField.setText(w.getActivity());
        minutesField.setText(String.valueOf(w.getMinutes()));
    }

    private void addWorkout() throws FitnessException {
        service.add(readForm(0));
        clearAndRefresh();
    }

    private void updateWorkout() throws FitnessException {
        service.update(readForm(selected().getId()));
        clearAndRefresh();
    }

    private void deleteWorkout() throws FitnessException {
        Workout w = selected();
        int answer = JOptionPane.showConfirmDialog(this, "Delete " + w.getActivity() + "?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            service.delete(w.getId());
            clearAndRefresh();
        }
    }

    private void export() throws FitnessException {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("fittrack-report.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path file = chooser.getSelectedFile().toPath();
            service.exportReport(file);
            JOptionPane.showMessageDialog(this, "Saved to " + file);
        }
    }

    private void clearForm() {
        table.clearSelection();
        dateField.setText(LocalDate.now().toString());
        typeBox.setSelectedIndex(0);
        activityField.setText("");
        minutesField.setText("");
    }

    private void clearAndRefresh() throws FitnessException {
        clearForm();
        refresh();
    }

    private void refresh() throws FitnessException {
        shown = service.getWorkouts();
        double weight = service.weightKg();
        model.setRowCount(0);
        for (Workout w : shown) {
            model.addRow(new Object[]{w.getId(), w.getDate(), w.getType(), w.getActivity(),
                    w.getMinutes(), Math.round(w.caloriesBurned(weight))});
        }
    }

    void refreshSafely() {
        try {
            refresh();
        } catch (FitnessException e) {
            showError(e.getMessage());
        }
    }
}

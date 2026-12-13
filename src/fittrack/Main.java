package fittrack;

import fittrack.exception.FitnessException;
import fittrack.service.FitnessService;
import fittrack.storage.FileStorage;
import fittrack.storage.JdbcStorage;
import fittrack.storage.Storage;
import fittrack.ui.MainFrame;
import fittrack.web.WebServer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.URI;

/**
 * Entry point.
 * Default: starts the Core Java WebServer + opens the Apple-inspired HTML/CSS UI in your browser.
 * Optional args: "mysql" for MySQL storage, "--swing" for the desktop Swing UI, "--no-browser", "--headless".
 */
public class Main {
    public static void main(String[] args) {
        boolean useMySql = hasArg(args, "mysql");
        boolean swingMode = hasArg(args, "--swing");
        boolean noBrowser = hasArg(args, "--no-browser");
        boolean headless = hasArg(args, "--headless") || GraphicsEnvironment.isHeadless();

        if (!headless) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing Look and Feel.
            }
        }

        try {
            Storage storage = useMySql ? new JdbcStorage("db.properties") : new FileStorage("data");
            FitnessService service = new FitnessService(storage);

            if (swingMode) {
                SwingUtilities.invokeLater(() -> {
                    try {
                        new MainFrame(service).setVisible(true);
                    } catch (FitnessException e) {
                        showError(e.getMessage(), headless);
                    }
                });
                return;
            }

            String modeLabel = useMySql ? "MySQL" : "Local Files";
            WebServer server = new WebServer(service, modeLabel, 8080);
            server.start();
            String url = server.getUrl();
            System.out.println("FitTrack running at " + url + " (" + modeLabel + ")");

            if (!noBrowser && !headless) {
                openBrowser(url);
            }

            if (!headless) {
                SwingUtilities.invokeLater(() -> showControlWindow(server, url, modeLabel));
            }
        } catch (FitnessException | IOException e) {
            showError(e.getMessage(), headless);
        }
    }

    private static boolean hasArg(String[] args, String target) {
        for (String arg : args) {
            if (target.equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }

    private static void openBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {
            // User can still open the URL manually from the control window or console.
        }
    }

    private static void showControlWindow(WebServer server, String url, String modeLabel) {
        JFrame frame = new JFrame("FitTrack");
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("FitTrack is running");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        JLabel subtitle = new JLabel(url + "  ·  " + modeLabel);
        text.add(title);
        text.add(Box.createVerticalStrut(4));
        text.add(subtitle);
        root.add(text, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton openBtn = new JButton("Open in Browser");
        openBtn.addActionListener(e -> openBrowser(url));
        JButton quitBtn = new JButton("Stop & Quit");
        quitBtn.addActionListener(e -> {
            server.stop();
            frame.dispose();
            System.exit(0);
        });
        actions.add(openBtn);
        actions.add(quitBtn);
        root.add(actions, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                server.stop();
                frame.dispose();
                System.exit(0);
            }
        });
        frame.pack();
        frame.setMinimumSize(new java.awt.Dimension(340, 125));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static void showError(String message, boolean headless) {
        if (headless) {
            System.err.println("FitTrack could not start: " + message);
        } else {
            JOptionPane.showMessageDialog(null, message, "FitTrack could not start",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}

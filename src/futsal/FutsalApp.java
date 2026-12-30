package futsal;

import futsal.view.MainFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

// The starting point of the program.
public class FutsalApp {

    public static void main(String[] args) {
        // Use the computer's own look for the text fields and drop-downs.
        // If it is not available we simply keep the default look.
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignore) {
            // keep the default look and feel
        }

        // Swing windows must be built on the event dispatch thread.
        SwingUtilities.invokeLater(() -> {
            MainFrame window = new MainFrame();
            window.setVisible(true);
        });
    }
}

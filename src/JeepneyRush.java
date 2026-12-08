import javax.swing.*;
import java.awt.*;

public class JeepneyRush extends PovView {


    // ================================================================ setup
    public JeepneyRush() {
        setPreferredSize(new Dimension(W, H));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addKeyListener(this);
        addMouseListener(this);
        addMouseMotionListener(this);


        loadSave();
        timer = new javax.swing.Timer(16, this);          // kept for compatibility; the precise loop (startLoop) drives the game
        startMusic();
        startEngine();
        startAmbience();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Manibela");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JeepneyRush game = new JeepneyRush();
            f.setContentPane(game);
            FRAME = f;
            f.pack();
            f.setLocationRelativeTo(null);   // starts in a normal window; full screen is optional (SETTINGS or F11, F10 = stretch / keep aspect)
            f.setVisible(true);
            game.requestFocusInWindow();
            game.startLoop();
        });
    }
}

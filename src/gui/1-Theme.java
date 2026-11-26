package gui;


import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/** Colours and small animation helpers shared by all views. */
public final class Theme {
    private Theme() {
    }

    public static final Color AMBER = Color.web("#F5A524");
    public static final Color MINT = Color.web("#4FD1A1");
    public static final Color CORAL = Color.web("#EF6F5E");
    public static final Color SAND = Color.web("#ECE6D8");
    public static final Color MUTED = Color.web("#8C9A92");
    public static final Color PANEL = Color.web("#1D2521");
    public static final Color LINE = Color.web("#2C3833");

    private static final Color[] PROCESS = {
            Color.web("#F5A524"), Color.web("#4FD1A1"), Color.web("#EF6F5E"),
            Color.web("#8FB8E8"), Color.web("#D98AC0"), Color.web("#C9D26B"),
            Color.web("#7DD3D8"), Color.web("#E6A07C"), Color.web("#B7A6F0"),
            Color.web("#9FD08A")
    };

    public static Color forPid(int pid) {
        return PROCESS[Math.floorMod(pid - 1, PROCESS.length)];
    }

    public static Color forLabel(String label) {
        if (label.equals("CS")) return Color.web("#58645E");
        if (label.equals("IDLE")) return Color.web("#26302B");
        try {
            return forPid(Integer.parseInt(label.substring(1)));
        } catch (RuntimeException e) {
            return MUTED;
        }
    }

    public static String hex(Color c) {
        return String.format("#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }

    /** Dark or light text, whichever reads better on this colour. */
    public static Color textOn(Color c) {
        double lum = 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
        return lum > 0.55 ? Color.web("#10150F") : Color.web("#F4EFE3");
    }

    /** Fade in and slide up a node. */
    public static void appear(Node n, double delayMs) {
        n.setOpacity(0);
        n.setTranslateY(18);
        FadeTransition f = new FadeTransition(Duration.millis(420), n);
        f.setToValue(1);
        f.setDelay(Duration.millis(delayMs));
        TranslateTransition t = new TranslateTransition(Duration.millis(420), n);
        t.setToY(0);
        t.setDelay(Duration.millis(delayMs));
        f.play();
        t.play();
    }

    /** Small grow on hover. */
    public static void hoverLift(Node n) {
        n.setOnMouseEntered(e -> scale(n, 1.035));
        n.setOnMouseExited(e -> scale(n, 1.0));
    }

    private static void scale(Node n, double to) {
        ScaleTransition s = new ScaleTransition(Duration.millis(130), n);
        s.setToX(to);
        s.setToY(to);
        s.play();
    }
}

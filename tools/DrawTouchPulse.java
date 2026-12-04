import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

class DrawTouchPulse {
    static double bezier(double t, double a, double b) {
        double inverse = 1 - t;
        return 3 * inverse * inverse * t * a + 3 * inverse * t * t * b + t*t*t;
    }

    static double progress(double x) {
        double low = 0, high = 1;
        for (int i = 0; i < 14; i++) {
            double t = (low + high) / 2;
            if (bezier(t, 0.33, 0.2) < x) low = t;
            else high = t;
        }
        return bezier((low + high) / 2, 0, 1);
    }

    public static void main(String[] args) throws Exception {
        int size = 136; // Includes the 1.1x overshoot at target raster scale.
        for (int frame = 0; frame <= 14; frame++) {
            double ms = frame * 1000.0 / 30;
            double scale = 0.4 + 0.7 * progress(Math.min(1, ms / 200));
            double fade = progress(Math.max(0, Math.min(1, (ms - 250) / 200)));
            int alpha = (int) Math.round(255 * 0.07 * (1 - fade));
            var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            var g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(255,255,255,alpha));
            double diameter = 121 * scale;
            double pos = (size - diameter) / 2;
            g.fill(new Ellipse2D.Double(pos, pos, diameter, diameter));
            g.dispose();
            ImageIO.write(image, "png", Path.of(args[0], "touch_pulse_" + frame + ".png").toFile());
        }
    }
}

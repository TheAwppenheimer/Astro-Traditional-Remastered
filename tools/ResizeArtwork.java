import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

class ResizeArtwork {
    public static void main(String[] args) throws Exception {
        Path target = Path.of(args[1]);
        try (var source = new ZipFile(args[0])) {
            resize(source, target, "bg", "astrolabe_graph_bg", 438, 438, 0.18);
            for (String sky : new String[]{"ambient", "night", "noon", "sunrise", "sunset"})
                resize(source, target, "bg", "astrolabe_" + sky + "_bg", 438, 438, 0.20);
            for (String sky : new String[]{"night", "noon", "sunrise", "sunset"}) {
                try (var stream = source.getInputStream(source.getEntry("assets/bg/astrolabe_" + sky + "_bg.png"))) {
                    Files.copy(stream, target.resolve("sky_icon_" + sky + ".png"), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            resize(source, target, "bg", "shade_overlay", 438, 438, 0);
            for (String type : new String[]{"hr", "min", "sec"}) {
                resize(source, target, "hands", "astrolabe_hands_" + type, 51, 438, 0.25);
                resize(source, target, "hands", "astrolabe_hands_" + type + "_shadow", 51, 438, 0);
            }
            for (String type : new String[]{"hr", "min"}) {
                String name = "astrolabe_hands_" + type;
                resize(source, target, "hands", name, 63, 450, 0, name + "_ambient");
            }
            resize(source, target, "compass", "astrolabe_comp_compass_no_data_bg", 121, 121, 0.20);
            resize(source, target, "moonphase", "moonphase_calendar_bg", 121, 121, 0.25);
            resize(source, target, "moonphase", "moonphase_calendar_moon", 41, 121, 0.15);
            resize(source, target, "moonphase", "moonphase_calendar_needle", 12, 121, 0.20);
            resize(source, target, "sun", "sun", 63, 63, 0.20);
        }
    }

    static void resize(ZipFile source, Path target, String folder, String name,
                       int width, int height, double strength) throws Exception {
        resize(source, target, folder, name, width, height, strength, name);
    }

    static void resize(ZipFile source, Path target, String folder, String name,
                       int width, int height, double strength, String outputName) throws Exception {
        BufferedImage input;
        try (var stream = source.getInputStream(source.getEntry("assets/" + folder + "/" + name + ".png"))) {
            input = ImageIO.read(stream);
        }
        var scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
        var canvas = scaled.createGraphics();
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        canvas.drawRenderedImage(input, AffineTransform.getScaleInstance(
                (double) width / input.getWidth(), (double) height / input.getHeight()));
        canvas.dispose();
        var sharpened = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = scaled.getRGB(x, y);
                int color = pixel;
                if (strength > 0 && x > 0 && y > 0 && x < width - 1 && y < height - 1) {
                    int[] near = {scaled.getRGB(x-1,y), scaled.getRGB(x+1,y),
                                  scaled.getRGB(x,y-1), scaled.getRGB(x,y+1)};
                    int alpha = pixel >>> 24;
                    if (alpha >= 248 && java.util.Arrays.stream(near).allMatch(p -> p >>> 24 >= 248)) {
                        for (int shift = 0; shift <= 16; shift += 8) {
                            final int channel = shift;
                            int value = pixel >>> shift & 255;
                            double mean = java.util.Arrays.stream(near)
                                    .map(p -> p >>> channel & 255).average().orElse(value);
                            int delta = (int) Math.round(Math.max(-8, Math.min(8, strength * (value - mean))));
                            color = (color & ~(255 << shift)) | (Math.max(0, Math.min(255, value + delta)) << shift);
                        }
                    }
                }
                sharpened.setRGB(x,y,color);
            }
        }
        ImageIO.write(sharpened, "png", target.resolve(outputName + ".png").toFile());
    }
}

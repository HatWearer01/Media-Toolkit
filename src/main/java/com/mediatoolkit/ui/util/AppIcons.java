package com.mediatoolkit.ui.util;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Utility for providing in-app icons without bundling external binaries.
 */
public final class AppIcons {

    private static final Image DEFAULT_ICON = buildIcon();

    private AppIcons() {
    }

    public static Image getDefault() {
        return DEFAULT_ICON;
    }

    public static void apply(Stage stage) {
        if (stage == null) {
            return;
        }
        if (stage.getIcons().isEmpty()) {
            stage.getIcons().add(getDefault());
        }
    }

    private static Image buildIcon() {
        final int size = 96;
        WritableImage image = new WritableImage(size, size);
        PixelWriter writer = image.getPixelWriter();
        double center = size / 2.0;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = x - center;
                double dy = y - center;
                double distance = Math.sqrt(dx * dx + dy * dy);
                double t = Math.min(1.0, distance / center);

                Color base = interpolate(Color.web("#5de0e6"), Color.web("#6c63ff"), (x + y) / (double) (2 * size));
                Color finalColor = base.interpolate(Color.web("#05060a"), t * 0.6);

                if (distance > center * 0.95) {
                    finalColor = finalColor.deriveColor(0, 1, 1, 0);
                }
                writer.setColor(x, y, finalColor);
            }
        }

        // draw stylized "MT" mark
        Color mark = Color.web("#f4f6fb");
        for (int x = size / 4; x < size * 3 / 4; x++) {
            if (x < size / 2) {
                writer.setColor(x, size / 2 - (x - size / 4), mark);
                writer.setColor(x, size / 2 - (x - size / 4) - 1, mark);
            } else {
                writer.setColor(x, size / 2, mark);
                writer.setColor(x, size / 2 - 1, mark);
            }
        }

        return image;
    }

    private static Color interpolate(Color a, Color b, double t) {
        return new Color(
            clamp(a.getRed() + (b.getRed() - a.getRed()) * t),
            clamp(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            clamp(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
            1.0
        );
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }
}


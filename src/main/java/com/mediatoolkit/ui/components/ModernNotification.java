package com.mediatoolkit.ui.components;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.scene.Scene;
import javafx.stage.StageStyle;

/**
 * Modern notification component that displays temporary messages.
 */
public class ModernNotification {
    
    public static void show(Stage owner, String message, NotificationType type) {
        show(owner, message, type, 3000);
    }
    
    public static void show(Stage owner, String message, NotificationType type, int timeoutMillis) {
        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initStyle(StageStyle.TRANSPARENT);

        Label label = new Label(message);
        label.getStyleClass().add("notification-label");

        StackPane root = new StackPane(label);
        root.getStyleClass().add("notification-pane");
        root.getStyleClass().add(type.getStyleClass());

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        stage.setScene(scene);

        stage.setX(owner.getX() + owner.getWidth() - 370);
        stage.setY(owner.getY() + owner.getHeight() - 100);
        stage.show();

        PauseTransition delay = new PauseTransition(Duration.millis(timeoutMillis));
        delay.setOnFinished(event -> stage.close());
        delay.play();
    }

    public enum NotificationType {
        SUCCESS("notification-success"),
        WARNING("notification-warning"),
        ERROR("notification-error"),
        INFO("notification-info");

        private final String styleClass;

        NotificationType(String styleClass) {
            this.styleClass = styleClass;
        }

        public String getStyleClass() {
            return styleClass;
        }
    }
    
    private static String getNotificationStyle(NotificationType type) {
        String bgColor;
        switch (type) {
            case SUCCESS:
                bgColor = "#30d158";
                break;
            case ERROR:
                bgColor = "#ff453a";
                break;
            case WARNING:
                bgColor = "#ff9f0a";
                break;
            case INFO:
            default:
                bgColor = "#0a84ff";
                break;
        }
        return String.format(
            "-fx-background-color: %s; " +
            "-fx-background-radius: 12px; " +
            "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.3), 15, 0, 0, 4);",
            bgColor
        );
    }
    
    private static Color getIconColor(NotificationType type) {
        return Color.WHITE;
    }
    
    private static String getIconColorHex(NotificationType type) {
        return "rgba(255, 255, 255, 0.8)";
    }
}


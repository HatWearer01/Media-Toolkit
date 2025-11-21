package com.mediatoolkit.ui.util;

import com.mediatoolkit.config.AppConfig;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Central place to manage scene switching and enforce consistent window sizing.
 */
public final class SceneNavigator {

    private static final String STYLESHEET = SceneNavigator.class
        .getResource("/css/styles.css")
        .toExternalForm();

    private SceneNavigator() {
    }

    public static void attach(Stage stage, Parent root) {
        if (stage == null || root == null) {
            return;
        }

        Scene scene = stage.getScene();
        if (scene == null) {
            Scene newScene = new Scene(root, AppConfig.DEFAULT_WINDOW_WIDTH, AppConfig.DEFAULT_WINDOW_HEIGHT);
            newScene.getStylesheets().add(STYLESHEET);
            stage.setScene(newScene);
            stage.setMinWidth(AppConfig.MIN_WINDOW_WIDTH);
            stage.setMinHeight(AppConfig.MIN_WINDOW_HEIGHT);
        } else {
            scene.setRoot(root);
            if (!scene.getStylesheets().contains(STYLESHEET)) {
                scene.getStylesheets().add(STYLESHEET);
            }
        }
    }
}


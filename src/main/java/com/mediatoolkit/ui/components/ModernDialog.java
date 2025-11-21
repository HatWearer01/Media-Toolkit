package com.mediatoolkit.ui.components;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.Optional;

/**
 * Modern dialog component with custom styling.
 */
public class ModernDialog {
    
    public static String showTextInputDialog(Stage owner, String title, String header, String initialValue) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.initOwner(owner);
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.getDialogPane().getStylesheets().add(ModernDialog.class.getResource("/css/styles.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("modern-dialog");

        ButtonType okButtonType = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okButtonType, ButtonType.CANCEL);

        TextField textField = new TextField(initialValue);
        VBox content = new VBox(10, textField);
        content.setAlignment(Pos.CENTER);
        dialog.getDialogPane().setContent(content);

        Platform.runLater(textField::requestFocus);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == okButtonType) {
                return textField.getText();
            }
            return null;
        });

        Optional<String> result = dialog.showAndWait();
        return result.orElse(null);
    }

    public static void showInfoDialog(Stage owner, String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.initOwner(owner);
        alert.initStyle(StageStyle.TRANSPARENT);
        alert.getDialogPane().getStylesheets().add(ModernDialog.class.getResource("/css/styles.css").toExternalForm());
        alert.getDialogPane().getStyleClass().add("modern-dialog");
        alert.showAndWait();
    }
}


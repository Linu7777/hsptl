package util;

import javafx.animation.RotateTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class LoadingOverlay extends StackPane {

    private final VBox content;
    private final ProgressIndicator spinner;
    private final Label messageLabel;

    public LoadingOverlay() {
        this.setStyle("-fx-background-color: rgba(255,255,255,0.9);");
        this.setVisible(false);

        spinner = new ProgressIndicator();
        spinner.setStyle("-fx-progress-color: #2563eb;");
        spinner.setPrefSize(60, 60);

        messageLabel = new Label("Loading...");
        messageLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #64748b;");

        content = new VBox(16);
        content.setAlignment(Pos.CENTER);
        content.getChildren().addAll(spinner, messageLabel);

        this.getChildren().add(content);
        this.setAlignment(Pos.CENTER);
    }

    public void show() {
        show("Loading...");
    }

    public void show(String message) {
        messageLabel.setText(message);
        this.setVisible(true);
        this.toFront();
    }

    public void hide() {
        this.setVisible(false);
    }
}

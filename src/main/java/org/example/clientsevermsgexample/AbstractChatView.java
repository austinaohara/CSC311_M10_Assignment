package org.example.clientsevermsgexample;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;

abstract class AbstractChatView implements Initializable {
    private final AtomicBoolean shutdownStarted = new AtomicBoolean(false);

    @FXML
    protected AnchorPane ap_main;

    @FXML
    protected Button button_send;

    @FXML
    protected ScrollPane sp_main;

    @FXML
    protected TextField tf_message;

    @FXML
    protected VBox vbox_messages;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        vbox_messages.setSpacing(8);
        vbox_messages.setFillWidth(true);
        button_send.setOnAction(event -> sendFromInput());
        tf_message.setOnAction(event -> sendFromInput());
        installWindowCloseHandler();
        initializeChat();
    }

    protected abstract void initializeChat();

    protected abstract boolean sendMessage(String message);

    protected abstract void shutdown();

    protected void addOwnMessage(String message) {
        addMessageBubble(message, Pos.CENTER_RIGHT, "#dbeafe", "#1d4ed8");
    }

    protected void addPeerMessage(String message) {
        addMessageBubble(message, Pos.CENTER_LEFT, "#e5e7eb", "#111827");
    }

    protected void addSystemMessage(String message) {
        Platform.runLater(() -> {
            Label label = new Label(message);
            label.setWrapText(true);
            label.setMaxWidth(340);
            label.setStyle("-fx-text-fill: #4b5563; -fx-font-size: 11px;");

            HBox row = new HBox(label);
            row.setAlignment(Pos.CENTER);
            row.setMaxWidth(Double.MAX_VALUE);

            vbox_messages.getChildren().add(row);
            scrollToBottom();
        });
    }

    private void sendFromInput() {
        String message = tf_message.getText();
        if (message == null) {
            return;
        }

        String trimmedMessage = message.trim();
        if (trimmedMessage.isEmpty()) {
            return;
        }

        if (!sendMessage(trimmedMessage)) {
            return;
        }

        tf_message.clear();
        addOwnMessage(trimmedMessage);
    }

    private void addMessageBubble(String message, Pos alignment, String backgroundColor, String textColor) {
        Platform.runLater(() -> {
            Label bubble = new Label(message);
            bubble.setWrapText(true);
            bubble.setMaxWidth(280);
            bubble.setStyle(
                    "-fx-background-color: " + backgroundColor + ";" +
                            "-fx-background-radius: 12;" +
                            "-fx-padding: 8 12 8 12;" +
                            "-fx-text-fill: " + textColor + ";"
            );

            HBox row = new HBox(bubble);
            row.setAlignment(alignment);
            row.setMaxWidth(Double.MAX_VALUE);

            vbox_messages.getChildren().add(row);
            scrollToBottom();
        });
    }

    private void installWindowCloseHandler() {
        ap_main.sceneProperty().addListener((sceneObs, oldScene, newScene) -> {
            if (newScene == null) {
                return;
            }

            newScene.windowProperty().addListener((windowObs, oldWindow, newWindow) -> {
                if (newWindow != null) {
                    newWindow.setOnHidden(event -> shutdownAsync());
                }
            });
        });
    }

    private void shutdownAsync() {
        if (!shutdownStarted.compareAndSet(false, true)) {
            return;
        }

        Thread shutdownThread = new Thread(this::shutdown, getClass().getSimpleName() + "-shutdown");
        shutdownThread.setDaemon(true);
        shutdownThread.start();
    }

    private void scrollToBottom() {
        Platform.runLater(() -> sp_main.setVvalue(1.0));
    }
}

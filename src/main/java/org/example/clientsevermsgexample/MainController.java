package org.example.clientsevermsgexample;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {
    @FXML
    private ComboBox<Integer> dropdownPort;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        dropdownPort.getItems().addAll(
                LocalChatConfig.PORT,
                7,
                13,
                21,
                23,
                71,
                80,
                119,
                161
        );
        dropdownPort.setValue(LocalChatConfig.PORT);
        urlName.setText(LocalChatConfig.HOST);
        urlName.setEditable(false);
    }

    @FXML
    private Button clearBtn;

    @FXML
    private TextArea resultArea;

    @FXML
    private Label server_lbl;

    @FXML
    private Button testBtn;

    @FXML
    private Label test_lbl;

    @FXML
    private TextField urlName;

    @FXML
    void checkConnection(ActionEvent event) {
        Integer selectedPort = dropdownPort.getValue();
        if (selectedPort == null) {
            resultArea.appendText("Select a port first.\n");
            return;
        }

        try (Socket ignored = new Socket(InetAddress.getLoopbackAddress(), selectedPort)) {
            resultArea.appendText(LocalChatConfig.HOST + " is listening on port " + selectedPort + "\n");
        } catch (IOException connectionError) {
            resultArea.appendText(LocalChatConfig.HOST + " is not listening on port " + selectedPort + "\n");
        }
    }

    @FXML
    void clearBtn(ActionEvent event) {
        resultArea.setText("");
        urlName.setText(LocalChatConfig.HOST);
    }

    @FXML
    void startServer(ActionEvent event) {
        openWindow("server-view.fxml", "Localhost Server");
    }

    @FXML
    void startClient(ActionEvent event) {
        openWindow("client-view.fxml", "Localhost Client");
    }

    private void openWindow(String fxmlName, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(NetworkApplication.class.getResource(fxmlName));
            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle(title);
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException loadError) {
            resultArea.appendText("Unable to open " + title + ": " + loadError.getMessage() + "\n");
        }
    }
}

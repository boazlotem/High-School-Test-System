package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Bot;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.List;

public class StudentBotSelectionGUI {

    @FXML
    private Button backBtn;

    @FXML
    private Button chatBtn;

    @FXML
    private TableView<Bot> botsTable;

    @FXML
    private TableColumn<Bot, String> botNameCol;

    @FXML
    private TableColumn<Bot, String> botCourseCol;

    @FXML
    private TableColumn<Bot, String> botStatusCol;

    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        setupBotsTable();

        // Load the bots for the courses this student is enrolled in.
        StudentControl.getInstance().requestBots();
    }

    private void setupBotsTable() {
        botNameCol.setCellValueFactory(new PropertyValueFactory<>("botName"));

        botCourseCol.setCellValueFactory(cellData -> {
            String botCourseID = cellData.getValue().getBotCourse();
            Student student = StudentControl.getInstance().getLoggedInStudent();
            if (student != null && student.getCourseList() != null) {
                for (Course c : student.getCourseList()) {
                    if (c.getId().equals(botCourseID)) {
                        return new SimpleStringProperty(c.getCourseName());
                    }
                }
            }
            return new SimpleStringProperty(botCourseID);
        });

        botStatusCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getBotStatus() ? "Active" : "Inactive"));
    }

    @FXML
    void handleChat(ActionEvent event) {
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to chat with.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("botChatScreen.fxml"));
            Parent CHANGE_ME = loader.load();
            BotChatScreenGUI chatController = loader.getController();
            chatController.setBot(selectedBot);

            Stage chatStage = new Stage();
            chatStage.setTitle("Chat - " + selectedBot.getBotName());
            chatStage.setScene(new Scene(CHANGE_ME));
            chatStage.setOnCloseRequest(e -> chatController.cleanup());
            chatStage.show();
        } catch (IOException e) {
            showAlert("Could not open the chat window.");
        }
    }

    @Subscribe
    public void onServerMessage(Message message) {
        String command = message.getCommand();
        if ("BOTS_LIST".equals(command)) {
            List<Bot> bots = (List<Bot>) message.getData();
            Platform.runLater(() -> botsTable.getItems().setAll(bots));
        } else if ("SERVER_ERROR".equals(command)) {
            Platform.runLater(() -> showAlert("A server error occurred. Please try again."));
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Learning Bots");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    void back(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("studentScreen");
    }
}
package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Bot;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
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
    private Label usernameLabel;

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
        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");
        // Configures how each of the three columns in the bots TableView pulls its display text out of a Bot object.
        setupBotsTable();
        // Load the bots for the courses this student is enrolled in.
        StudentControl.getInstance().requestBots();
    }

    // Teaches each of the three columns how to pull its text out of a Bot.
    private void setupBotsTable() {
        // Column 1: for each Bot in the table, reflectively call its getBotName() getter and show the result.
        botNameCol.setCellValueFactory(new PropertyValueFactory<>("botName"));

        // Column 2: this lambda translates course ID → course name
        botCourseCol.setCellValueFactory(cellData -> {
            // Getting the row's bot's course ID
            String botCourseID = cellData.getValue().getBotCourse();
            // Getting the student and looping over his courses
            Student student = StudentControl.getInstance().getLoggedInStudent();
            if (student != null && student.getCourseList() != null) {
                for (Course c : student.getCourseList()) {
                    // If a course's getId() matches the bot's course ID, show that course's name instead.
                    if (c.getId().equals(botCourseID)) {
                        return new SimpleStringProperty(c.getCourseName());
                    }
                }
            }
            // If no match is found (or student/list is null), just show the raw ID so the cell is never blank.
            return new SimpleStringProperty(botCourseID);
        });

        botStatusCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getBotStatus() ? "Active" : "Disabled"));
        botStatusCol.setCellFactory(col -> new TableCell<Bot, String>() {
            private final Label pill = new Label();
            {
                pill.getStyleClass().add("status-pill");
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                pill.setText(item);
                pill.getStyleClass().removeAll("status-pill-neutral", "status-pill-solid");
                pill.getStyleClass().add("Active".equals(item) ? "status-pill-solid" : "status-pill-neutral");
                setGraphic(pill);
            }
        });
    }

    @FXML
    void handleChat(ActionEvent event) {
        // Getting the bot from the selected row
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to chat with.");
            return;
        }

        try {
            // Loads botChatScreen.fxml and gets its controller (BotChatScreenGUI),
            FXMLLoader loader = new FXMLLoader(getClass().getResource("botChatScreen.fxml"));
            Parent CHANGE_ME = loader.load();
            BotChatScreenGUI chatController = loader.getController();
            // Calls setBot to tell the chat window which bot it represents.
            chatController.setBot(selectedBot);

            // Opens the chat as a new pop-up window
            Stage chatStage = new Stage();
            chatStage.setTitle("Chat - " + selectedBot.getBotName());
            chatStage.setScene(new Scene(CHANGE_ME));
            // The window unsubscribes from the EventBus when closed.
            chatStage.setOnCloseRequest(e -> chatController.cleanup());
            chatStage.show();
        } catch (IOException e) {
            showAlert("Could not open the chat window.");
        }
    }

    // Getting a response from the server containing the bot list for the student
    @Subscribe
    public void onServerMessage(Message message) {
        String command = message.getCommand();
        if ("BOTS_LIST".equals(command)) {
            // populating the list with the bots received from the database
            List<Bot> bots = (List<Bot>) message.getData();
            Platform.runLater(() -> botsTable.getItems().setAll(bots));
        } else if ("BOT_LIST_UPDATED".equals(command)) {
            // A teacher created/deleted a bot for one of our courses; refresh the list live.
            Platform.runLater(() -> StudentControl.getInstance().requestBots());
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

    @FXML
    void logout(ActionEvent event) throws IOException {
        Student currentStudent = StudentControl.getInstance().getLoggedInStudent();
        if (currentStudent != null) {
            UserControl.getInstance().logout(currentStudent.getUserID());
            StudentControl.getInstance().setLoggedInStudent(null);
        }
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }
}
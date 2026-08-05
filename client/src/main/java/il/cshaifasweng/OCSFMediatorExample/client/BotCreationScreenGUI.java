package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Bot;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.List;

public class BotCreationScreenGUI {

    @FXML
    private Label usernameLabel;

    @FXML
    private ComboBox<Course> courseCombo;

    @FXML
    private TextField botNameField;

    @FXML
    private Button backBtn;

    @FXML
    private Button createBtn;

    @FXML
    private Button deleteBotBtn;

    @FXML
    private Button addMaterialBtn;

    @FXML
    private Button botHistoryBtn;

    @FXML
    private Button activateBtn;

    @FXML
    private Button disableBtn;

    @FXML
    private TableView<Bot> botsTable;

    @FXML
    private TableColumn<Bot, Integer> botIdCol;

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

        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null) {
            setupCourseComboBox(loggedInTeacher.getCourseList());
        }

        // The name field stays disabled until a course is chosen (course first, then name).
        courseCombo.valueProperty().addListener((obs, oldCourse, newCourse) ->
                botNameField.setDisable(newCourse == null));

        setupBotsTable();

        // Load the bots that already exist for this teacher's courses.
        TeacherControl.getInstance().requestBots(null);
    }

    private void setupBotsTable() {
        botIdCol.setCellValueFactory(new PropertyValueFactory<>("botID"));
        botNameCol.setCellValueFactory(new PropertyValueFactory<>("botName"));

        botCourseCol.setCellValueFactory(cellData -> {
            String botCourseID = cellData.getValue().getBotCourse();
            Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();
            if (teacher != null && teacher.getCourseList() != null) {
                for (Course c : teacher.getCourseList()) {
                    if (c.getId().equals(botCourseID)) {
                        return new SimpleStringProperty(c.getCourseName());
                    }
                }
            }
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

    private void setupCourseComboBox(List<Course> courses) {
        courseCombo.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                return course == null ? "Select..." : course.getCourseName();
            }
            @Override
            public Course fromString(String string) { return null; }
        });
        if (courses != null) {
            courseCombo.getItems().addAll(courses);
        }
    }

    @FXML
    void handleCreate(ActionEvent event) {
        Course selectedCourse = courseCombo.getValue();
        if (selectedCourse == null) {
            showAlert("Please select a course before creating a bot.");
            return;
        }

        String botName = botNameField.getText();
        if (botName == null || botName.trim().isEmpty()) {
            showAlert("Please enter a name for the bot.");
            return;
        }

        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        int teacherID = loggedInTeacher != null ? loggedInTeacher.getUserID() : -1;
        // New bots start Disabled (false); a teacher activates them explicitly.
        Bot newBot = new Bot(botName.trim(), selectedCourse.getId(), false, teacherID);
        TeacherControl.getInstance().createBot(newBot);
    }

    @FXML
    void handleDeleteBot(ActionEvent event) {
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to delete.");
            return;
        }

        TeacherControl.getInstance().deleteBot(selectedBot.getBotID());
    }

    // Button for adding materials for a bot.
    @FXML
    void handleAddMaterial(ActionEvent event) {
        // Getting the selected bot from the table.
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to add material to.");
            return;
        }

        try {
            // Open the materials manager as a pop-up (mirrors StudentBotSelectionGUI.handleChat).
            FXMLLoader loader = new FXMLLoader(getClass().getResource("botMaterials.fxml"));
            Parent CHANGE_ME = loader.load();
            BotMaterialsGUI materialsController = loader.getController();
            // Calling BotMaterialsGUI.setBot to tell the window which bot it manages, and to load that bot's materials.
            materialsController.setBot(selectedBot);

            Stage materialsStage = new Stage();
            materialsStage.setTitle("Materials - " + selectedBot.getBotName());
            materialsStage.setScene(new Scene(CHANGE_ME));
            // Unsubscribe from the EventBus when the window is closed.
            materialsStage.setOnCloseRequest(e -> materialsController.cleanup());
            materialsStage.show();
        } catch (IOException e) {
            showAlert("Could not open the materials window.");
        }
    }

    @FXML
    void handleBotHistory(ActionEvent event) {
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to view its history.");
            return;
        }

        try {
            // Open the read-only history dialog as a pop-up (mirrors handleAddMaterial).
            FXMLLoader loader = new FXMLLoader(getClass().getResource("botHistory.fxml"));
            Parent CHANGE_ME = loader.load();
            BotHistoryGUI historyController = loader.getController();
            historyController.setBot(selectedBot);

            Stage historyStage = new Stage();
            historyStage.setTitle("Bot History - " + selectedBot.getBotName());
            historyStage.setScene(new Scene(CHANGE_ME));
            historyStage.setOnCloseRequest(e -> historyController.cleanup());
            historyStage.show();
        } catch (IOException e) {
            showAlert("Could not open the bot history window.");
        }
    }

    @FXML
    void handleActivate(ActionEvent event) {
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to activate.");
            return;
        }
        TeacherControl.getInstance().setBotStatus(selectedBot.getBotID(), true);
    }

    @FXML
    void handleDisable(ActionEvent event) {
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to disable.");
            return;
        }
        TeacherControl.getInstance().setBotStatus(selectedBot.getBotID(), false);
    }

    @Subscribe
    public void onServerMessage(Message message) {
        String command = message.getCommand();
        switch (command) {
            case "BOT_DELETED":
                int deletedId = (int) message.getData();
                Platform.runLater(() ->
                        botsTable.getItems().removeIf(b -> b.getBotID() == deletedId));
                break;
            case "BOTS_LIST":
                List<Bot> bots = (List<Bot>) message.getData();
                Platform.runLater(() -> {
                    botsTable.getItems().setAll(bots);
                });
                break;
            case "BOT_CREATED":
                Bot createdBot = (Bot) message.getData();
                Platform.runLater(() -> {
                    botsTable.getItems().add(createdBot);
                    clearForm();
                });
                break;
            case "BOT_LIST_UPDATED":
                // Another teacher created/deleted a bot for one of our courses; refresh the list live.
                Platform.runLater(() -> TeacherControl.getInstance().requestBots(null));
                break;
            case "BOT_EXISTS":
                Platform.runLater(() ->
                        showAlert("A bot already exists for this course."));
                break;
            case "SERVER_ERROR":
                Platform.runLater(() ->
                        showAlert("A server error occurred. Please try again."));
                break;
        }
    }

    private void clearForm() {
        courseCombo.setValue(null);
        botNameField.clear();
        botNameField.setDisable(true);
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Create Bot");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    void back(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("teacherMainScreen");
    }

    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("examDashBoard");
    }

    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("createExamChoice");
    }

    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("questionDashBoard");
    }

    @FXML
    void handleCheckedExams(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("checkedExamsDashBoard");
    }

    @FXML
    void logout(ActionEvent event) throws IOException {
        User currentUser = UserControl.getInstance().getLoggedInUser();
        if (currentUser != null) {
            UserControl.getInstance().logout(currentUser.getUserID());
            TeacherControl.getInstance().setLoggedInTeacher(null);
        }
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("login");
    }
}
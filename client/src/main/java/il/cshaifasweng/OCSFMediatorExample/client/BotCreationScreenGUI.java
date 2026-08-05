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

// The teacher's study bot management screen: creates bots for their courses, switches them
// on and off, deletes them, and opens the windows for uploading materials and reading a
// bot's question history.
// A new bot starts switched off, so materials can be uploaded before students reach it.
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

    // Runs when the screen loads: subscribes to the EventBus, fills the course drop-down,
    // sets up the table and asks for the bots on this teacher's courses.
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

    // Wires up the table columns, showing the course by name and the on/off state as a
    // coloured badge.
    private void setupBotsTable() {
        botIdCol.setCellValueFactory(new PropertyValueFactory<>("botID"));
        botNameCol.setCellValueFactory(new PropertyValueFactory<>("botName"));

        // Show the course's name by looking its ID up in the teacher's own courses,
        // falling back to the raw ID when it is not found.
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
            // Redraws this cell when its row changes. Cells are reused as the user scrolls, so every part shown must be set on each call.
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

    // Fills the course drop-down. The converter makes each entry show its course name, and
    // an empty selection reads "Select...". A null list is tolerated.
    private void setupCourseComboBox(List<Course> courses) {
        courseCombo.setConverter(new StringConverter<Course>() {
            // Returns the text shown for this entry in the box.
            @Override
            public String toString(Course course) {
                return course == null ? "Select..." : course.getCourseName();
            }
            // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
            @Override
            public Course fromString(String string) { return null; }
        });
        if (courses != null) {
            courseCombo.getItems().addAll(courses);
        }
    }

    // Creates a bot for the chosen course. Both a course and a name are required, and the
    // new bot starts switched off so materials can be added before students see it.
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

    // Deletes the selected bot, taking its materials and chat history with it. Shows a
    // message when no row is selected.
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
    // Opens the materials manager for the selected bot in its own pop-up window, so this
    // screen stays open behind it. Shows a message when no row is selected.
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

    // Opens a read-only window listing every question students have asked this bot, in its
    // own pop-up. Shows a message when no row is selected.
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

    // Switches the selected bot on, making it available to students on its course.
    // Shows a message when no row is selected.
    @FXML
    void handleActivate(ActionEvent event) {
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to activate.");
            return;
        }
        TeacherControl.getInstance().setBotStatus(selectedBot.getBotID(), true);
    }

    // Switches the selected bot off. Any student chat window already open on it closes
    // itself, since the server pushes the news out.
    // Shows a message when no row is selected.
    @FXML
    void handleDisable(ActionEvent event) {
        Bot selectedBot = botsTable.getSelectionModel().getSelectedItem();
        if (selectedBot == null) {
            showAlert("Please select a bot to disable.");
            return;
        }
        TeacherControl.getInstance().setBotStatus(selectedBot.getBotID(), false);
    }

    // Handles the server's replies for this screen.
    // BOT_DELETED - removes the row without needing a full reload.
    // BOTS_LIST - the bots; replaces the table's contents.
    // BOT_CREATED - adds the new bot to the table and clears the form.
    // BOT_LIST_UPDATED - pushed when someone else changes a bot on one of these courses.
    // BOT_EXISTS - refused, because the course already has a bot.
    // SERVER_ERROR - shows a warning pop-up.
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

    // Empties the creation form after a bot is made, putting the name field back to
    // disabled so the next bot starts from choosing a course again.
    private void clearForm() {
        courseCombo.setValue(null);
        botNameField.clear();
        botNameField.setDisable(true);
    }

    // Shows a warning pop-up and waits for it to be dismissed.
    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Create Bot");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Returns to the teacher's home screen, leaving the EventBus first so this screen stops
    // receiving pushed updates once it is gone.
    @FXML
    void back(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("teacherMainScreen");
    }

    // Opens the exam dashboard.
    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("examDashBoard");
    }

    // Opens the screen for creating a new exam.
    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("createExamChoice");
    }

    // Opens the question bank.
    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("questionDashBoard");
    }

    // Opens the list of submissions waiting to be graded.
    @FXML
    void handleCheckedExams(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("checkedExamsDashBoard");
    }

    // Signs the teacher out and returns to the login screen.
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
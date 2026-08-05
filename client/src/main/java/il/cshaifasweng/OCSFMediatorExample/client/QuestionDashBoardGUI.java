package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// The teacher's question bank: lists their questions, filters them by course, and is the
// way in to viewing, creating, editing and deleting them.
public class QuestionDashBoardGUI
{
    @FXML
    private Label usernameLabel;

    @FXML
    private TableView<Question> questionsTable;

    @FXML
    private TableColumn<Question, String> idColumn;

    @FXML
    private Button viewBtn;

    @FXML
    private Button editBtn;

    @FXML
    private Button backBtn;

    @FXML
    private Button createBtn;

    @FXML
    private TableColumn<Question, String> courseColumn;

    @FXML
    private TableColumn<Question, String> topicColumn;

    @FXML
    private TableColumn<Question, String> textColumn;

    @FXML
    private TableColumn<Question, String> difficultyColumn;

    @FXML
    private ComboBox<Course> courseFilterComboBox;

    @FXML
    private Button clearFilterBtn;

    @FXML
    private Button deleteBtn;

    // The screen that is currently loaded, so other classes can reach this controller.
    private static QuestionDashBoardGUI instance;

    // Runs when the screen loads: subscribes to the EventBus, sets up the table columns,
    // asks the server for this teacher's questions, and fills the course filter.
    @FXML
    public void initialize()
    {
        instance=this;
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        // Show the course's name by looking its ID up in the teacher's own courses,
        // falling back to the raw ID when it is not found.
        courseColumn.setCellValueFactory(cellData -> {
            String qCourseId = cellData.getValue().getCourseID();
            Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();
            if (teacher != null && teacher.getCourseList() != null) {
                for (Course c : teacher.getCourseList()) {
                    if (c.getId().equals(qCourseId)) {
                        return new SimpleStringProperty(c.getCourseName());
                    }
                }
            }
            return new SimpleStringProperty(qCourseId);
        });
        topicColumn.setCellValueFactory(new PropertyValueFactory<>("topic"));
        textColumn.setCellValueFactory(new PropertyValueFactory<>("questionText"));
        difficultyColumn.setCellValueFactory(new PropertyValueFactory<>("difficultyLevel"));
        // Show the difficulty as a coloured badge: green for Easy, amber for Medium, red
        // for Hard, and grey for anything else.
        difficultyColumn.setCellFactory(col -> new TableCell<Question, String>() {
            private final Label pill = new Label();
            {
                pill.getStyleClass().add("badge");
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
                // Clear the previous colour first, since cells are reused as the user
                // scrolls and the classes would otherwise pile up.
                pill.getStyleClass().removeAll("badge-success", "badge-warning", "badge-danger", "badge-neutral");
                if ("Easy".equalsIgnoreCase(item)) {
                    pill.getStyleClass().add("badge-success");
                } else if ("Medium".equalsIgnoreCase(item)) {
                    pill.getStyleClass().add("badge-warning");
                } else if ("Hard".equalsIgnoreCase(item)) {
                    pill.getStyleClass().add("badge-danger");
                } else {
                    pill.getStyleClass().add("badge-neutral");
                }
                setGraphic(pill);
            }
        });
        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else {
            TeacherControl.getInstance().requestQuestionBank(null);
        }
        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null)
            setCourseFilterComboBox(loggedInTeacher);

    }

    // Returns the controller of the screen currently loaded, or null if it is not open.
    public static QuestionDashBoardGUI getInstance() {
        return instance;
    }

    // Fills the course filter with the teacher's courses. The converter makes each entry
    // show its course name, and an empty selection reads "Select Course...".
    public void setCourseFilterComboBox(Teacher teacher)
    {
        List<Course> courseList=teacher.getCourseList();
        courseFilterComboBox.setConverter(new StringConverter<Course>() {
            // Returns the text shown for this entry in the box.
            @Override
            public String toString(Course course) {
                if(course==null)
                    return "Select Course...";
                return course.getCourseName();
            }
            // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
            @Override
            public Course fromString(String s) {
                return null;
            }
        });
        courseFilterComboBox.getItems().clear();
        courseFilterComboBox.getItems().addAll(courseList);
    }

    // Re-fetches the questions narrowed to the chosen course. Filtering happens on the
    // server, not in the table. Does nothing while no course is chosen.
    @FXML
    void handleCourseFilter(ActionEvent event) {
        if (courseFilterComboBox.getValue() == null) {
            return;
        }
        List<Course> selectedCourse = new ArrayList<>();
        selectedCourse.add(courseFilterComboBox.getValue());
        if (selectedCourse!=null && !selectedCourse.isEmpty())
            TeacherControl.getInstance().requestQuestionBank(selectedCourse);
        }
    // Clears the course filter and reloads every question this teacher can see.
    @FXML
    void clearFilter(ActionEvent event) {
        courseFilterComboBox.setValue(null);
        TeacherControl.getInstance().requestQuestionBank(null);
    }


    // Handles the server's replies for this screen.
    // QUESTIONS_LIST - the questions; replaces the table's contents.
    // DELETE_QUESTION_SUCCESS - reloads the list so the deleted question disappears.
    // DELETE_QUESTION_FAILED - the question could not be removed, usually because an exam
    //   is still using it.
    // SERVER_ERROR - shows an error pop-up.
    @Subscribe
    public void onQuestionBankReceived(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("QUESTIONS_LIST")) {
            List<Question> questions = (List<Question>) message.getData();
            Platform.runLater(() -> {
                questionsTable.getItems().clear();
                questionsTable.getItems().addAll(questions);
            });
        }

        else if (command.equals("DELETE_QUESTION_SUCCESS"))
        {
            Platform.runLater(() -> {
                TeacherControl.getInstance().requestQuestionBank(null);
            });
        }
        else if (command.equals("DELETE_QUESTION_FAILED"))
        {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Delete Failed");
                alert.setHeaderText("Failed to delete question");
                alert.setContentText("The question might be used in an active exam.");
                alert.showAndWait();
            });
        }

        else if (command.equals("SERVER_ERROR"))
        {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Server Error");
                alert.setHeaderText("Server Error");
                alert.setContentText("An error occurred while communicating with the server.");
                alert.showAndWait();
            });
        }
    }
    // Returns to the teacher's home screen, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
    @FXML
    public void back(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("teacherMainScreen");
    }

    // Opens the exam dashboard.
    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        App.setRoot("examDashBoard");
    }

    // Opens the screen for creating a new exam.
    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        App.setRoot("createExamChoice");
    }

    // Opens the list of submissions waiting to be graded.
    @FXML
    void handleCheckedExams(ActionEvent event) throws IOException {
        App.setRoot("checkedExamsDashBoard");
    }

    // Opens the study bot management screen.
    @FXML
    void handleCreateBot(ActionEvent event) throws IOException {
        App.setRoot("botCreationScreen");
    }

    // Signs the teacher out and returns to the login screen.
    @FXML
    void logout(ActionEvent event) throws IOException {
        // Teacher currentTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        User currentUser = UserControl.getInstance().getLoggedInUser();
        if (currentUser != null) {
            // call the logout method in UserControl to update the database
            UserControl.getInstance().logout(currentUser.getUserID());
            //TeacherControl.getInstance().setLoggedInTeacher(null);
        }

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }

    // Opens a read-only view of the selected question, telling that screen to come back
    // here. The screen is switched first and the question handed over afterwards, because
    // that controller does not exist until the screen has loaded.
    // Does nothing when no row is selected.
    @FXML
    private void viewQuestion(ActionEvent event)
    {
        Question selectedQuestion = questionsTable.getSelectionModel().getSelectedItem();
        if (selectedQuestion == null) return;

        try {
            ViewQuestionGUI.returnScreen = "questionDashBoard";
            App.setRoot("viewQuestionScreen");
            ViewQuestionGUI.getInstance().loadQuestion(selectedQuestion);

        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }

    // Opens the selected question for editing. The screen is switched first and the
    // question handed over afterwards, because that controller does not exist until the
    // screen has loaded.
    // Does nothing when no row is selected.
    @FXML
    void editQuestion(ActionEvent event) throws IOException
    {
        Question selectedQuestion = questionsTable.getSelectionModel().getSelectedItem();
        if (selectedQuestion == null) return;

        try {
            App.setRoot("editQuestionScreen");
            EditQuestionGUI.getInstance().loadQuestion(selectedQuestion);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Opens the form for adding a new question to the bank.
    @FXML
    void createNewQuestion(ActionEvent event) throws IOException {
        try {
            App.setRoot("createQuestionScreen");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    // Deletes the selected question after asking for confirmation, since this cannot be
    // undone. The server may still refuse if an exam is using the question, which comes
    // back as DELETE_QUESTION_FAILED.
    // Does nothing when no row is selected or the teacher answers No.
    // Sends DELETE_QUESTION.
    @FXML
    void deleteQuestion(ActionEvent event)
    {
        Question selectedQuestion = questionsTable.getSelectionModel().getSelectedItem();
        if (selectedQuestion == null)
            return;

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this question?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait();
        if (alert.getResult() == ButtonType.YES)
        {
            try
            {
                SimpleClient.getClient().sendToServer(new Message("DELETE_QUESTION", selectedQuestion));
            }
            catch (IOException e)
            {
                e.printStackTrace();
            }
        }
    }
}


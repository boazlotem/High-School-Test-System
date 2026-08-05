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

    private static QuestionDashBoardGUI instance;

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
        difficultyColumn.setCellFactory(col -> new TableCell<Question, String>() {
            private final Label pill = new Label();
            {
                pill.getStyleClass().add("badge");
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                pill.setText(item);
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

    public static QuestionDashBoardGUI getInstance() {
        return instance;
    }

    public void setCourseFilterComboBox(Teacher teacher)
    {
        List<Course> courseList=teacher.getCourseList();
        courseFilterComboBox.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                if(course==null)
                    return "Select Course...";
                return course.getCourseName();
            }

            @Override
            public Course fromString(String s) {
                return null;
            }
        });
        courseFilterComboBox.getItems().clear();
        courseFilterComboBox.getItems().addAll(courseList);
    }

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
    @FXML
    void clearFilter(ActionEvent event) {
        courseFilterComboBox.setValue(null);
        TeacherControl.getInstance().requestQuestionBank(null);
    }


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
    @FXML
    public void back(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("teacherMainScreen");
    }

    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        App.setRoot("examDashBoard");
    }

    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        App.setRoot("createExamChoice");
    }

    @FXML
    void handleCheckedExams(ActionEvent event) throws IOException {
        App.setRoot("checkedExamsDashBoard");
    }

    @FXML
    void handleCreateBot(ActionEvent event) throws IOException {
        App.setRoot("botCreationScreen");
    }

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

    @FXML
    void createNewQuestion(ActionEvent event) throws IOException {
        try {
            App.setRoot("createQuestionScreen");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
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


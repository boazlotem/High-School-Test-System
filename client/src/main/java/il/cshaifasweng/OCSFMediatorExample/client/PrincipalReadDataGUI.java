package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PrincipalReadDataGUI
{
    @FXML private Button backBtn;

    @FXML private TableView<Question> questionsTable;
    @FXML private TableColumn<Question, String> questionIdCol;
    @FXML private TableColumn<Question, String> questionCourseCol;
    @FXML private TableColumn<Question, String> questionTopicCol;
    @FXML private TableColumn<Question, String> questionTextCol;
    @FXML private TableColumn<Question, String> questionDifficultyCol;

    @FXML private TableView<Exam> examsTable;
    @FXML private TableColumn<Exam, String> examNumCol;
    @FXML private TableColumn<Exam, String> examCourseCol;
    @FXML private TableColumn<Exam, String> examTeacherCol;
    @FXML private TableColumn<Exam, Integer> examDurationCol;
    @FXML private TableColumn<Exam, String> examStatusCol;

    // courseID -> courseName, populated once the course list arrives from the server.
    private final Map<String, String> courseNames = new HashMap<>();

    // Sets up the read-only tables, wires their columns, registers on the EventBus, and requests the data from the server.
    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        // Read-only tables: no editing, no row actions.
        questionsTable.setEditable(false);
        examsTable.setEditable(false);

        questionIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        questionCourseCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(courseNameFor(cellData.getValue().getCourseID())));
        questionTopicCol.setCellValueFactory(new PropertyValueFactory<>("topic"));
        questionTextCol.setCellValueFactory(new PropertyValueFactory<>("questionText"));
        questionDifficultyCol.setCellValueFactory(new PropertyValueFactory<>("difficultyLevel"));

        examNumCol.setCellValueFactory(new PropertyValueFactory<>("examNum"));
        examCourseCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(courseNameFor(cellData.getValue().getCourseID())));
        examTeacherCol.setCellValueFactory(new PropertyValueFactory<>("teacherName"));
        examDurationCol.setCellValueFactory(new PropertyValueFactory<>("examTime"));
        examStatusCol.setCellValueFactory(cellData -> {
            Exam.ExamStatus status = cellData.getValue().getExamStatus();
            if (status == Exam.ExamStatus.APPROVED) return new SimpleStringProperty("Approved");
            if (status == Exam.ExamStatus.PENDING) return new SimpleStringProperty("Waiting for approval");
            if (status == Exam.ExamStatus.REJECTED) return new SimpleStringProperty("Rejected");
            return new SimpleStringProperty("");
        });

        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else {
            // Course names first so the tables can resolve them as the data arrives.
            PrincipalControl.getInstance().requestAllCourses();
            PrincipalControl.getInstance().requestAllQuestions();
            PrincipalControl.getInstance().requestAllExams();
        }
    }

    // Resolves a course ID to its display name, falling back to the raw ID if the name isn't loaded yet.
    private String courseNameFor(String courseId)
    {
        return courseNames.getOrDefault(courseId, courseId);
    }

    // Handles server responses: fills the course-name map, populates the questions/exams tables, or shows a server error.
    @Subscribe
    public void onServerMessage(Message message)
    {
        String command = message.getCommand();

        if (command.equals("ALL_COURSES_LIST")) {
            List<Course> courses = (List<Course>) message.getData();
            Platform.runLater(() -> {
                courseNames.clear();
                for (Course c : courses) {
                    courseNames.put(c.getId(), c.getCourseName());
                }
                // Refresh so already-loaded rows pick up the resolved course names.
                questionsTable.refresh();
                examsTable.refresh();
            });
        }
        else if (command.equals("ALL_QUESTIONS_LIST")) {
            List<Question> questions = (List<Question>) message.getData();
            Platform.runLater(() -> {
                questionsTable.getItems().clear();
                questionsTable.getItems().addAll(questions);
            });
        }
        else if (command.equals("ALL_EXAMS_LIST")) {
            List<Exam> exams = (List<Exam>) message.getData();
            Platform.runLater(() -> {
                examsTable.getItems().clear();
                examsTable.getItems().addAll(exams);
            });
        }
        else if (command.equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Server Error");
                alert.setHeaderText("Server Error");
                alert.setContentText("An error occurred while communicating with the server.");
                alert.showAndWait();
            });
        }
    }

    // Unregisters from the EventBus and navigates back to the principal main screen.
    @FXML
    void back(ActionEvent event) throws IOException
    {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("principalMainScreen");
    }
}
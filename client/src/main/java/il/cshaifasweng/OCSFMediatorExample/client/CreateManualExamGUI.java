package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Exam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CreateManualExamGUI {

    @FXML
    private ComboBox<Course> courseSelectCombo;

    @FXML
    private TextField durationField;

    @FXML
    private TableView<Question> questionsTable;

    @FXML
    private TableColumn<Question, String> idCol;

    @FXML
    private TableColumn<Question, String> textCol;

    @FXML
    private TableColumn<Question, String> topicCol;

    @FXML
    private TableColumn<Question, String> difficultyCol;

    @FXML
    private TableColumn<Question, String> pointsCol;

    @FXML
    private TextArea teacherNotesArea;

    @FXML
    private TextArea studentNotesArea;

    @FXML
    private Label totalPointsLabel;

    @FXML
    private Button cancelBtn;

    @FXML
    private Button createExamBtn;


    private Map<String, String> questionPointsMap = new HashMap<>();

    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        questionsTable.setEditable(true);
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        topicCol.setCellValueFactory(new PropertyValueFactory<>("topic"));
        textCol.setCellValueFactory(new PropertyValueFactory<>("questionText"));
        difficultyCol.setCellValueFactory(new PropertyValueFactory<>("difficultyLevel"));
        pointsCol.setCellValueFactory(cellData -> {
            String qId = cellData.getValue().getId();
            String currentPoints = questionPointsMap.getOrDefault(qId, "");
            return new SimpleStringProperty(currentPoints);
        });

        pointsCol.setCellFactory(TextFieldTableCell.forTableColumn());
        pointsCol.setOnEditCommit(event -> {
            Question selectedQuestion = event.getRowValue();
            String newPointsValue = event.getNewValue();
            questionPointsMap.put(selectedQuestion.getId(), newPointsValue);
            updateTotalPoints();
        });

        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null) {
            setupCourseComboBox(loggedInTeacher.getCourseList());
        }
    }

    private void setupCourseComboBox(List<Course> courses) {
        courseSelectCombo.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                return course == null ? "Choose a course..." : course.getCourseName();
            }
            @Override
            public Course fromString(String string) { return null; }
        });
        courseSelectCombo.getItems().addAll(courses);
    }

    @FXML
    void handleCourseSelection(ActionEvent event) {
        Course selectedCourse = courseSelectCombo.getValue();
        if (selectedCourse == null) return;

        questionPointsMap.clear();
        updateTotalPoints();

        List<Course> courseList = new ArrayList<>();
        courseList.add(selectedCourse);
        TeacherControl.getInstance().requestQuestionBank(courseList);
    }

    @Subscribe
    public void onQuestionsReceived(Message message) {
        if (message.getCommand().equals("QUESTIONS_LIST")) {
            List<Question> questions = (List<Question>) message.getData();
            Platform.runLater(() -> {
                questionsTable.getItems().clear();
                questionsTable.getItems().addAll(questions);
            });
        }
    }

    private void updateTotalPoints() {
        int sum = 0;
        for (String ptsStr : questionPointsMap.values()) {
            if (ptsStr != null && !ptsStr.trim().isEmpty()) {
                try {
                    sum += Integer.parseInt(ptsStr);
                } catch (NumberFormatException e) {
                    // התעלמות משגיאות הקלדה
                }
            }
        }

        totalPointsLabel.setText("Total Points: " + sum + " / 100");

        if (sum == 100) {
            totalPointsLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: green;");
        } else if (sum > 100) {
            totalPointsLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: red;");
        } else {
            totalPointsLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: black;");
        }
    }

    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        if (courseSelectCombo.getValue() == null) {
            showAlert("Please select a course.");
            return;
        }

        if (durationField.getText().trim().isEmpty() || !durationField.getText().matches("\\d+")) {
            showAlert("Please enter a valid numeric duration.");
            return;
        }

        List<Question> selectedQuestions = new ArrayList<>();
        List<Integer> assignedPoints = new ArrayList<>();
        int totalSum = 0;

        for (Question q : questionsTable.getItems()) {
            String ptsStr = questionPointsMap.get(q.getId());
            if (ptsStr != null && !ptsStr.trim().isEmpty()) {
                try {
                    int pts = Integer.parseInt(ptsStr);
                    if (pts > 0) {
                        selectedQuestions.add(q);
                        assignedPoints.add(pts);
                        totalSum += pts;
                    }
                } catch (NumberFormatException e) {
                    // התעלמות מערכים לא תקינים
                }
            }
        }

        if (totalSum != 100) {
            showAlert("Total points must equal exactly 100. Current total: " + totalSum);
            return;
        }

        int duration = Integer.parseInt(durationField.getText());
        String teacherName = TeacherControl.getInstance().getLoggedInTeacher().getPersonalName();

        Exam newExam = new Exam(
                courseSelectCombo.getValue().getId(),
                courseSelectCombo.getValue().getSubject(),
                teacherNotesArea.getText(),
                studentNotesArea.getText(),
                teacherName,
                duration,
                selectedQuestions,
                assignedPoints
        );
        SimpleClient.getClient().sendToServer(new Message("SAVE_NEW_EXAM", newExam));
        TeacherControl.getInstance().requestExamBank(null, null);
    }

    @Subscribe
    public void onNewExamReceived(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("EXAM_SAVE_SUCCESS")) {
            javafx.application.Platform.runLater(this::returnToDashboard);
        } else if (command.equals("EXAM_SAVE_FAILED")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("saving failed");
                alert.setHeaderText("failed to save exam");
                alert.setContentText("failed to save exam");
                alert.showAndWait();
            });
        }
    }

    private void returnToDashboard()
    {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("examDashBoard");
        }
        catch (IOException e)
        {
            System.err.println("Failed to load teacher dashboard: " + e.getMessage());
        }
    }

    @FXML
    void handleCancel(ActionEvent event) {
        returnToDashboard();
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Validation Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
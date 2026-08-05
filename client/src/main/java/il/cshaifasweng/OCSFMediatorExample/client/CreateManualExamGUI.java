package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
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

// Builds an exam by hand. The teacher picks a course, then types marks straight into the
// question table - typing a number above zero is what selects a question.
// The marks must total exactly 100, which is checked in TeacherControl.createManualExam
// before anything is sent. The finished exam starts as PENDING.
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


    // Marks the teacher has typed, keyed by question ID. Kept as text rather than numbers
    // because it holds half-typed input while editing. A question counts as chosen only
    // when its entry is a number above zero.
    private Map<String, String> questionPointsMap = new HashMap<>();

    // Runs when the screen loads: subscribes to the EventBus, sets up the table with an
    // editable points column, and fills the course drop-down. The question list stays
    // empty until a course is picked.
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
        // The marks live in questionPointsMap rather than on the Question itself, since a
        // question can be worth different marks in different exams. An untouched question
        // shows a blank cell, which reads as "not chosen".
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

    // Fills the course drop-down. The converter makes each entry show its course name, and
    // an empty selection reads "Choose a course...".
    private void setupCourseComboBox(List<Course> courses) {
        courseSelectCombo.setConverter(new StringConverter<Course>() {
            // Returns the text shown for this entry in the box.
            @Override
            public String toString(Course course) {
                return course == null ? "Choose a course..." : course.getCourseName();
            }
            // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
            @Override
            public Course fromString(String string) { return null; }
        });
        courseSelectCombo.getItems().addAll(courses);
    }

    // Loads the chosen course's questions. Any marks typed so far are cleared first, since
    // they belonged to the previous course's questions and an exam covers one course only.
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

    // Receives the question bank (QUESTIONS_LIST) and fills the table with it.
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

    // Adds up the marks and shows the running total, colouring it green at exactly 100 and
    // red above it. This is only a live hint for the teacher; the binding check happens in
    // TeacherControl.createManualExam.
    private void updateTotalPoints() {
        int sum = 0;
        for (String ptsStr : questionPointsMap.values()) {
            if (ptsStr != null && !ptsStr.trim().isEmpty()) {
                try {
                    sum += Integer.parseInt(ptsStr);
                } catch (NumberFormatException e) {
                    // Half-typed or non-numeric input is skipped, so the total does not
                    // jump about while the teacher is still typing.
                }
            }
        }

        totalPointsLabel.setText("Total Points: " + sum + " / 100");

        // Clear the previous colour first, otherwise the classes pile up and an old colour
        // can win.
        totalPointsLabel.getStyleClass().removeAll("text-success", "text-danger");
        if (sum == 100) {
            totalPointsLabel.getStyleClass().add("text-success");
        } else if (sum > 100) {
            totalPointsLabel.getStyleClass().add("text-danger");
        }
    }

    // Creates the exam from the chosen course, the duration and the marks typed into the
    // table. A course must be chosen and the duration must be a whole number.
    // The 100-point check is left to TeacherControl.createManualExam, which also decides
    // which questions count as chosen.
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

        int duration = Integer.parseInt(durationField.getText());
        TeacherControl.getInstance().createManualExam(courseSelectCombo.getValue(), duration, questionsTable.getItems(), questionPointsMap, teacherNotesArea.getText(), studentNotesArea.getText());

    }

    // Handles the server's answer to the save.
    // EXAM_SAVE_SUCCESS - returns to the dashboard.
    // EXAM_SAVE_FAILED - reports the problem and stays put, so the teacher does not lose
    //   the marks they typed.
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

    // Returns to the exam dashboard, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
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

    // Abandons the new exam and returns to the dashboard.
    @FXML
    void handleCancel(ActionEvent event) {
        returnToDashboard();
    }

    // Shows an error pop-up about something the teacher needs to correct.
    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Validation Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
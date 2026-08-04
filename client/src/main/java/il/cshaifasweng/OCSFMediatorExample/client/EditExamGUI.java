package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EditExamGUI {

    @FXML
    private Label examIdDisplayLabel;

    @FXML
    private TextField lockedCourseField;

    @FXML
    private TextField lockedSubjectField;

    @FXML
    private TextField examTimeField;

    @FXML
    private TextArea teacherNotesArea;

    @FXML
    private TextArea studentNotesArea;

    @FXML
    private Label totalPointsLabel;

    @FXML
    private TableView<Question> bankQuestionsTable;
    @FXML
    private TableColumn<Question, String> bankIdCol;
    @FXML
    private TableColumn<Question, String> bankTopicCol;
    @FXML
    private TableColumn<Question, String> bankTextCol;
    @FXML
    private TableColumn<Question, String> bankDiffCol;

    @FXML
    private TableView<Question> examQuestionsTable;
    @FXML
    private TableColumn<Question, String> examIdCol;
    @FXML
    private TableColumn<Question, String> examTopicCol;
    @FXML
    private TableColumn<Question, String> examTextCol;
    @FXML
    private TableColumn<Question, String> examPointsCol;

    @FXML
    private Button addQuestionBtn;
    @FXML
    private Button removeQuestionBtn;

    @FXML
    private Button cancelEditBtn;
    @FXML
    private Button saveAndKeepOriginalBtn;
    @FXML
    private Button saveChangesBtn;

    private Exam currentExam;
    private static EditExamGUI instance;

    private final ObservableList<Question> bankQuestionsList = FXCollections.observableArrayList();
    private final ObservableList<Question> examQuestionsList = FXCollections.observableArrayList();
    private final Map<String, String> questionPointsMap = new HashMap<>();

    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        instance = this;

        setupTables();
    }

    public static EditExamGUI getInstance() {
        return instance;
    }

    private void setupTables() {
        bankIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        bankTopicCol.setCellValueFactory(new PropertyValueFactory<>("topic"));
        bankTextCol.setCellValueFactory(new PropertyValueFactory<>("questionText"));
        bankDiffCol.setCellValueFactory(new PropertyValueFactory<>("difficultyLevel"));
        bankQuestionsTable.setItems(bankQuestionsList);

        examQuestionsTable.setEditable(true);
        examIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        examTopicCol.setCellValueFactory(new PropertyValueFactory<>("topic"));
        examTextCol.setCellValueFactory(new PropertyValueFactory<>("questionText"));

        examPointsCol.setCellValueFactory(cellData -> {
            String qId = cellData.getValue().getId();
            return new SimpleStringProperty(questionPointsMap.getOrDefault(qId, "0"));
        });

        examPointsCol.setCellFactory(TextFieldTableCell.forTableColumn());
        examPointsCol.setOnEditCommit(event -> {
            Question selectedQuestion = event.getRowValue();
            String newPointsValue = event.getNewValue();
            questionPointsMap.put(selectedQuestion.getId(), newPointsValue);
            updateTotalPoints();
        });

        examQuestionsTable.setItems(examQuestionsList);
    }

    public void loadExam(Exam exam) {
        this.currentExam = exam;

        if (exam != null) {
            examIdDisplayLabel.setText("Editing Exam ID: " + (exam.getExamNum() != null ? exam.getExamNum() : exam.getExamID()));
            lockedCourseField.setText(exam.getCourseName() != null ? exam.getCourseName() : exam.getCourseID());
            lockedSubjectField.setText(exam.getSubjectID());
            examTimeField.setText(String.valueOf(exam.getExamTime()));
            teacherNotesArea.setText(exam.getTeacherNotes());
            studentNotesArea.setText(exam.getStudentNotes());

            examQuestionsList.clear();
            questionPointsMap.clear();

            List<Question> questions = exam.getQuestions();
            List<Integer> points = exam.getPoints();

            if (questions != null) {
                for (int i = 0; i < questions.size(); i++) {
                    Question q = questions.get(i);
                    examQuestionsList.add(q);
                    int pt = (points != null && i < points.size()) ? points.get(i) : 0;
                    questionPointsMap.put(q.getId(), String.valueOf(pt));
                }
            }
            updateTotalPoints();
            List<Course> courseList = new ArrayList<>();
            Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
            if (loggedInTeacher != null && loggedInTeacher.getCourseList() != null) {
                for(Course course : loggedInTeacher.getCourseList()) {
                    if (course.getId().equals(currentExam.getCourseID())) {
                        courseList.add(course);
                    }
                }
            }
            TeacherControl.getInstance().requestQuestionBank(courseList);
        }
    }

    @Subscribe
    public void onQuestionsReceived(Message message) {
        if (message.getCommand().equals("QUESTIONS_LIST")) {
            List<Question> allQuestions = (List<Question>) message.getData();
            Platform.runLater(() -> {
                bankQuestionsList.clear();
                if (allQuestions != null) {
                    for (Question q : allQuestions) {
                        boolean existsInExam = examQuestionsList.stream().anyMatch(eq -> eq.getId().equals(q.getId()));
                        if (!existsInExam) {
                            bankQuestionsList.add(q);
                        }
                    }
                }
            });
        }
    }

    @FXML
    void handleAddQuestion(ActionEvent event) {
        Question selected = bankQuestionsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Please select a question from the bank to add.");
            return;
        }

        bankQuestionsList.remove(selected);
        examQuestionsList.add(selected);
        questionPointsMap.put(selected.getId(), "0");
        updateTotalPoints();
    }

    @FXML
    void handleRemoveQuestion(ActionEvent event) {
        Question selected = examQuestionsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Please select a question from the exam to remove.");
            return;
        }

        examQuestionsList.remove(selected);
        questionPointsMap.remove(selected.getId());
        bankQuestionsList.add(selected);
        updateTotalPoints();
    }

    private void updateTotalPoints() {
        int sum = 0;
        for (String ptsStr : questionPointsMap.values()) {
            if (ptsStr != null && !ptsStr.trim().isEmpty()) {
                try {
                    sum += Integer.parseInt(ptsStr.trim());
                } catch (NumberFormatException e) {
                    // ignore invalid input during typing
                }
            }
        }

        totalPointsLabel.setText("Total Points: " + sum + " / 100");

        if (sum == 100) {
            totalPointsLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: green;");
        } else if (sum > 100) {
            totalPointsLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: red;");
        } else {
            totalPointsLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: black;");
        }
    }

    @FXML
    void saveEditedExam(ActionEvent event) throws IOException {
        if (currentExam == null || !validateInput())
            return;

        updateExamObject(currentExam);
        SimpleClient.getClient().sendToServer(new Message("UPDATE_EXAM", currentExam));
    }

    @FXML
    void saveAndKeepOriginalExam(ActionEvent event) throws IOException {
        if (currentExam == null || !validateInput())
            return;

        List<Integer> pointsList = new ArrayList<>();
        for (Question q : examQuestionsList) {
            pointsList.add(Integer.parseInt(questionPointsMap.get(q.getId()).trim()));
        }

        int duration = Integer.parseInt(examTimeField.getText().trim());

        Exam newExam = new Exam(
                currentExam.getCourseID(),
                currentExam.getSubjectID(),
                teacherNotesArea.getText(),
                studentNotesArea.getText(),
                currentExam.getTeacherID(),
                currentExam.getTeacherName(),
                duration,
                new ArrayList<>(examQuestionsList),
                pointsList,
                currentExam.getCourseName()
        );

        SimpleClient.getClient().sendToServer(new Message("SAVE_NEW_EXAM", newExam));
    }

    private void updateExamObject(Exam exam) {
        exam.setExamTime(Integer.parseInt(examTimeField.getText().trim()));
        exam.setTeacherNotes(teacherNotesArea.getText());
        exam.setStudentNotes(studentNotesArea.getText());

        List<Integer> pointsList = new ArrayList<>();
        for (Question q : examQuestionsList) {
            String pts = questionPointsMap.get(q.getId());
            pointsList.add(pts != null ? Integer.parseInt(pts.trim()) : 0);
        }

        exam.setQuestions(new ArrayList<>(examQuestionsList));
        exam.setPoints(pointsList);
    }

    private boolean validateInput() {
        if (examTimeField.getText().trim().isEmpty() || !examTimeField.getText().trim().matches("\\d+")) {
            showAlert("Please enter a valid numeric duration.");
            return false;
        }

        if (examQuestionsList.isEmpty()) {
            showAlert("Exam must contain at least one question.");
            return false;
        }

        int totalPoints = 0;
        for (Question q : examQuestionsList) {
            String pts = questionPointsMap.get(q.getId());
            if (pts == null || pts.trim().isEmpty() || !pts.trim().matches("\\d+")) {
                showAlert("Please assign valid numeric points to all questions.");
                return false;
            }
            totalPoints += Integer.parseInt(pts.trim());
        }

        // בדיקה שהניקוד הכולל הוא בדיוק 100
        if (totalPoints != 100) {
            showAlert("Total exam points must equal exactly 100. Current total is: " + totalPoints);
            return false;
        }

        return true;
    }

    @Subscribe
    public void onEditExamResponse(Message message) {
        String command = message.getCommand();

        if (command.equals("EXAM_UPDATE_SUCCESS") || command.equals("UPDATE_EXAM_SUCCESS") ||
                command.equals("EXAM_SAVE_SUCCESS") || command.equals("SAVE_EXAM_SUCCESS")) {
            Platform.runLater(() -> {
                showAlert("Exam saved successfully!");
                returnToDashboard();
            });
        } else if (command.equals("UPDATE_EXAM_FAILED") || command.equals("EXAM_SAVE_FAILED")) {
            Platform.runLater(() -> showAlert("Failed to save the exam on server."));
        }
    }

    @FXML
    void cancelEdit(ActionEvent event) {
        returnToDashboard();
    }

    private void returnToDashboard() {
        try {
            if (EventBus.getDefault().isRegistered(this)) {
                EventBus.getDefault().unregister(this);
            }
            App.setRoot("examDashBoard");
        } catch (IOException e) {
            System.err.println("Failed to return to Exam Dashboard: " + e.getMessage());
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
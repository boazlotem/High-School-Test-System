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

// Lets a teacher edit an existing exam: change its duration and notes, move questions
// between the question bank and the exam, and set the marks for each one.
// It offers two ways to save - overwrite the exam, or keep the original and save the
// result as a new exam - and both require the marks to add up to exactly 100.
// The course and subject are shown but locked, since an exam cannot move between courses.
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
    // The screen that is currently loaded, so the dashboard can hand it an exam to edit.
    private static EditExamGUI instance;

    // The two tables' contents. A question sits in exactly one of them at a time: adding
    // or removing moves it across, so the bank always shows what is still available.
    private final ObservableList<Question> bankQuestionsList = FXCollections.observableArrayList();
    private final ObservableList<Question> examQuestionsList = FXCollections.observableArrayList();
    // Marks the teacher has typed, keyed by question ID. Kept as text rather than numbers
    // because it holds half-typed input while editing, and is only parsed when saving.
    private final Map<String, String> questionPointsMap = new HashMap<>();

    // Runs when the screen loads. Subscribes to the EventBus, records this controller as
    // the current one, and prepares the two tables. The exam itself arrives later, through
    // loadExam.
    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        instance = this;

        setupTables();
    }

    // Returns the controller of the screen currently loaded, or null if it is not open.
    public static EditExamGUI getInstance() {
        return instance;
    }

    // Wires up both tables' columns and makes the points column editable in place, so the
    // teacher can type marks straight into the table. Each edit is stored and the running
    // total refreshed at once.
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

        // The marks live in questionPointsMap rather than on the Question itself, since
        // the same question can be worth different marks in different exams. A question
        // with nothing recorded yet shows "0".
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

    // Fills the screen with an existing exam and asks the server for the matching question
    // bank. Call this after navigating here. Does nothing when given null.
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

            // The two lists line up by position, so index i gives both the question and
            // its marks. A missing or short points list falls back to 0 rather than
            // failing, so a partly built exam can still be opened.
            if (questions != null) {
                for (int i = 0; i < questions.size(); i++) {
                    Question q = questions.get(i);
                    examQuestionsList.add(q);
                    int pt = (points != null && i < points.size()) ? points.get(i) : 0;
                    questionPointsMap.put(q.getId(), String.valueOf(pt));
                }
            }
            updateTotalPoints();
            // Ask only for this exam's own course, so the bank cannot offer questions from
            // a course the exam does not belong to.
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

    // Receives the question bank (QUESTIONS_LIST) and fills the left-hand table with it.
    // Questions already in the exam are filtered out, so the same question cannot be added
    // twice. Runs on the network thread, so the UI work is wrapped in Platform.runLater.
    @Subscribe
    public void onQuestionsReceived(Message message) {
        if (message.getCommand().equals("QUESTIONS_LIST")) {
            List<Question> allQuestions = (List<Question>) message.getData();
            Platform.runLater(() -> {
                bankQuestionsList.clear();
                if (allQuestions != null) {
                    for (Question q : allQuestions) {
                        // Compare by ID, not by object: these questions arrived fresh from
                        // the server and are different objects from the ones in the exam.
                        boolean existsInExam = examQuestionsList.stream().anyMatch(eq -> eq.getId().equals(q.getId()));
                        if (!existsInExam) {
                            bankQuestionsList.add(q);
                        }
                    }
                }
            });
        }
    }

    // Moves the question selected in the bank into the exam, starting it at 0 marks.
    // Shows a message if nothing is selected.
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

    // Moves the question selected in the exam back to the bank and forgets its marks, so
    // re-adding it starts from 0 again. Shows a message if nothing is selected.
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

    // Adds up the marks and shows the running total, colouring it green at exactly 100 and
    // red above it. This is only a live hint for the teacher; the real check happens in
    // validateInput when saving.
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

        // Clear the previous colour first, otherwise the classes pile up and an old
        // colour can win.
        totalPointsLabel.getStyleClass().removeAll("text-success", "text-danger");
        if (sum == 100) {
            totalPointsLabel.getStyleClass().add("text-success");
        } else if (sum > 100) {
            totalPointsLabel.getStyleClass().add("text-danger");
        }
    }

    // Overwrites the existing exam with the changes on screen.
    // Sends UPDATE_EXAM. Nothing is sent unless the input passes validateInput.
    @FXML
    void saveEditedExam(ActionEvent event) throws IOException {
        if (currentExam == null || !validateInput())
            return;

        updateExamObject(currentExam);
        SimpleClient.getClient().sendToServer(new Message("UPDATE_EXAM", currentExam));
    }

    // Saves the changes as a brand new exam and leaves the original untouched. Useful for
    // building a variant of an exam without losing the one already approved.
    // The new exam starts as PENDING, so it goes to the course head for review.
    // Sends SAVE_NEW_EXAM. Nothing is sent unless the input passes validateInput.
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

    // Copies what is on screen back onto the exam object. Only ever called after
    // validateInput has passed, which is why the numbers can be parsed here without
    // catching anything.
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

    // Checks the exam can be saved, showing a message and returning false at the first
    // problem it finds: the duration must be a whole number, there must be at least one
    // question, every question needs whole-number marks, and the marks must total 100.
    // Returning true means the other save methods can parse the numbers safely.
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

        // Check that the total points add up to exactly 100.
        if (totalPoints != 100) {
            showAlert("Total exam points must equal exactly 100. Current total is: " + totalPoints);
            return false;
        }

        return true;
    }

    // Handles the server's answer to either save. On success it confirms and returns to
    // the dashboard; on failure it reports the problem and stays put so the teacher does
    // not lose their work.
    // Several success and failure names are accepted, because the two save paths reply
    // with different commands.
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

    // Abandons the edit and returns to the dashboard. Changes are only held on screen, so
    // nothing needs undoing.
    @FXML
    void cancelEdit(ActionEvent event) {
        returnToDashboard();
    }

    // Returns to the exam dashboard, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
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

    // Shows a pop-up and waits for the teacher to dismiss it. Used for both errors and
    // confirmations on this screen.
    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
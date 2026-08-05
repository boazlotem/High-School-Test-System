package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Exam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;


// The course head's exam review screen. It shows a whole exam - details, notes and every
// question with its correct answer - and is where an exam is approved or rejected.
// The same screen doubles as a read-only view for exams already decided, which is what the
// viewOnly setting controls.
public class
CourseHeadViewExamGUI {

    @FXML
    private Label examNumLabel;
    @FXML
    private Label examIdLabel;
    @FXML
    private Label courseLabel;
    @FXML
    private Label subjectLabel;
    @FXML
    private Label teacherLabel;
    @FXML
    private Label durationLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private Label teacherNotesLabel;
    @FXML
    private Label studentNotesLabel;
    @FXML
    private VBox disapprovalReasonBox;
    @FXML
    private Label disapprovalReasonLabel;
    @FXML
    private VBox questionsContainer;
    @FXML
    private Button backBtn;
    @FXML
    private Button approveBtn;
    @FXML
    private Button disapproveBtn;

    // When true the approve and reject buttons are hidden, so the exam can only be read.
    // Callers set this before navigating here, and backToList resets it - which is why the
    // pending list can rely on the default without setting it itself.
    public static boolean viewOnly = false;
    // Which list to return to. Reset to the pending list by backToList.
    public static String returnScreen = "examsPending";

    // The screen that is currently loaded, so the lists can hand it an exam to show.
    private static CourseHeadViewExamGUI instance;
    private Exam currentExam;

    // Runs when the screen loads: records this controller as the current one and subscribes
    // to the EventBus. The exam itself arrives later, through loadExam.
    @FXML
    public void initialize() {
        instance = this;
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
    }

    // Returns the controller of the screen currently loaded, or null if it is not open.
    public static CourseHeadViewExamGUI getInstance() {
        return instance;
    }

    // Fills the screen with the exam under review: its details, notes and questions.
    // The rejection reason box only appears once a reason exists, and the approve and
    // reject buttons only when viewOnly is false.
    // Call this after navigating here; it does nothing when given null.
    public void loadExam(Exam exam) {
        if (exam == null) {
            return;
        }

        currentExam = exam;
        examNumLabel.setText("Exam " + exam.getExamNum());
        examIdLabel.setText(exam.getExamID());
        courseLabel.setText(exam.getCourseName());
        subjectLabel.setText(exam.getSubjectID());
        teacherLabel.setText(exam.getTeacherName());
        durationLabel.setText(String.valueOf(exam.getExamTime()));

        Exam.ExamStatus status = exam.getExamStatus();
        if (status == Exam.ExamStatus.APPROVED)
            statusLabel.setText("Approved");
        else if (status == Exam.ExamStatus.REJECTED)
            statusLabel.setText("Rejected");
        else
            statusLabel.setText("Waiting for approval");

        teacherNotesLabel.setText(exam.getTeacherNotes());
        studentNotesLabel.setText(exam.getStudentNotes());

        String reason = exam.getRejectionReason();
        boolean hasReason = reason != null && !reason.isEmpty();
        disapprovalReasonBox.setVisible(hasReason);
        disapprovalReasonBox.setManaged(hasReason);
        if (hasReason) {
            disapprovalReasonLabel.setText(reason);
        }

        approveBtn.setVisible(!viewOnly);
        approveBtn.setManaged(!viewOnly);
        disapproveBtn.setVisible(!viewOnly);
        disapproveBtn.setManaged(!viewOnly);

        loadQuestions(exam);
    }

    // Builds one card per question, clearing any previous content first so re-opening
    // cannot stack two exams on the screen.
    private void loadQuestions(Exam exam) {
        questionsContainer.getChildren().clear();

        List<Question> questions = exam.getQuestions();
        List<Integer> points = exam.getPoints();
        if (questions == null) {
            return;
        }

        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            // The two lists line up by position. A missing or short points list gives null,
            // and the card then simply leaves the marks out.
            Integer questionPoints = (points != null && i < points.size()) ? points.get(i) : null;
            questionsContainer.getChildren().add(buildQuestionCard(i + 1, question, questionPoints));
        }
    }

    // Builds the card for one question: a heading with its topic, difficulty and marks, the
    // question text, an optional picture, and the four options with the correct one marked.
    // number is the position shown to the reader, counting from 1.
    private VBox buildQuestionCard(int number, Question question, Integer points) {
        VBox card = new VBox(6);
        card.getStyleClass().add("card-flush");

        Label header = new Label("Q" + number + ". " + question.getTopic() + " (" + question.getDifficultyLevel() + ")"
                + (points != null ? " - " + points + " pts" : ""));
        header.getStyleClass().add("text-strong");

        Label text = new Label(question.getQuestionText());
        text.setWrapText(true);

        card.getChildren().add(header);

        if (question.getQuestionDrawing() != null) {
            ImageView questionImageView = new ImageView(new Image(new ByteArrayInputStream(question.getQuestionDrawing())));
            questionImageView.setFitWidth(150);
            questionImageView.setFitHeight(150);
            questionImageView.setPreserveRatio(true);

            HBox textAndImageRow = new HBox(10, text, questionImageView);
            HBox.setHgrow(text, Priority.ALWAYS);
            text.setMaxWidth(Double.MAX_VALUE);
            textAndImageRow.setFillHeight(false);
            card.getChildren().add(textAndImageRow);
        } else {
            card.getChildren().add(text);
        }

        // Always four options, matching the fixed four a question is created with.
        // Note the options are numbered from 0 here, unlike the other screens, which
        // number them from 1.
        for (int i = 0; i < 4; i++) {
            boolean isCorrect = (i) == question.getCorrectAnswer();
            Label optionLabel = new Label((i) + ". " + question.getAnswer(i) + (isCorrect ? "  (correct)" : ""));
            optionLabel.setWrapText(true);
            optionLabel.getStyleClass().add("option-row");
            if (isCorrect) optionLabel.getStyleClass().add("option-row-correct");
            optionLabel.setMaxWidth(Double.MAX_VALUE);
            card.getChildren().add(optionLabel);
        }

        return card;
    }

    // Approves the exam, letting its teacher publish it. The server also pushes the news to
    // that teacher, so their dashboard updates on its own.
    @FXML
    void handleApprove(ActionEvent event) {
        if (currentExam == null) {
            return;
        }
        CourseHeadControl.getInstance().approveExam(currentExam.getExamNum());
    }

    // Rejects the exam, asking for a reason first. The reason is shown to the teacher, so
    // nothing is sent if the box is cancelled or left blank.
    @FXML
    void handleDisapprove(ActionEvent event) {
        if (currentExam == null) {
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Disapprove Exam");
        dialog.setHeaderText("Disapprove Exam");
        dialog.setContentText("Reason:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(reason -> {
            if (reason.trim().isEmpty()) {
                return;
            }
            CourseHeadControl.getInstance().disapproveExam(currentExam.getExamNum(), reason.trim());
        });
    }

    // Handles the server's answer to a decision. Either success returns to the list the
    // course head came from; either failure reports the problem and stays put, so the
    // decision can be tried again.
    @Subscribe
    public void onApproveResponse(Message message) {
        String command = message.getCommand();

        if (command.equals("EXAM_APPROVE_SUCCESS") || command.equals("EXAM_DISAPPROVE_SUCCESS")) {
            Platform.runLater(this::backToList);
        } else if (command.equals("EXAM_APPROVE_FAILED")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Approval Failed");
                alert.setHeaderText("Approval Failed");
                alert.setContentText("Failed to approve the exam.");
                alert.showAndWait();
            });
        } else if (command.equals("EXAM_DISAPPROVE_FAILED")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Disapproval Failed");
                alert.setHeaderText("Disapproval Failed");
                alert.setContentText("Failed to disapprove the exam.");
                alert.showAndWait();
            });
        }
    }

    // Returns to the list the course head came from, leaving the EventBus first.
    // The target is read before the shared settings are reset, so that the next visit
    // starts from a clean state - which is what lets the pending list rely on the defaults
    // instead of setting them itself.
    @FXML
    void backToList() {
        try {
            EventBus.getDefault().unregister(this);
            String target = returnScreen;
            viewOnly = false;
            returnScreen = "examsPending";
            App.setRoot(target);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

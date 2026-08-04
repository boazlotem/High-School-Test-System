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

    public static boolean viewOnly = false;
    public static String returnScreen = "examsPending";

    private static CourseHeadViewExamGUI instance;
    private Exam currentExam;

    @FXML
    public void initialize() {
        instance = this;
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
    }

    public static CourseHeadViewExamGUI getInstance() {
        return instance;
    }

    public void loadExam(Exam exam) {
        if (exam == null) {
            return;
        }

        currentExam = exam;
        examNumLabel.setText("Exam " + exam.getExamNum());
        examIdLabel.setText(exam.getExamID());
        courseLabel.setText(exam.getCourseID());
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

    private void loadQuestions(Exam exam) {
        questionsContainer.getChildren().clear();

        List<Question> questions = exam.getQuestions();
        List<Integer> points = exam.getPoints();
        if (questions == null) {
            return;
        }

        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            Integer questionPoints = (points != null && i < points.size()) ? points.get(i) : null;
            questionsContainer.getChildren().add(buildQuestionCard(i + 1, question, questionPoints));
        }
    }

    private VBox buildQuestionCard(int number, Question question, Integer points) {
        VBox card = new VBox(6);
        card.setStyle("-fx-background-color: #ffffff; -fx-padding: 15; -fx-background-radius: 5; -fx-border-color: #e2e8f0; -fx-border-radius: 5;");

        Label header = new Label("Q" + number + ". " + question.getTopic() + " (" + question.getDifficultyLevel() + ")"
                + (points != null ? " - " + points + " pts" : ""));
        header.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label text = new Label(question.getQuestionText());
        text.setWrapText(true);
        text.setStyle("-fx-font-size: 14px;");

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

        for (int i = 0; i < 4; i++) {
            boolean isCorrect = (i + 1) == question.getCorrectAnswer();
            Label optionLabel = new Label((i + 1) + ". " + question.getAnswer(i) + (isCorrect ? "  (correct)" : ""));
            optionLabel.setWrapText(true);
            optionLabel.setStyle(isCorrect
                    ? "-fx-padding: 6; -fx-background-color: #e8f8f5; -fx-background-radius: 3; -fx-text-fill: #27ae60; -fx-font-weight: bold;"
                    : "-fx-padding: 6; -fx-background-color: #f4f6f8; -fx-background-radius: 3;");
            optionLabel.setMaxWidth(Double.MAX_VALUE);
            card.getChildren().add(optionLabel);
        }

        return card;
    }

    @FXML
    void handleApprove(ActionEvent event) {
        if (currentExam == null) {
            return;
        }
        CourseHeadControl.getInstance().approveExam(currentExam.getExamNum());
    }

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

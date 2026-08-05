package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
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

// The teacher's review of one automatically graded submission. It shows every question
// with the correct answer and what the student picked, then lets the teacher either accept
// the computed grade or replace it with one of their own, giving a reason.
public class ViewCheckedExamGUI {

    @FXML private VBox questionsContainer;
    @FXML private Label finalGradeLabel;
    @FXML private VBox changeGradeBox;
    @FXML private TextField newGradeField;
    @FXML private TextArea changeReasonArea;
    @FXML private Button approveGradeBtn;
    @FXML private Button changeGradeBtn;
    private static CheckedExam currentExam;



    // Chooses the graded submission to review. Call this before navigating to this screen.
    public static void setSelectedExam(CheckedExam checkedExam)
    {
        currentExam=checkedExam;
    }

    // Runs when the screen loads: subscribes to the EventBus and draws the submission
    // chosen beforehand.
    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this))
        {
            EventBus.getDefault().register(this);
        }
        loadCheckedExam(currentExam);
    }

    // Draws the marked exam: one card per question, with the correct answer highlighted in
    // green and a wrong choice by the student marked in red, plus the grade.
    // Does nothing when given null.
    public void loadCheckedExam(CheckedExam checkedExam) {
        if (checkedExam != null)
        {
            questionsContainer.getChildren().clear();
            List<Question> questions = checkedExam.getSolvedExam().getExamInstance().getQuestions();
            List<Integer> studentAnswers = checkedExam.getSolvedExam().getStudentAnswer();

            for (int i = 0; i < questions.size(); i++) {
                Question q = questions.get(i);
                int studentAnswer = studentAnswers.get(i);
                int correctAnswer = q.getCorrectAnswer();

                VBox questionBox = new VBox(5);
                questionBox.setPadding(new javafx.geometry.Insets(10));
                questionBox.getStyleClass().add("card-flush");

                Label qText = new Label((i + 1) + ". " + q.getQuestionText());
                qText.getStyleClass().add("text-strong");

                if (q.getQuestionDrawing() != null) {
                    ImageView questionImageView = new ImageView(new Image(new ByteArrayInputStream(q.getQuestionDrawing())));
                    questionImageView.setFitWidth(150);
                    questionImageView.setFitHeight(150);
                    questionImageView.setPreserveRatio(true);

                    HBox textAndImageRow = new HBox(10, qText, questionImageView);
                    HBox.setHgrow(qText, Priority.ALWAYS);
                    qText.setMaxWidth(Double.MAX_VALUE);
                    textAndImageRow.setFillHeight(false);
                    questionBox.getChildren().add(textAndImageRow);
                } else {
                    questionBox.getChildren().add(qText);
                }

                // Numbered from 1 for the reader, while the comparisons below use the
                // 0-based index that both the answers and correctAnswer are stored as.
                for (int j = 0; j < q.getOptions().size(); j++) {
                    Label optionLabel = new Label((j + 1) + ". " + q.getOptions().get(j));

                    boolean isCorrectOption = (j == correctAnswer);
                    boolean isStudentAnswer = (j == studentAnswer);

                    if (isCorrectOption) {
                        optionLabel.getStyleClass().addAll("text-success", "text-strong");
                    }

                    if (isStudentAnswer) {
                        if (studentAnswer == correctAnswer) {
                            optionLabel.setText(optionLabel.getText() + " (Correct)");
                        } else {
                            // Drop the green added above before turning it red, so a wrong
                            // pick cannot end up carrying both colours.
                            optionLabel.setText(optionLabel.getText() + " (Student's Incorrect Answer)");
                            optionLabel.getStyleClass().removeAll("text-success");
                            optionLabel.getStyleClass().addAll("text-danger", "text-strong");
                        }
                    }

                    questionBox.getChildren().add(optionLabel);
                }
                questionsContainer.getChildren().add(questionBox);
            }

            finalGradeLabel.setText(String.valueOf(checkedExam.getGrade()));
        }
    }


    // Accepts the computed grade. It is marked as approved but not yet published, so
    // releasing it to the student stays a separate step on the dashboard.
    @FXML
    void handleApproveGrade(ActionEvent event) throws IOException
    {
        currentExam.setGradeApproved(true);
        currentExam.setPublished(false);

        TeacherControl.getInstance().saveCheckedExam(currentExam);
    }

    // Reveals the fields for entering a different grade and the reason for it.
    @FXML
    void handleShowChangeGradeFields(ActionEvent event) throws IOException
    {
        changeGradeBox.setVisible(true);
    }

    // Replaces the computed grade with the teacher's own. The grade must be between 0 and
    // 100 and a reason must be given, since the reason is shown to the student.
    // A changed grade is saved as not approved, so it goes back through the approval step.
    @FXML
    void handleConfirmChangeGrade(ActionEvent event)
    {
        try {
            int newGrade = Integer.parseInt(newGradeField.getText());
            String changeReason = changeReasonArea.getText();
            if (newGrade < 0 || newGrade > 100) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Validation Error");
                alert.setHeaderText(null);
                alert.setContentText("Exam grade must be between 0 and 100.");
                alert.showAndWait();
                return;
            }
            if (changeReason == null || changeReason.isEmpty()) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Validation Error");
                alert.setHeaderText(null);
                alert.setContentText("Please write the reason for the grade change");
                alert.showAndWait();
                return;
            }
            currentExam.setGrade(newGrade);
            currentExam.setExamComments(changeReason);
            currentExam.setGradeApproved(false);
            currentExam.setPublished(false);
            handleApproveGrade(new ActionEvent());
        }
        // Also catches a non-numeric grade, since parsing it is inside the try block.
        catch (Exception e)
        {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Validation Error");
            alert.setHeaderText(null);
            alert.setContentText("Exam grade must be between 0 and 100.");
            alert.showAndWait();
        }
    }
    // Handles the server's replies for this screen.
    // CHECKED_EXAM_SAVE_SUCCESS - returns to the dashboard.
    // CHECKED_EXAM_SAVE_FAILED - reports the problem, then still returns to the dashboard.
    // FOUND_CHECKED_EXAM - redraws the screen from a submission sent by the server.
    @Subscribe
    public void onApproveResponse(Message message) {
        String command = message.getCommand();
        if (command.equals("CHECKED_EXAM_SAVE_SUCCESS"))
        {
            returnToDashboard();
        }
        if (command.equals("CHECKED_EXAM_SAVE_FAILED")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Save Failed");
                alert.setHeaderText("Save Failed");
                alert.setContentText("Server Error.");
                alert.showAndWait();
            });
            returnToDashboard();
        }
        if(command.equals("FOUND_CHECKED_EXAM"))
        {
            loadCheckedExam((CheckedExam)message.getData());
        }
    }

    // Returns to the graded exams dashboard, leaving the EventBus first so this screen
    // stops receiving server messages once it is gone.
    private void returnToDashboard()
    {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("checkedExamsDashBoard");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
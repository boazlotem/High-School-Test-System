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

public class ViewCheckedExamGUI {

    @FXML private VBox questionsContainer;
    @FXML private Label finalGradeLabel;
    @FXML private VBox changeGradeBox;
    @FXML private TextField newGradeField;
    @FXML private TextArea changeReasonArea;
    @FXML private Button approveGradeBtn;
    @FXML private Button changeGradeBtn;
    private static CheckedExam currentExam;



    public static void setSelectedExam(CheckedExam checkedExam)
    {
        currentExam=checkedExam;
    }

    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this))
        {
            EventBus.getDefault().register(this);
        }
        loadCheckedExam(currentExam);
    }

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


    @FXML
    void handleApproveGrade(ActionEvent event) throws IOException
    {
        currentExam.setGradeApproved(true);
        currentExam.setPublished(false);

        TeacherControl.getInstance().saveCheckedExam(currentExam);
    }

    @FXML
    void handleShowChangeGradeFields(ActionEvent event) throws IOException
    {
        changeGradeBox.setVisible(true);
    }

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
            TeacherControl.getInstance().saveCheckedExam(currentExam);
        }
        catch (Exception e)
        {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Validation Error");
            alert.setHeaderText(null);
            alert.setContentText("Exam grade must be between 0 and 100.");
            alert.showAndWait();
        }
    }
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
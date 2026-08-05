package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.CheckedExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

public class StudentViewResultGUI {

    @FXML
    private Label examNumberLabel;

    @FXML
    private Label finalGradeLabel;

    @FXML
    private Label teacherCommentsLabel;

    @FXML
    private VBox questionsContainer;

    private static CheckedExam selectedResult;
    public static String returnScreen = "studentResults";


    @FXML
    public void initialize() {
        loadResult();
    }

    private void loadResult() {
        if (selectedResult == null ||
                selectedResult.getSolvedExam() == null ||
                selectedResult.getSolvedExam().getExamInstance() == null) {
            return;
        }

        examNumberLabel.setText(selectedResult.getSolvedExam().getExamInstance().getExamNum());
        finalGradeLabel.setText(String.valueOf(selectedResult.getGrade()));

        String comments = selectedResult.getExamComments();

        if (comments == null || comments.trim().isEmpty()) {
            teacherCommentsLabel.setText("No teacher comments.");
        } else {
            teacherCommentsLabel.setText(comments);
        }

        questionsContainer.getChildren().clear();

        List<Question> questions = selectedResult.getSolvedExam().getExamInstance().getQuestions();
        List<Integer> studentAnswers = selectedResult.getSolvedExam().getStudentAnswer();

        if (questions == null || studentAnswers == null) {
            return;
        }

        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);

            int studentAnswer = -1;

            if (i < studentAnswers.size() && studentAnswers.get(i) != null) {
                studentAnswer = studentAnswers.get(i);
            }

            int correctAnswer = question.getCorrectAnswer();

            VBox questionBox = new VBox(6);
            questionBox.setPadding(new javafx.geometry.Insets(10));
            questionBox.getStyleClass().add("card-flush");

            Label questionText = new Label((i + 1) + ". " + question.getQuestionText());
            questionText.setWrapText(true);
            questionText.getStyleClass().add("text-strong");

            if (question.getQuestionDrawing() != null) {
                ImageView questionImageView = new ImageView(new Image(new ByteArrayInputStream(question.getQuestionDrawing())));
                questionImageView.setFitWidth(150);
                questionImageView.setFitHeight(150);
                questionImageView.setPreserveRatio(true);

                HBox textAndImageRow = new HBox(10, questionText, questionImageView);
                HBox.setHgrow(questionText, Priority.ALWAYS);
                questionText.setMaxWidth(Double.MAX_VALUE);
                textAndImageRow.setFillHeight(false);
                questionBox.getChildren().add(textAndImageRow);
            } else {
                questionBox.getChildren().add(questionText);
            }

            if (question.getOptions() != null) {
                for (int j = 0; j < question.getOptions().size(); j++) {
                    Label optionLabel = new Label((j + 1) + ". " + question.getOptions().get(j));
                    optionLabel.setWrapText(true);

                    boolean isCorrectOption = (j == correctAnswer);
                    boolean isStudentAnswer = (j == studentAnswer);

                    if (isCorrectOption && isStudentAnswer) {
                        optionLabel.setText(optionLabel.getText() + "  (Your answer - Correct)");
                        optionLabel.getStyleClass().addAll("text-success", "text-strong");
                    }
                    else if (isCorrectOption) {
                        optionLabel.setText(optionLabel.getText() + "  (Correct answer)");
                        optionLabel.getStyleClass().addAll("text-success", "text-strong");
                    }
                    else if (isStudentAnswer) {
                        optionLabel.setText(optionLabel.getText() + "  (Your answer - Incorrect)");
                        optionLabel.getStyleClass().addAll("text-danger", "text-strong");
                    }

                    questionBox.getChildren().add(optionLabel);
                }
            }

            if (studentAnswer == -1) {
                Label unansweredLabel = new Label("No answer selected.");
                unansweredLabel.getStyleClass().addAll("text-danger", "text-strong");
                questionBox.getChildren().add(unansweredLabel);
            }

            questionsContainer.getChildren().add(questionBox);
        }
    }

    public static void setSelectedResult(CheckedExam checkedExam) {
        selectedResult = checkedExam;
    }


    @FXML
    void handleBackToResults(ActionEvent event) {
        try {
            selectedResult = null;
            App.setRoot(returnScreen);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
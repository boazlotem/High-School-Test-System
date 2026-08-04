package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.ActiveExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Exam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TakeExamGUI {

    @FXML
    private Label examTitleLabel;

    @FXML
    private Label examInfoLabel;

    @FXML
    private VBox studentNotesBox;

    @FXML
    private Label studentNotesLabel;

    @FXML
    private Label timerLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private VBox questionsContainer;

    @FXML
    private Button submitBtn;

    @FXML
    private Button backBtn;

    private ActiveExam activeExam;
    private final List<ToggleGroup> answerGroups = new ArrayList<>();
    private long startTimeMillis;
    private long remainingSeconds;
    private long totalSeconds;
    private Timeline timerTimeline;
    private boolean submitted = false;

    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        hideBackButton();

        activeExam = StudentControl.getInstance().getSelectedActiveExam();

        if (activeExam == null || activeExam.getExam() == null) {
            statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
            statusLabel.setText("No active exam was selected.");
            submitBtn.setDisable(true);
            showBackButton();
            return;
        }

        loadExam(activeExam);
    }

    private void loadExam(ActiveExam activeExam) {
        Exam exam = activeExam.getExam();

        examTitleLabel.setText("Exam " + exam.getExamNum());
        if(activeExam.getRealTime()!=exam.getExamTime())
        {
            examInfoLabel.setText(
                    "Course: " + activeExam.getExam().getCourseName()
                            + " | Subject: " + activeExam.getExam().getSubjectID()
                            + " | Duration: " + activeExam.getExam().getExamTime() + "(+"+(activeExam.getRealTime()-activeExam.getExam().getExamTime())+") minutes");
        }
        else {
            examInfoLabel.setText(
                    "Course: " + activeExam.getExam().getCourseName()
                            + " | Subject: " + exam.getSubjectID()
                            + " | Duration: " + activeExam.getExam().getExamTime() + " minutes"
            );
        }

        String studentNotes = exam.getStudentNotes();
        boolean hasStudentNotes = studentNotes != null && !studentNotes.trim().isEmpty();
        studentNotesBox.setVisible(hasStudentNotes);
        studentNotesBox.setManaged(hasStudentNotes);
        if (hasStudentNotes) {
            studentNotesLabel.setText(studentNotes);
        }

        statusLabel.setText("");
        startTimeMillis = System.currentTimeMillis();

        buildQuestions(exam.getQuestions());
        startTimer(activeExam.getRealTime());
    }

    private void buildQuestions(List<Question> questions) {
        questionsContainer.getChildren().clear();
        answerGroups.clear();

        if (questions == null || questions.isEmpty()) {
            Label emptyLabel = new Label("No questions found for this exam.");
            emptyLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
            questionsContainer.getChildren().add(emptyLabel);
            submitBtn.setDisable(true);
            return;
        }

        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);

            VBox questionBox = new VBox(10);
            questionBox.setPadding(new Insets(15));
            questionBox.setStyle(
                    "-fx-background-color: white;"
                            + "-fx-border-color: #bdc3c7;"
                            + "-fx-border-radius: 5;"
                            + "-fx-background-radius: 5;"
            );

            Label questionLabel = new Label((i + 1) + ". " + question.getQuestionText());
            questionLabel.setWrapText(true);
            questionLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

            if (question.getQuestionDrawing() != null) {
                ImageView questionImageView = new ImageView(new Image(new ByteArrayInputStream(question.getQuestionDrawing())));
                questionImageView.setFitWidth(150);
                questionImageView.setFitHeight(150);
                questionImageView.setPreserveRatio(true);

                HBox textAndImageRow = new HBox(10, questionLabel, questionImageView);
                HBox.setHgrow(questionLabel, Priority.ALWAYS);
                questionLabel.setMaxWidth(Double.MAX_VALUE);
                textAndImageRow.setFillHeight(false);
                questionBox.getChildren().add(textAndImageRow);
            } else {
                questionBox.getChildren().add(questionLabel);
            }

            ToggleGroup group = new ToggleGroup();
            answerGroups.add(group);

            List<String> options = question.getOptions();

            if (options != null) {
                for (int j = 0; j < options.size(); j++) {
                    RadioButton optionBtn = new RadioButton((j + 1) + ". " + options.get(j));
                    optionBtn.setWrapText(true);
                    optionBtn.setToggleGroup(group);

                    // חשוב: שומרים תשובה באינדקס 0-based, כמו correctAnswer אצלכם
                    optionBtn.setUserData(j);

                    optionBtn.setStyle("-fx-font-size: 14px; -fx-text-fill: #2c3e50;");
                    questionBox.getChildren().add(optionBtn);
                }
            }

            questionsContainer.getChildren().add(questionBox);
        }
    }

    private void startTimer(int durationMinutes) {
        totalSeconds = durationMinutes * 60L;

        timerTimeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            long elapsedSeconds = (System.currentTimeMillis() - startTimeMillis) / 1000;
            remainingSeconds = totalSeconds - elapsedSeconds;

            if (remainingSeconds <= 0) {
                timerLabel.setText("Time left: 00:00");
                if (timerTimeline != null) {
                    timerTimeline.stop();
                }

                if (!submitted) {
                    autoSubmitExam();
                }

                return;
            }

            long minutes = remainingSeconds / 60;
            long seconds = remainingSeconds % 60;

            timerLabel.setText(String.format("Time left: %02d:%02d", minutes, seconds));
        }));

        timerTimeline.setCycleCount(Timeline.INDEFINITE);
        timerTimeline.play();
    }

    @FXML
    void submitExam(ActionEvent event) {
        if (submitted) {
            return;
        }

        List<Integer> answers = collectAnswers(true);

        if (answers == null) {
            statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
            statusLabel.setText("Please answer all questions before submitting.");
            return;
        }

        submitAnswers(answers);
    }

    private void autoSubmitExam() {
        List<Integer> answers = collectAnswers(false);
        submitAnswers(answers);
    }

    private List<Integer> collectAnswers(boolean requireAllAnswered) {
        List<Integer> answers = new ArrayList<>();

        for (ToggleGroup group : answerGroups) {
            Toggle selectedToggle = group.getSelectedToggle();

            if (selectedToggle == null) {
                if (requireAllAnswered) {
                    return null;
                }

                // אם הזמן נגמר והשאלה לא נענתה, נשמור -1
                answers.add(-1);
            } else {
                answers.add((Integer) selectedToggle.getUserData());
            }
        }

        return answers;
    }

    private void submitAnswers(List<Integer> answers) {
        submitted = true;
        submitBtn.setDisable(true);

        if (timerTimeline != null) {
            timerTimeline.stop();
        }

        int timeUsed = Math.max(
                1,
                (int) Math.ceil((System.currentTimeMillis() - startTimeMillis) / 60000.0)
        );

        statusLabel.setStyle("-fx-text-fill: #2c3e50; -fx-font-weight: bold;");
        statusLabel.setText("Submitting exam...");

        StudentControl.getInstance().submitSolvedExam(answers, timeUsed);
    }

    @Subscribe
    public void onServerMessage(Message message) {
        Platform.runLater(() -> {
            String command = message.getCommand();

            if (command.equals("SUBMIT_SOLVED_EXAM_SUCCESS")) {
                statusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
                statusLabel.setText("Exam submitted successfully.");
                StudentControl.getInstance().getLoggedInStudent().setActiveExam(null);
                StudentControl.getInstance().getLoggedInStudent().setInExam(false);


                showBackButton();
            }

            else if (message.getCommand().equals("EXAM_ALREADY_SUBMITTED")) {
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Submission Blocked");
                    alert.setHeaderText(null);
                    alert.setContentText("This exam was already submitted. You cannot submit it again.");
                    alert.showAndWait();

                    try {
                        App.setRoot("studentScreen");
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
            }

            else if (command.equals("SUBMIT_SOLVED_EXAM_FAILED")) {
                submitted = false;
                submitBtn.setDisable(false);

                statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                statusLabel.setText("Failed to submit exam. Please try again.");
            }

            
            else if (command.equals("SERVER_ERROR")) {
                submitted = false;
                submitBtn.setDisable(false);

                statusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                statusLabel.setText("Server error. Please try again.");
            }

            else if(message.getCommand().equals("TIME_EXTENDED"))
            {
                Object[] extensionData = (Object[]) message.getData();
                ActiveExam ae = (ActiveExam) extensionData[0];
                int minutesToAdd = (int) extensionData[1];
                if (this.activeExam != null && this.activeExam.getExamNumber().equals(ae.getExamNumber()))
                {
                    this.totalSeconds += (minutesToAdd * 60L);
                    this.activeExam.setRealTime(minutesToAdd);
                    examInfoLabel.setText(
                            "Course: " + activeExam.getExam().getCourseName()
                                    + " | Subject: " + activeExam.getExam().getSubjectID()
                                    + " | Duration: " + activeExam.getExam().getExamTime() + "(+"+(activeExam.getRealTime()-activeExam.getExam().getExamTime())+") minutes");
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Exam Time Extended");
                    alert.setHeaderText(null);
                    alert.setContentText("The teacher has added " + minutesToAdd + " minutes to your exam!");
                    alert.show();
                }
            }
        });
    }

    @FXML
    void backToDashboard(ActionEvent event) {
        returnToStudentDashboard();
    }

    private void returnToStudentDashboard() {
        try {
            if (timerTimeline != null) {
                timerTimeline.stop();
            }

            if (EventBus.getDefault().isRegistered(this)) {
                EventBus.getDefault().unregister(this);
            }

            App.setRoot("studentScreen");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void hideBackButton() {
        if (backBtn != null) {
            backBtn.setVisible(false);
            backBtn.setManaged(false);
            backBtn.setDisable(true);
        }
    }

    private void showBackButton() {
        if (backBtn != null) {
            backBtn.setVisible(true);
            backBtn.setManaged(true);
            backBtn.setDisable(false);
        }
    }
}
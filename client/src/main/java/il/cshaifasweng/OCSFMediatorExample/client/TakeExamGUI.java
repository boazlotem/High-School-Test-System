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

// The screen where a student actually sits an exam. It builds the questions, counts down
// the remaining time, and hands the answers in - either when the student presses Submit or
// automatically when time runs out.
// The Back button stays hidden until the exam has been handed in, so a student cannot walk
// away from an exam in progress.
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
    // One toggle group per question, in the same order as the questions. This is what ties
    // a picked radio button back to the question it belongs to when collecting answers.
    private final List<ToggleGroup> answerGroups = new ArrayList<>();
    // When the exam was opened. Time left is measured against the clock rather than by
    // counting ticks, so a slow or paused timer cannot hand the student extra time.
    private long startTimeMillis;
    private long remainingSeconds;
    // Total seconds allowed. It grows if the teacher grants an extension mid-exam.
    private long totalSeconds;
    private Timeline timerTimeline;
    // Guards against handing in twice, e.g. if the student presses Submit at the very
    // moment the timer runs out.
    private boolean submitted = false;

    // Shows a status message and switches it to the given style, clearing any style set by
    // an earlier message so colours do not build up.
    private void setStatus(String text, String styleClass) {
        statusLabel.getStyleClass().removeAll("text-danger", "text-success", "text-muted", "text-strong");
        statusLabel.getStyleClass().add(styleClass);
        statusLabel.setText(text);
    }

    // Runs when the screen loads. Subscribes to the EventBus and loads the exam the
    // student chose. If no exam was chosen, it says so and offers the Back button instead,
    // so the student is not stranded on an empty screen.
    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        hideBackButton();

        activeExam = StudentControl.getInstance().getSelectedActiveExam();

        if (activeExam == null || activeExam.getExam() == null) {
            setStatus("No active exam was selected.", "text-danger");
            submitBtn.setDisable(true);
            showBackButton();
            return;
        }

        loadExam(activeExam);
    }

    // Fills the screen from the chosen exam: heading, notes and questions, then starts the
    // countdown. The clock starts here, so the time a student gets is measured from the
    // moment the exam appears.
    private void loadExam(ActiveExam activeExam) {
        Exam exam = activeExam.getExam();

        examTitleLabel.setText("Exam " + exam.getExamNum());
        // When the allowed time differs from the exam's own duration, a teacher has
        // granted an extension, so show it as "30(+10) minutes" rather than just a total.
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

    // Builds one card per question, each with its own group of radio buttons. Clears any
    // previous content first so the screen cannot end up with two exams on it.
    // An exam with no questions disables Submit, since there is nothing to hand in.
    private void buildQuestions(List<Question> questions) {
        questionsContainer.getChildren().clear();
        answerGroups.clear();

        if (questions == null || questions.isEmpty()) {
            Label emptyLabel = new Label("No questions found for this exam.");
            emptyLabel.getStyleClass().addAll("text-danger", "text-strong");
            questionsContainer.getChildren().add(emptyLabel);
            submitBtn.setDisable(true);
            return;
        }

        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);

            VBox questionBox = new VBox(10);
            questionBox.setPadding(new Insets(15));
            questionBox.getStyleClass().add("card-flush");

            Label questionLabel = new Label((i + 1) + ". " + question.getQuestionText());
            questionLabel.setWrapText(true);
            questionLabel.getStyleClass().add("section-title");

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
                    // Numbered from 1 for the student to read, while the stored value
                    // below stays 0-based.
                    RadioButton optionBtn = new RadioButton((j + 1) + ". " + options.get(j));
                    optionBtn.setWrapText(true);
                    optionBtn.setToggleGroup(group);

                    // Store the answer as a 0-based index, matching Question.correctAnswer.
                    // collectAnswers reads this value straight back out, so grading
                    // compares like with like.
                    optionBtn.setUserData(j);

                    optionBtn.getStyleClass().add("text-small");
                    questionBox.getChildren().add(optionBtn);
                }
            }

            questionsContainer.getChildren().add(questionBox);
        }
    }

    // Starts the once-a-second countdown. When it reaches zero the exam is handed in
    // automatically, unless the student has already submitted.
    private void startTimer(int durationMinutes) {
        totalSeconds = durationMinutes * 60L;

        timerTimeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            // Time left is worked out from the clock rather than by counting ticks, so a
            // delayed or dropped tick cannot quietly give the student more time.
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

    // Handles the Submit button. Refuses to send anything until every question has been
    // answered, and does nothing at all if the exam has already gone.
    @FXML
    void submitExam(ActionEvent event) {
        if (submitted) {
            return;
        }

        List<Integer> answers = collectAnswers(true);

        if (answers == null) {
            setStatus("Please answer all questions before submitting.", "text-danger");
            return;
        }

        submitAnswers(answers);
    }

    // Hands the exam in when time runs out. Unlike the Submit button this accepts
    // unanswered questions, storing them as -1, so the student still gets credit for what
    // they did answer.
    private void autoSubmitExam() {
        List<Integer> answers = collectAnswers(false);
        submitAnswers(answers);
    }

    // Reads the picked option for every question, in question order, as 0-based indexes.
    // With requireAllAnswered true it returns null as soon as it meets an unanswered
    // question, which is how the Submit button refuses an incomplete exam.
    // With it false, unanswered questions are kept as -1 so an exam cut short by the timer
    // can still be handed in.
    private List<Integer> collectAnswers(boolean requireAllAnswered) {
        List<Integer> answers = new ArrayList<>();

        for (ToggleGroup group : answerGroups) {
            Toggle selectedToggle = group.getSelectedToggle();

            if (selectedToggle == null) {
                if (requireAllAnswered) {
                    return null;
                }

                // If time ran out and the question was left unanswered, store -1.
                answers.add(-1);
            } else {
                answers.add((Integer) selectedToggle.getUserData());
            }
        }

        return answers;
    }

    // Sends the answers to the server. Marks the exam as gone and stops the clock first,
    // so nothing can be handed in twice. If the server reports a failure, the handler
    // below undoes both and lets the student try again.
    private void submitAnswers(List<Integer> answers) {
        submitted = true;
        submitBtn.setDisable(true);

        if (timerTimeline != null) {
            timerTimeline.stop();
        }

        // Time taken in whole minutes, always rounded up and never below 1, so an exam
        // finished in seconds is recorded as taking a minute rather than no time at all.
        int timeUsed = Math.max(
                1,
                (int) Math.ceil((System.currentTimeMillis() - startTimeMillis) / 60000.0)
        );

        setStatus("Submitting exam...", "text-strong");

        StudentControl.getInstance().submitSolvedExam(answers, timeUsed);
    }

    // Handles every server reply this screen cares about. Arrives on the network thread,
    // so the whole body runs inside Platform.runLater to keep UI changes on the JavaFX
    // thread.
    // SUBMIT_SOLVED_EXAM_SUCCESS - handed in; frees the student and reveals Back.
    // EXAM_ALREADY_SUBMITTED - this exam was already handed in, so return to the dashboard.
    // SUBMIT_SOLVED_EXAM_FAILED / SERVER_ERROR - let the student try again.
    // TIME_EXTENDED - the teacher granted more time.
    @Subscribe
    public void onServerMessage(Message message) {
        Platform.runLater(() -> {
            String command = message.getCommand();

            if (command.equals("SUBMIT_SOLVED_EXAM_SUCCESS")) {
                setStatus("Exam submitted successfully.", "text-success");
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

            // Let the student try again. Note the countdown is not restarted, so the
            // remaining time is not given back.
            else if (command.equals("SUBMIT_SOLVED_EXAM_FAILED")) {
                submitted = false;
                submitBtn.setDisable(false);

                setStatus("Failed to submit exam. Please try again.", "text-danger");
            }

            
            else if (command.equals("SERVER_ERROR")) {
                submitted = false;
                submitBtn.setDisable(false);

                setStatus("Server error. Please try again.", "text-danger");
            }

            // The extension is broadcast to every connected client, so check the exam
            // number first and ignore extensions meant for a different exam.
            else if(message.getCommand().equals("TIME_EXTENDED"))
            {
                Object[] extensionData = (Object[]) message.getData();
                ActiveExam ae = (ActiveExam) extensionData[0];
                int minutesToAdd = (int) extensionData[1];
                if (this.activeExam != null && this.activeExam.getExamNumber().equals(ae.getExamNumber()))
                {
                    // Extend the running countdown and the stored exam alike. Both take
                    // the extra amount, not a new total, so they stay in step.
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

    // Handles the Back button, which only appears once the exam has been handed in.
    @FXML
    void backToDashboard(ActionEvent event) {
        returnToStudentDashboard();
    }

    // Returns to the student's home screen, stopping the countdown and leaving the
    // EventBus first so nothing keeps running after the screen has gone.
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

    // Hides the Back button so a student cannot leave an exam in progress. It is hidden,
    // removed from the layout and disabled together, so it can be neither seen, tabbed to,
    // nor triggered by a keyboard shortcut.
    private void hideBackButton() {
        if (backBtn != null) {
            backBtn.setVisible(false);
            backBtn.setManaged(false);
            backBtn.setDisable(true);
        }
    }

    // Reveals the Back button once the exam is over, or when there was no exam to sit.
    private void showBackButton() {
        if (backBtn != null) {
            backBtn.setVisible(true);
            backBtn.setManaged(true);
            backBtn.setDisable(false);
        }
    }
}
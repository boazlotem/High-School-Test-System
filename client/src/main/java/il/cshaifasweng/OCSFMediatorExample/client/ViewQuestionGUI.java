package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;

public class ViewQuestionGUI {

    @FXML
    private Label idLabel;
    @FXML
    private Label courseLabel;
    @FXML
    private Label topicLabel;
    @FXML
    private Label difficultyLabel;
    @FXML
    private Label questionTextLabel;
    @FXML
    private Label ans1Label;
    @FXML
    private Label ans2Label;
    @FXML
    private Label ans3Label;
    @FXML
    private Label ans4Label;
    @FXML
    private Label correctAnswerLabel;
    @FXML
    private Button backBtn;

    public static ViewQuestionGUI instance;

    // Screen to return to when "Back" is pressed; callers set this before navigating here.
    public static String returnScreen = "questionDashBoard";

    /**
     * Loads the selected question data into the read-only labels.
     * This method should be called right before switching the scene to this GUI.
     * * @param question The question object selected from the teacher's table.
     */

        @FXML
        public void initialize()
        {
            instance = this;
        }

        public static ViewQuestionGUI getInstance()
        {
            return instance;
        }

        public void loadQuestion(Question question) {
            if (question != null) {
                idLabel.setText("ID: " + question.getId());
                courseLabel.setText(question.getCourseID());
                topicLabel.setText(question.getTopic());
                difficultyLabel.setText(question.getDifficultyLevel());
                questionTextLabel.setText(question.getQuestionText());

                ans1Label.setText("1. " + question.getAnswer(0));
                ans2Label.setText("2. " + question.getAnswer(1));
                ans3Label.setText("3. " + question.getAnswer(2));
                ans4Label.setText("4. " + question.getAnswer(3));
                correctAnswerLabel.setText("Option " + question.getCorrectAnswer());
            }
        }

    /**
     * Navigates back to the main teacher dashboard.
     * * @param event The button click event.
     */
    @FXML
    void backToMain(ActionEvent event) throws IOException {
        try {
            App.setRoot(returnScreen);
        }
        catch (IOException e) {
            e.printStackTrace();
        }
    }
}
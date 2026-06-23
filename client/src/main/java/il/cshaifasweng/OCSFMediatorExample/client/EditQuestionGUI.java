package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.List;

public class EditQuestionGUI {

    @FXML
    private Label questionIdDisplayLabel;
    @FXML
    private TextField lockedCourseField;
    @FXML
    private ComboBox<String> editDifficultyComboBox;
    @FXML
    private TextField editTopicField;
    @FXML
    private TextArea editQuestionTextArea;
    @FXML
    private TextField editAnswer1Field;
    @FXML
    private TextField editAnswer2Field;
    @FXML
    private TextField editAnswer3Field;
    @FXML
    private  TextField editAnswer4Field;
    @FXML
    private ComboBox<Integer> editCorrectAnswerComboBox;
    @FXML
    private Button cancelEditBtn;
    @FXML
    private Button saveChangesBtn;

    // We keep a reference to the original question to update its fields later
    private Question currentQuestion;
    private static EditQuestionGUI instance;

    // Automatically called by JavaFX after the FXML is loaded.
    @FXML
    public void initialize() {

        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        instance = this;
        editDifficultyComboBox.getItems().addAll("Easy", "Medium", "Hard");
        editCorrectAnswerComboBox.getItems().addAll(1, 2, 3, 4);
    }

    public static EditQuestionGUI getInstance()
    {
        return instance;
    }
    /**
     * Loads the existing question data into the editable fields.
     * * @param question The question object to be edited.
     */
    public void loadQuestion(Question question) {
        currentQuestion = question;

        if (question != null) {
            questionIdDisplayLabel.setText("Editing ID: " + question.getId());
            lockedCourseField.setText(question.getCourseID()); // Locked field

            editDifficultyComboBox.setValue(question.getDifficultyLevel());
            editTopicField.setText(question.getTopic());
            editQuestionTextArea.setText(question.getQuestionText());

            editAnswer1Field.setText(question.getAnswer(0));
            editAnswer2Field.setText(question.getAnswer(1));
            editAnswer3Field.setText(question.getAnswer(2));
            editAnswer4Field.setText(question.getAnswer(3));
            editCorrectAnswerComboBox.setValue(question.getCorrectAnswer());
        }
    }

    @FXML
    void saveEditedQuestion(ActionEvent event) throws IOException {
        if (currentQuestion == null) return;

        // 1. Update the local object with the new text from the GUI fields
        currentQuestion.setDifficultyLevel(editDifficultyComboBox.getValue());
        currentQuestion.setTopic(editTopicField.getText());
        currentQuestion.setQuestionText(editQuestionTextArea.getText());
        currentQuestion.setAnswer(0, editAnswer1Field.getText());
        currentQuestion.setAnswer(1, editAnswer2Field.getText());
        currentQuestion.setAnswer(2, editAnswer3Field.getText());
        currentQuestion.setAnswer(3, editAnswer4Field.getText());
        currentQuestion.setCorrectAnswer(editCorrectAnswerComboBox.getValue());
        SimpleClient.getClient().sendToServer(new Message("UPDATE_QUESTION", currentQuestion));
        TeacherControl.getInstance().requestQuestionBank(null);

    }
    @Subscribe
    public void onQuestionBankReceived(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("UPDATE_SUCCESS")) {
            javafx.application.Platform.runLater(this::returnToDashboard);
        }
        else if (command.equals("UPDATE_FAILED"))
        {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("saving failed");
                alert.setHeaderText("failed to update question");
                alert.setContentText("failed to update question");
                alert.showAndWait();
            });
        }
    }

    @FXML
    void cancelEdit(ActionEvent event) {
        returnToDashboard();
    }

    private void returnToDashboard() {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("questionDashBoard");
        } catch (IOException e) {
            System.err.println("Failed to load teacher dashboard: " + e.getMessage());
        }
    }
}
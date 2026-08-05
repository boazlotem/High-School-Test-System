package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;


// The form for editing a question already in the bank. It offers two ways to save:
// overwrite the question, or keep the original and save the result as a new question.
// The course is shown but locked, since a question cannot move between courses.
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
    @FXML
    private ImageView editImageView;

    // We keep a reference to the original question to update its fields later
    private Question currentQuestion;
    private static EditQuestionGUI instance;
    private byte[] currentImageBytes = null;

    // Automatically called by JavaFX after the FXML is loaded.
    // Subscribes to the EventBus, records this controller as the current one, and fills the
    // drop-downs. The question itself arrives later, through loadQuestion.
    @FXML
    public void initialize() {

        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        instance = this;
        editDifficultyComboBox.getItems().addAll("Easy", "Medium", "Hard");
        editCorrectAnswerComboBox.getItems().addAll(1, 2, 3, 4);
    }

    // Returns the controller of the screen currently loaded, or null if it is not open.
    public static EditQuestionGUI getInstance()
    {
        return instance;
    }
    // Loads the existing question data into the editable fields.
    // Call this after navigating here; it does nothing when given null.
    // Note the correct answer is put into the drop-down exactly as stored, while the
    // drop-down itself only offers 1 to 4 - so a value of 0 leaves it blank.
    public void loadQuestion(Question question) {
        currentQuestion = question;

        if (question != null)
        {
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
            currentImageBytes = question.getQuestionDrawing();
            if (currentImageBytes != null)
            {
                editImageView.setImage(new Image(new ByteArrayInputStream(currentImageBytes)));
            }
            else
            {
                editImageView.setImage(null);
            }
        }
    }

    // Opens a file chooser and replaces the question's picture, showing a preview.
    // Cancelling changes nothing, and a read failure is only logged.
    @FXML
    void uploadImage(ActionEvent event)
    {
        FileChooser fileChooser = new FileChooser();
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = fileChooser.showOpenDialog(null);
        if (file != null)
        {
            try
            {
                currentImageBytes = Files.readAllBytes(file.toPath());
                editImageView.setImage(new Image(new ByteArrayInputStream(currentImageBytes)));
            }
            catch (IOException e)
            {
                e.printStackTrace();
            }
        }
    }

    // Removes the question's picture. This only clears it on screen; it is not saved until
    // one of the save buttons is used.
    @FXML
    void removeImage(ActionEvent event)
    {
        currentImageBytes = null;
        editImageView.setImage(null);
    }

    // Overwrites the existing question with what is on screen. Any exam already using this
    // question will show the new wording.
    // Note the value taken from the correct-answer drop-down is 1 to 4, while everything
    // that reads Question.correctAnswer later treats it as counting from 0.
    // Sends UPDATE_QUESTION.
    @FXML
    void saveEditedQuestion(ActionEvent event) throws IOException
    {
        if (currentQuestion == null)
            return;

        // 1. Update the local object with the new text from the GUI fields
        currentQuestion.setDifficultyLevel(editDifficultyComboBox.getValue());
        currentQuestion.setTopic(editTopicField.getText());
        currentQuestion.setQuestionText(editQuestionTextArea.getText());
        currentQuestion.setAnswer(0, editAnswer1Field.getText());
        currentQuestion.setAnswer(1, editAnswer2Field.getText());
        currentQuestion.setAnswer(2, editAnswer3Field.getText());
        currentQuestion.setAnswer(3, editAnswer4Field.getText());
        currentQuestion.setCorrectAnswer(editCorrectAnswerComboBox.getValue());
        currentQuestion.setQuestionDrawing(currentImageBytes);
        SimpleClient.getClient().sendToServer(new Message("UPDATE_QUESTION", currentQuestion));
    }
    // Saves the changes as a brand new question and leaves the original untouched, so
    // exams already using it are unaffected. The course and topic are copied across.
    // Sends SAVE_NEW_QUESTION.
    @FXML
    void saveAndKeepOriginalQuestion(ActionEvent event) throws IOException
    {
        if (currentQuestion == null)
            return;

        // Create a new Question object with the same data as the current question
        Question newQuestion = new Question(currentQuestion.getCourseID(), currentQuestion.getTopic(), editDifficultyComboBox.getValue(), editQuestionTextArea.getText(),
                new String[]{
                        editAnswer1Field.getText(),
                        editAnswer2Field.getText(),
                        editAnswer3Field.getText(),
                        editAnswer4Field.getText()
                },
                editCorrectAnswerComboBox.getValue());
        newQuestion.setQuestionDrawing(currentImageBytes);
        SimpleClient.getClient().sendToServer(new Message("SAVE_NEW_QUESTION", newQuestion));
    }

    // Handles the server's answer to either save. Both success cases reload the question
    // bank and return to the dashboard; both failure cases report the problem and stay
    // put, so the teacher does not lose their work.
    // Two pairs of commands are handled because the two save paths reply differently:
    // UPDATE_SUCCESS/UPDATE_FAILED for overwriting, SAVE_SUCCESS/SAVE_FAILED for a copy.
    @Subscribe
    public void onEditQuestion(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("UPDATE_SUCCESS"))
        {
            Platform.runLater(()->{
                TeacherControl.getInstance().requestQuestionBank(null);
                returnToDashboard();
            });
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
        else if (message.getCommand().equals("SAVE_SUCCESS"))
        {
            Platform.runLater(()-> {
                TeacherControl.getInstance().requestQuestionBank(null);
                returnToDashboard();
            });
        }
        else if (command.equals("SAVE_FAILED"))
        {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("saving failed");
                alert.setHeaderText("failed to save question");
                alert.setContentText("failed to save question");
                alert.showAndWait();
            });
        }
    }

    // Abandons the edit and returns to the question bank. Changes are only held on screen,
    // so nothing needs undoing.
    @FXML
    void cancelEdit(ActionEvent event) {
        returnToDashboard();
    }

    // Returns to the question bank, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
    private void returnToDashboard() {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("questionDashBoard");
        } catch (IOException e) {
            System.err.println("Failed to load teacher dashboard: " + e.getMessage());
        }
    }
}
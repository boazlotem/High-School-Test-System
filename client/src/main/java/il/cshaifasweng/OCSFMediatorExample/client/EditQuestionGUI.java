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

    @FXML
    void removeImage(ActionEvent event)
    {
        currentImageBytes = null;
        editImageView.setImage(null);
    }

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
package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

// The form for adding a new question to the bank. The teacher picks a course, writes the
// question and its four options, marks the correct one, and can attach a picture.
// Every field must be filled before it can be saved.
public class CreateNewQuestionGUI
{
    @FXML
    private ComboBox<Course> newCourseComboBox;

    @FXML
    private TextField newTopicField;
    @FXML
    private TextArea newQuestionTextArea;
    @FXML
    private TextField newAns1;
    @FXML
    private TextField newAns2;
    @FXML
    private TextField newAns3;
    @FXML
    private TextField newAns4;
    @FXML
    private ComboBox<String> difficultyComboBox;
    @FXML
    private ComboBox<Integer> correctAnswerComboBox;
    @FXML
    private Button saveNewQuestionBtn;
    @FXML
    private Button cancelNewQuestionBtn;
    @FXML private ImageView imageView;
    @FXML private Label imageNameLabel;

    // The chosen picture's raw bytes, or null when no picture was attached.
    private byte[] selectedImageBytes = null;

    // Runs when the screen loads: subscribes to the EventBus and fills the drop-downs.
    // The correct-answer choices are shown as 1 to 4 for the teacher to read.
    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        difficultyComboBox.getItems().addAll("Easy", "Medium", "Hard");
        correctAnswerComboBox.getItems().addAll(1, 2, 3, 4);

        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null) {
            List<Course> courses = loggedInTeacher.getCourseList();
            newCourseComboBox.getItems().addAll(courses);

            // Make each entry show its course name instead of the object's default text.
            newCourseComboBox.setConverter(new StringConverter<Course>() {
                // Returns the text shown for this entry in the box.
                @Override
                public String toString(Course course) {
                    if (course == null) return "Select Course...";
                    return course.getCourseName();
                }
                // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
                @Override
                public Course fromString(String s) {
                    return null;
                }
            });
        }
    }
    // Opens a file chooser and attaches the chosen picture, showing a preview and the file
    // name. The whole file is read into memory, since the image travels with the question.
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
                selectedImageBytes = Files.readAllBytes(file.toPath());
                imageNameLabel.setText(file.getName());
                imageView.setImage(new Image(new ByteArrayInputStream(selectedImageBytes)));
            }
            catch (IOException e)
            {
                e.printStackTrace();
            }
        }
    }

    // Saves the new question, but only once every field has been filled; otherwise it
    // shows an error and sends nothing. The picture is optional.
    // Note the value taken from the correct-answer drop-down is 1 to 4, while everything
    // that reads Question.correctAnswer later - grading and the review screens - treats it
    // as counting from 0.
    // Sends SAVE_NEW_QUESTION.
    @FXML
    public void saveNewQuestion(ActionEvent event) throws IOException {
        if(newAns1.getText().isEmpty() || newAns2.getText().isEmpty() || newAns3.getText().isEmpty() || newAns4.getText().isEmpty() || newCourseComboBox.getValue() == null || newTopicField.getText().isEmpty() || newQuestionTextArea.getText().isEmpty() || difficultyComboBox.getValue()==null || correctAnswerComboBox.getValue()==null)
        {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("saving failed");
                alert.setHeaderText("failed to save question");
                alert.setContentText("Error! Fill all the fields!");
                alert.showAndWait();
            });
        }
        else
        {
            String[] answers = {newAns1.getText(), newAns2.getText(), newAns3.getText(), newAns4.getText()};

            String selectedCourseId = newCourseComboBox.getValue().getId();

            Question newQuestion = new Question(selectedCourseId, newTopicField.getText(), difficultyComboBox.getValue(), newQuestionTextArea.getText(), answers, correctAnswerComboBox.getValue());
            newQuestion.setQuestionDrawing(selectedImageBytes);
            SimpleClient.getClient().sendToServer(new Message("SAVE_NEW_QUESTION", newQuestion));
        }
    }

    // Handles the server's answer to the save.
    // SAVE_SUCCESS - reloads the question bank and returns to the dashboard.
    // SAVE_FAILED - reports the problem and stays put, so the teacher does not lose what
    //   they typed.
    @Subscribe
    public void onSaveNewQuestion(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("SAVE_SUCCESS"))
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
    // Abandons the new question and returns to the question bank.
    @FXML
    void cancelCreate(ActionEvent event)
    {
        returnToDashboard();
    }

    // Returns to the question bank, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
    private void returnToDashboard()
    {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("questionDashBoard");
        }
        catch (IOException e)
        {
            System.err.println("Failed to load teacher dashboard: " + e.getMessage());
        }
    }
}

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
import java.io.IOException;
import java.util.List;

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

            newCourseComboBox.setConverter(new StringConverter<Course>() {
                @Override
                public String toString(Course course) {
                    if (course == null) return "Select Course...";
                    return course.getCourseName();
                }

                @Override
                public Course fromString(String s) {
                    return null;
                }
            });
        }
    }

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
            SimpleClient.getClient().sendToServer(new Message("SAVE_NEW_QUESTION", newQuestion));
            TeacherControl.getInstance().requestQuestionBank(null);
        }
    }

    @Subscribe
    public void onQuestionBankReceived(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("SAVE_SUCCESS")) {
            javafx.application.Platform.runLater(this::returnToDashboard);
        } else if (command.equals("SAVE_FAILED")) {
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
    void cancelCreate(ActionEvent event)
    {
        returnToDashboard();
    }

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

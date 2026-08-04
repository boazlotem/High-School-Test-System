package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;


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
    private ImageView questionImageView;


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

        public void loadQuestion(Question question)
        {
            if (question != null)
            {
                List<Course> courses;
                if(TeacherControl.getInstance()!=null) {
                    courses = TeacherControl.getInstance().getLoggedInTeacher().getCourseList();
                }
                else
                {
                    courses=PrincipalControl.getInstance().getCoursesList();
                }
                String courseName;
                for (Course course : courses) {
                    if (course.getId().equals(question.getCourseID())) {
                        courseName = course.getCourseName();
                        courseLabel.setText(courseName + " (ID: " + question.getCourseID() + ")");
                        break;
                    }
                }


                idLabel.setText("ID: " + question.getId());
                topicLabel.setText(question.getTopic());
                difficultyLabel.setText(question.getDifficultyLevel());
                questionTextLabel.setText(question.getQuestionText());

                ans1Label.setText("1. " + question.getAnswer(0));
                ans2Label.setText("2. " + question.getAnswer(1));
                ans3Label.setText("3. " + question.getAnswer(2));
                ans4Label.setText("4. " + question.getAnswer(3));
                correctAnswerLabel.setText("Option " + (question.getCorrectAnswer()+1));
                if (question.getQuestionDrawing() != null)
                {
                    questionImageView.setImage(new Image(new ByteArrayInputStream(question.getQuestionDrawing())));
                    questionImageView.setVisible(true);
                    questionImageView.setManaged(true);
                }
                else
                {
                    questionImageView.setImage(null);
                    questionImageView.setVisible(false);
                    questionImageView.setManaged(false);
                }
            }
        }

    /**
     * Navigates back to the main teacher dashboard.
     * * @param event The button click event.
     */
    @FXML
    void backToMain(ActionEvent event) throws IOException
    {
        App.setRoot(returnScreen);
    }
}
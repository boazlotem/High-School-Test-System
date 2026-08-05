package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Exam;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
public class ViewExamGUI {

    @FXML
    private Label examIdLabel;
    @FXML
    private Label courseLabel;
    @FXML
    private Label durationLabel;

    @FXML
    private VBox teacherNotesBox;

    @FXML
    private Label teacherNotesLabel;

    @FXML
    private VBox studentNotesBox;

    @FXML
    private Label studentNotesLabel;

    @FXML
    private VBox questionsContainer;

    private static Exam selectedExam;

    // Course name supplied by the caller (e.g. the principal screen). When set, it overrides the
    // teacher-based lookup, which doesn't apply to non-teacher users such as the principal.
    private static String selectedCourseName;

    // Screen to return to when "Back" is pressed; callers set this before navigating here.
    public static String returnScreen = "examDashBoard";

    @FXML
    public void initialize() {
        if (selectedExam == null)
            return;

        String courseName;
        if (selectedCourseName != null && !selectedCourseName.isEmpty()) {
            courseName = selectedCourseName;
        } else {
            courseName = "";
            String examCourseID = selectedExam.getCourseID();
            Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();
            if (teacher != null && teacher.getCourseList() != null) {
                for (Course c : teacher.getCourseList()) {
                    if (c.getId().equals(examCourseID)) {
                        courseName = c.getCourseName();
                    }
                }
            }
        }
        examIdLabel.setText(selectedExam.getExamNum());
        courseLabel.setText(courseName);
        durationLabel.setText(selectedExam.getExamTime() + " mins");

        String teacherNotes = selectedExam.getTeacherNotes();
        boolean hasTeacherNotes = teacherNotes != null && !teacherNotes.trim().isEmpty();
        teacherNotesBox.setVisible(hasTeacherNotes);
        teacherNotesBox.setManaged(hasTeacherNotes);
        if (hasTeacherNotes) {
            teacherNotesLabel.setText(teacherNotes);
        }

        String studentNotes = selectedExam.getStudentNotes();
        boolean hasStudentNotes = studentNotes != null && !studentNotes.trim().isEmpty();
        studentNotesBox.setVisible(hasStudentNotes);
        studentNotesBox.setManaged(hasStudentNotes);
        if (hasStudentNotes) {
            studentNotesLabel.setText(studentNotes);
        }

        List<Question> questions = selectedExam.getQuestions();
        List<Integer> points = selectedExam.getPoints();
        for (int i = 0; i < questions.size(); i++)
        {
            Question q = questions.get(i);
            int pts = points.get(i);

            VBox singleQuestionBox = new VBox(12);
            singleQuestionBox.setStyle("-fx-background-color: #ffffff; -fx-padding: 20; -fx-border-color: #dcdde1; -fx-border-radius: 8; -fx-border-width: 1;");
            singleQuestionBox.setPadding(new Insets(15));

            Label questionTitle = new Label("Question " + (i + 1) + "  •  " + pts + " Points");
            questionTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 15px; -fx-text-fill: #2c3e50;");

            Label questionText = new Label(q.getQuestionText());
            questionText.setWrapText(true);
            questionText.setStyle("-fx-font-size: 14px; -fx-text-fill: #34495e;");

            singleQuestionBox.getChildren().add(questionTitle);

            if (q.getQuestionDrawing() != null) {
                ImageView questionImageView = new ImageView(new Image(new ByteArrayInputStream(q.getQuestionDrawing())));
                questionImageView.setFitWidth(150);
                questionImageView.setFitHeight(150);
                questionImageView.setPreserveRatio(true);

                HBox textAndImageRow = new HBox(10, questionText, questionImageView);
                HBox.setHgrow(questionText, Priority.ALWAYS);
                questionText.setMaxWidth(Double.MAX_VALUE);
                textAndImageRow.setFillHeight(false);
                singleQuestionBox.getChildren().add(textAndImageRow);
            } else {
                singleQuestionBox.getChildren().add(questionText);
            }

            List<String> options = q.getOptions();
            if (options != null && !options.isEmpty())
            {
                for (int j = 0; j < options.size(); j++) {
                    RadioButton optionRb = new RadioButton(options.get(j));
                    optionRb.setWrapText(true);
                    optionRb.setPadding(new Insets(0, 0, 0, 10)); // הזחה קלה שמאלה לאסתטיקה

                    optionRb.setMouseTransparent(true);
                    optionRb.setFocusTraversable(false);

                    if (j == q.getCorrectAnswer()) {
                        optionRb.setSelected(true);
                        optionRb.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-font-size: 14px;");
                    } else {
                        optionRb.setStyle("-fx-text-fill: #7f8fa6; -fx-font-size: 13px;");
                    }
                    singleQuestionBox.getChildren().add(optionRb);
                }
            }
            questionsContainer.getChildren().add(singleQuestionBox);
        }
    }
    public static void setSelectedExam(Exam exam)
    {
        selectedExam=exam;
    }

    // Sets the course name to display; pass null to fall back to the logged-in teacher's course list.
    public static void setCourseName(String courseName)
    {
        selectedCourseName = courseName;
    }

    @FXML
    void handleBack(ActionEvent event) {
        try {
            selectedExam = null;
            selectedCourseName = null;
            App.setRoot(returnScreen);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
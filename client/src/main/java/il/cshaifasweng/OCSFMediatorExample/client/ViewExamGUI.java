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
// A read-only preview of a whole exam, with the correct answer marked on each question.
// The exam to show is handed over through setSelectedExam before navigating here, because
// FXML controllers cannot be given constructor arguments.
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

    // Runs when the screen loads and builds the whole page from the chosen exam: the
    // heading, the two note boxes, and one card per question with its options.
    // Does nothing when no exam was handed over, leaving the screen blank.
    @FXML
    public void initialize() {
        if (selectedExam == null)
            return;

        // Work out the course name to display. A name set by the caller wins; otherwise
        // look it up in the signed-in teacher's courses, which finds nothing for a
        // principal and leaves the name empty.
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

        // Hide each notes box when there is nothing to show. Setting "managed" as well as
        // "visible" makes the layout close the gap instead of leaving a blank space.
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

        // Build one card per question. The two lists line up by position, so index i gives
        // both the question and the points it is worth.
        List<Question> questions = selectedExam.getQuestions();
        List<Integer> points = selectedExam.getPoints();
        for (int i = 0; i < questions.size(); i++)
        {
            Question q = questions.get(i);
            int pts = points.get(i);

            VBox singleQuestionBox = new VBox(12);
            singleQuestionBox.getStyleClass().add("card-flush");
            singleQuestionBox.setPadding(new Insets(15));

            Label questionTitle = new Label("Question " + (i + 1) + "  •  " + pts + " Points");
            questionTitle.getStyleClass().add("section-title");

            Label questionText = new Label(q.getQuestionText());
            questionText.setWrapText(true);
            questionText.getStyleClass().add("text-muted");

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
                    optionRb.setPadding(new Insets(0, 0, 0, 10)); // Small left indent for readability.

                    // This is a preview, not a quiz: the buttons are shown but cannot be
                    // clicked or tabbed into, so the marked answer stays as it is.
                    optionRb.setMouseTransparent(true);
                    optionRb.setFocusTraversable(false);

                    // correctAnswer is a 0-based index, and j counts from 0 too, so they
                    // compare directly. The right answer is ticked and highlighted.
                    if (j == q.getCorrectAnswer()) {
                        optionRb.setSelected(true);
                        optionRb.getStyleClass().addAll("text-success", "text-strong");
                    } else {
                        optionRb.getStyleClass().add("text-muted");
                    }
                    singleQuestionBox.getChildren().add(optionRb);
                }
            }
            questionsContainer.getChildren().add(singleQuestionBox);
        }
    }
    // Chooses the exam to show. Call this before navigating to this screen.
    public static void setSelectedExam(Exam exam)
    {
        selectedExam=exam;
    }

    // Sets the course name to display; pass null to fall back to the logged-in teacher's course list.
    public static void setCourseName(String courseName)
    {
        selectedCourseName = courseName;
    }

    // Returns to whichever screen sent the user here. It clears the chosen exam and course
    // name first, so a later visit cannot show leftovers from this one.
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
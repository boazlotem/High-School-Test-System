package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// Builds an exam automatically. The teacher picks a course, optionally narrows it to
// certain topics and difficulty levels, says how many questions and how long, and the
// server chooses the questions.
// Marks are not typed in here: the 100 points are shared evenly among whatever questions
// come back. The finished exam starts as PENDING, like any other.
public class CreateAutoExamGUI {

    @FXML
    private ComboBox<Course> courseSelectCombo;

    @FXML
    private MenuButton topicMenuBtn;

    @FXML
    private MenuButton difficultyMenuBtn;

    @FXML
    private TextField durationField;

    @FXML
    private TextField numQuestionsField;

    @FXML
    private TextArea teacherNotesArea;

    @FXML
    private TextArea studentNotesArea;

    // Runs when the screen loads: subscribes to the EventBus, fills the difficulty choices
    // and the course drop-down. The topic choices stay empty until a course is picked,
    // since topics belong to a course.
    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        List<String> difficultyLevel=new ArrayList<>();
        difficultyLevel.add("Easy");
        difficultyLevel.add("Medium");
        difficultyLevel.add("Hard");
        setupMultiSelectMenu(difficultyMenuBtn, difficultyLevel);
        List<Course> courses=TeacherControl.getInstance().getLoggedInTeacher().getCourseList();
        setupCourseComboBox(courses);
    }


    // Fills a menu button with tick boxes so several options can be chosen at once.
    // Used for both the difficulty and the topic menus, and it replaces whatever was there
    // before - which is how the topic menu is refilled when the course changes.
    private void setupMultiSelectMenu(MenuButton menuBtn, List<String> options) {
        menuBtn.getItems().clear();
        for (String option : options) {
            CheckBox cb = new CheckBox(option);
            CustomMenuItem item = new CustomMenuItem(cb);
            // Keep the menu open after each tick, so several can be chosen in one go.
            item.setHideOnClick(false);
            menuBtn.getItems().add(item);
        }
    }

    // Fills the course drop-down. The converter makes each entry show its course name, and
    // an empty selection reads "Choose a course...".
    private void setupCourseComboBox(List<Course> courses) {
        courseSelectCombo.setConverter(new StringConverter<Course>()
        {
            // Returns the text shown for this entry in the box.
            @Override
            public String toString(Course course)
            {
                return course == null ? "Choose a course..." : course.getCourseName();
            }
            // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
            @Override
            public Course fromString(String string) { return null; }
        });
        courseSelectCombo.getItems().addAll(courses);
    }

    // Asks the server for the chosen course's topics, so the topic menu can be filled with
    // topics that actually exist for it.
    @FXML
    void handleCourseSelection(ActionEvent event) throws IOException
    {
        Course selectedCourse = courseSelectCombo.getValue();
        if (selectedCourse == null)
            return;
        TeacherControl.getInstance().getAllTopics(selectedCourse.getId());
    }

    // Receives the course's topics (TOPIC_LIST) and fills the topic menu with them.
    // On TOPIC_ERROR it reports the problem and returns to the dashboard, since an exam
    // cannot be generated without topics to choose from.
    @Subscribe
    public void onTopicReceived(Message message) {
        if (message.getCommand().equals("TOPIC_LIST")) {
            List<String> topics = (List<String>) message.getData();
            Platform.runLater(() -> {
                setupMultiSelectMenu(topicMenuBtn, topics);
            });
        }
        else if(message.getCommand().equals("TOPIC_ERROR"))
        {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Server Error");
            alert.setHeaderText(null);
            alert.setContentText("Server Error. Error loading topics options");
            alert.showAndWait();
            returnToDashboard();
        }
    }

    // Handles the two-step generation. The server first picks the questions
    // (AUTO_EXAM_SUCCESS); this then shares 100 points among them and saves the exam,
    // whose own reply is EXAM_SAVE_SUCCESS.
    // Either failure reports the problem and returns to the dashboard.
    @Subscribe
    public void onAutoExamResponse(Message message) throws IOException {
        if (message.getCommand().equals("AUTO_EXAM_FAILED") || message.getCommand().equals("EXAM_SAVE_FAILED")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Generation Failed");
                alert.setHeaderText("Cannot Generate Exam");
                alert.setContentText("Cannot Generate Exam");
                alert.showAndWait();
                returnToDashboard();
            });
        }
        else if (message.getCommand().equals("AUTO_EXAM_SUCCESS")) {
            List<Question> randomlySelectedQuestions = (List<Question>) message.getData();
            List<Integer> assignedPoints = new ArrayList<>();
            int numOfQuestions = randomlySelectedQuestions.size();
            // Share 100 points as evenly as possible. The leftover from the division is
            // spread one point at a time over the first few questions, so the total is
            // always exactly 100 - e.g. 3 questions become 34, 33, 33.
            int basePoints = 100 / numOfQuestions;
            int remainder = 100 % numOfQuestions;

            for (int i = 0; i < numOfQuestions; i++) {
                if (i < remainder) {
                    assignedPoints.add(basePoints + 1);
                } else {
                    assignedPoints.add(basePoints);
                }
            }
            TeacherControl.getInstance().createAutoExam(courseSelectCombo.getValue(), teacherNotesArea.getText(), studentNotesArea.getText(), Integer.parseInt(durationField.getText()), randomlySelectedQuestions, assignedPoints);
        }
        else if(message.getCommand().equals("EXAM_SAVE_SUCCESS"))
        {
            returnToDashboard();
        }
    }


    // Asks the server to pick questions matching the chosen course, topics and difficulty.
    // Leaving the topic or difficulty menu untouched counts as choosing all of them, so a
    // teacher who only sets a course still gets an exam.
    // The duration and question count must both be whole numbers, otherwise it reports the
    // problem and sends nothing. Does nothing when no course is chosen.
    @FXML
    void handleGenerateAutoExam(ActionEvent event) throws IOException {
        Course selectedCourse = courseSelectCombo.getValue();
        if (selectedCourse == null) {
            return;
        }

        List<String> selectedDifficulties = new ArrayList<>();
        for (MenuItem item : difficultyMenuBtn.getItems()) {
            CustomMenuItem customItem = (CustomMenuItem) item;
            CheckBox cb = (CheckBox) customItem.getContent();
            if (cb.isSelected()) {
                selectedDifficulties.add(cb.getText());
            }
        }
        // Nothing ticked means "no preference", so take them all rather than searching for
        // questions matching an empty list and finding none.
        if(selectedDifficulties.isEmpty())
        {
            for (MenuItem item : difficultyMenuBtn.getItems())
            {
                CustomMenuItem customItem = (CustomMenuItem) item;
                CheckBox cb = (CheckBox) customItem.getContent();
                selectedDifficulties.add(cb.getText());
            }
        }

        List<String> selectedTopics = new ArrayList<>();
        for (MenuItem item : topicMenuBtn.getItems())
        {
            CustomMenuItem customItem = (CustomMenuItem) item;
            CheckBox cb = (CheckBox) customItem.getContent();
            if (cb.isSelected()) {
                selectedTopics.add(cb.getText());
            }
        }

        // Same again for topics: nothing ticked means every topic is allowed.
        if(selectedTopics.isEmpty())
        {
            for (MenuItem item : topicMenuBtn.getItems())
            {
                CustomMenuItem customItem = (CustomMenuItem) item;
                CheckBox cb = (CheckBox) customItem.getContent();
                selectedTopics.add(cb.getText());
            }
        }
        if (durationField.getText().trim().isEmpty() || !durationField.getText().matches("\\d+")) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Server Error");
            alert.setHeaderText(null);
            alert.setContentText("Please enter a valid numeric duration.");
            alert.showAndWait();
            return;
        }

        if (numQuestionsField.getText().trim().isEmpty() || !numQuestionsField.getText().matches("\\d+"))
        {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Server Error");
            alert.setHeaderText(null);
            alert.setContentText("Please enter a valid numeric question amount.");
            alert.showAndWait();
            return;
        }
        int questionNum=Integer.parseInt(numQuestionsField.getText());
        TeacherControl.getInstance().getAutoExamQuestions(selectedCourse.getId(), questionNum, selectedTopics, selectedDifficulties);
    }
    // Abandons the new exam and returns to the dashboard.
    public void handleCancel(ActionEvent event)
    {
        returnToDashboard();
    }

    // Returns to the exam dashboard, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
    private void returnToDashboard()
    {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("examDashBoard");
        }
        catch (IOException e)
        {
            System.err.println("Failed to load teacher dashboard: " + e.getMessage());
        }
    }
}
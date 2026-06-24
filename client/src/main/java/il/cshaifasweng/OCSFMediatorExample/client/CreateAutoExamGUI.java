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


    private void setupMultiSelectMenu(MenuButton menuBtn, List<String> options) {
        menuBtn.getItems().clear();
        for (String option : options) {
            CheckBox cb = new CheckBox(option);
            CustomMenuItem item = new CustomMenuItem(cb);
            item.setHideOnClick(false);
            menuBtn.getItems().add(item);
        }
    }

    private void setupCourseComboBox(List<Course> courses) {
        courseSelectCombo.setConverter(new StringConverter<Course>()
        {
            @Override
            public String toString(Course course)
            {
                return course == null ? "Choose a course..." : course.getCourseName();
            }
            @Override
            public Course fromString(String string) { return null; }
        });
        courseSelectCombo.getItems().addAll(courses);
    }

    @FXML
    void handleCourseSelection(ActionEvent event) throws IOException
    {
        Course selectedCourse = courseSelectCombo.getValue();
        if (selectedCourse == null)
            return;
        TeacherControl.getInstance().getAllTopics(selectedCourse.getId());
    }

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
    public void handleCancel(ActionEvent event)
    {
        returnToDashboard();
    }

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
package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;

import java.io.IOException;
import java.util.List;

public class BotCreationScreenGUI {

    @FXML
    private ComboBox<Course> courseCombo;

    @FXML
    private Button backBtn;

    @FXML
    private Button createBtn;

    @FXML
    public void initialize() {
        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null) {
            setupCourseComboBox(loggedInTeacher.getCourseList());
        }
    }

    private void setupCourseComboBox(List<Course> courses) {
        courseCombo.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                return course == null ? "Select..." : course.getCourseName();
            }
            @Override
            public Course fromString(String string) { return null; }
        });
        if (courses != null) {
            courseCombo.getItems().addAll(courses);
        }
    }

    @FXML
    void back(ActionEvent event) throws IOException {
        App.setRoot("teacherMainScreen");
    }
}
package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import org.greenrobot.eventbus.EventBus;

import java.io.IOException;

// The teacher's home screen. It holds no data of its own - every button just switches to
// another screen - so the only thing it sets up is the greeting.
public class teacherMainScreenGUI
{

    @FXML
    private Label usernameLabel;

    // Runs when the screen loads. Shows the signed-in teacher's name, or nothing when
    // somehow no one is signed in.
    @FXML
    void initialize() {
        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");
    }

    // Opens the screen where the teacher picks a manual or automatic exam.
    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        App.setRoot("createExamChoice");
    }

    // Signs the teacher out and returns to the login screen. It clears the remembered
    // teacher and leaves the EventBus so this screen stops receiving server messages once
    // it is gone.
    @FXML
    void logout(ActionEvent event) throws IOException {
        Teacher currentTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (currentTeacher != null) {
            UserControl.getInstance().logout(currentTeacher.getUserID());
            TeacherControl.getInstance().setLoggedInTeacher(null);
        }

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }

    // Opens the question bank, where the teacher manages their questions.
    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        App.setRoot("questionDashBoard");

    }

    // Opens the exam dashboard, which lists this teacher's exams and their statuses.
    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        App.setRoot("examDashBoard");
    }

    // Opens the screen for creating and managing this teacher's study bots.
    @FXML
    void handleCreateBot(ActionEvent event) throws IOException {
        App.setRoot("botCreationScreen");
    }
    // Opens the list of student submissions waiting to be graded.
    @FXML
    void handleCheckedExams(ActionEvent event) throws IOException {
        App.setRoot("checkedExamsDashBoard");

    }

}

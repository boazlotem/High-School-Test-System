package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.User;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;

import java.io.IOException;

// A fork in the road between building an exam by hand and having one generated. It holds
// no data - every button just switches to another screen.
public class CreateExamChoiceGUI {

    @FXML
    private Label usernameLabel;

    // Runs when the screen loads and shows the signed-in teacher's name.
    @FXML
    void initialize() {
        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");
    }

    // Opens the screen for picking questions by hand.
    @FXML
    void goManual(MouseEvent event) throws IOException {
        App.setRoot("createManualExam");
    }

    // Opens the screen where the server picks questions by topic and difficulty.
    @FXML
    void goAuto(MouseEvent event) throws IOException {
        App.setRoot("createAutoExam");
    }

    // Returns to the teacher's home screen.
    @FXML
    void goHome(ActionEvent event) throws IOException {
        App.setRoot("teacherMainScreen");
    }

    // Opens the exam dashboard.
    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        App.setRoot("examDashBoard");
    }

    // Opens the question bank.
    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        App.setRoot("questionDashBoard");
    }

    // Opens the list of submissions waiting to be graded.
    @FXML
    void handleCheckedExams(ActionEvent event) throws IOException {
        App.setRoot("checkedExamsDashBoard");
    }

    // Opens the study bot management screen.
    @FXML
    void handleCreateBot(ActionEvent event) throws IOException {
        App.setRoot("botCreationScreen");
    }

    // Signs the teacher out and returns to the login screen.
    @FXML
    void logout(ActionEvent event) throws IOException {
        User currentUser = UserControl.getInstance().getLoggedInUser();
        if (currentUser != null) {
            UserControl.getInstance().logout(currentUser.getUserID());
            TeacherControl.getInstance().setLoggedInTeacher(null);
        }
        App.setRoot("login");
    }
}

package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.io.IOException;

public class StudentGUI {

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label studentInfoLabel;

    @FXML
    private Button enterExamBtn;

    @FXML
    private Button resultsBtn;

    @FXML
    private Button botBtn;

    @FXML
    private Button logoutBtn;

    @FXML
    public void initialize() {
        Student student = StudentControl.getInstance().getLoggedInStudent();

        if (student != null) {
            welcomeLabel.setText("Exam System - Student Workspace");
            studentInfoLabel.setText("Welcome, " + student.getPersonalName());
        } else {
            welcomeLabel.setText("Exam System - Student Workspace");
            studentInfoLabel.setText("Welcome, Student");
        }
    }

    @FXML
    void logout(ActionEvent event) throws IOException {
        Student currentStudent = StudentControl.getInstance().getLoggedInStudent();

        if (currentStudent != null) {
            UserControl.getInstance().logout(currentStudent.getUserID());
            StudentControl.getInstance().setLoggedInStudent(null);
        }

        App.setRoot("login");
    }

    @FXML
    void enterExamCode(ActionEvent event) {
        System.out.println("Enter Exam Code clicked - not implemented yet.");
    }

    @FXML
    void viewResults(ActionEvent event) {
        System.out.println("My Results clicked - not implemented yet.");
    }

    @FXML
    void openLearningBot(ActionEvent event) {
        System.out.println("Learning Bot clicked - not implemented yet.");
    }
}
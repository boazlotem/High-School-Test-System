package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.ActiveExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Exam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import org.greenrobot.eventbus.EventBus;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.io.IOException;

public class StudentPreExamIdentityGUI {

    @FXML
    private Label examTitleLabel;

    @FXML
    private Label examInfoLabel;

    @FXML
    private Label instructionLabel;

    @FXML
    private TextField studentIdField;

    @FXML
    private Label identityStatusLabel;

    @FXML
    private Button startExamBtn;

    @FXML
    private Button backBtn;

    private ActiveExam activeExam;

    @FXML
    public void initialize() {
        activeExam = StudentControl.getInstance().getSelectedActiveExam();

        if (activeExam == null || activeExam.getExam() == null) {
            examTitleLabel.setText("No exam selected");
            examInfoLabel.setText("");
            instructionLabel.setText("Please return to the student dashboard and enter a valid exam code.");
            studentIdField.setDisable(true);
            startExamBtn.setDisable(true);
            return;
        }

        Exam exam = activeExam.getExam();

        examTitleLabel.setText("Exam " + exam.getExamNum());

        examInfoLabel.setText(
                "Course: " + exam.getCourseName()
                        + " | Subject: " + exam.getSubjectID()
                        + " | Duration: " + activeExam.getRealTime() + " minutes"
        );

        instructionLabel.setText(
                "The exam is ready. To start answering, please enter your student ID number."
        );

        identityStatusLabel.setText("");
    }

    @FXML
    void handleStartExam(ActionEvent event) {
        Student loggedInStudent = StudentControl.getInstance().getLoggedInStudent();

        if (loggedInStudent == null) {
            showError("No logged in student was found.");
            return;
        }

        String enteredId = studentIdField.getText();

        if (enteredId == null || enteredId.trim().isEmpty()) {
            identityStatusLabel.getStyleClass().removeAll("text-muted");
            identityStatusLabel.getStyleClass().addAll("text-danger", "text-strong");
            identityStatusLabel.setText("Please enter your student ID number.");
            return;
        }

        enteredId = enteredId.trim();

        String expectedId = String.valueOf(loggedInStudent.getUserID());

        if (expectedId == null || expectedId.trim().isEmpty()) {
            showError("No identity number is configured for this student.");
            return;
        }

        if (!enteredId.equals(expectedId.trim())) {
            identityStatusLabel.getStyleClass().removeAll("text-muted");
            identityStatusLabel.getStyleClass().addAll("text-danger", "text-strong");
            identityStatusLabel.setText("Student ID does not match the logged in student.");
            return;
        }

        try {
            loggedInStudent.setInExam(true);
            loggedInStudent.setActiveExam(activeExam);
            // Client-local event (the server never sends this): closes any open study-bot chat window.
            EventBus.getDefault().post(new Message("EXAM_STARTED", null));
            App.setRoot("takeExamScreen");
        } catch (IOException e) {
            e.printStackTrace();
            showError("Failed to open the exam screen.");
        }
    }

    @FXML
    void handleBackToDashboard(ActionEvent event) {
        try {
            App.setRoot("studentScreen");
        } catch (IOException e) {
            e.printStackTrace();
            showError("Failed to return to student dashboard.");
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
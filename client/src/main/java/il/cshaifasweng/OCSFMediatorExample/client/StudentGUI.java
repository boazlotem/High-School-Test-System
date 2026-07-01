package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.ActiveExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;

public class StudentGUI {

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label studentInfoLabel;

    @FXML
    private TextField examCodeField;

    @FXML
    private Label examCodeStatusLabel;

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
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        Student student = StudentControl.getInstance().getLoggedInStudent();

        if (student != null) {
            welcomeLabel.setText("Exam System - Student Workspace");
            studentInfoLabel.setText("Welcome, " + student.getPersonalName());
            // Safety net: no study bot while taking an exam (the real gate is in BotChatScreenGUI).
            botBtn.setDisable(student.getActiveExam() != null);
        } else {
            welcomeLabel.setText("Exam System - Student Workspace");
            studentInfoLabel.setText("Welcome, Student");
        }

        examCodeStatusLabel.setText("");
    }

    @FXML
    void logout(ActionEvent event) throws IOException {
        Student currentStudent = StudentControl.getInstance().getLoggedInStudent();

        if (currentStudent != null) {
            UserControl.getInstance().logout(currentStudent.getUserID());
            StudentControl.getInstance().setLoggedInStudent(null);
        }

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }

        App.setRoot("login");
    }

    @FXML
    void enterExamCode(ActionEvent event) {
        String activationCode = examCodeField.getText();

        if (activationCode == null || activationCode.trim().isEmpty()) {
            examCodeStatusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
            examCodeStatusLabel.setText("Please enter an exam code.");
            return;
        }

        examCodeStatusLabel.setStyle("-fx-text-fill: #2c3e50; -fx-font-weight: bold;");
        examCodeStatusLabel.setText("Checking exam code...");

        StudentControl.getInstance().checkExamCode(activationCode.trim());
    }

    @FXML
    void handleMyResults(ActionEvent event) throws IOException {
        App.setRoot("studentResults");
    }

    // When the "Learning Bot" button is pressed,
    // unregisters from the EventBus and navigates to the "StudentBotSelectionGUI" screen.
    @FXML
    void openLearningBot(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("studentBotSelection");
    }

    @Subscribe
    public void onStudentServerMessage(Message message) {
        Platform.runLater(() -> {
            String command = message.getCommand();

            if (command.equals("EXAM_CODE_VALID")) {
                ActiveExam activeExam = (ActiveExam) message.getData();
                StudentControl.getInstance().setSelectedActiveExam(activeExam);

                examCodeStatusLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
                examCodeStatusLabel.setText("Exam found. Opening exam screen...");

                try {
                    if (EventBus.getDefault().isRegistered(this)) {
                        EventBus.getDefault().unregister(this);
                    }

                    App.setRoot("studentPreExamIdentityScreen");

                } catch (IOException e) {
                    e.printStackTrace();
                    examCodeStatusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                    examCodeStatusLabel.setText("Failed to open exam screen.");
                }
            }

            else if (command.equals("EXAM_CODE_NOT_FOUND")) {
                examCodeStatusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                examCodeStatusLabel.setText("Invalid exam code or exam is not active.");
            }

            else if (command.equals("STUDENT_NOT_REGISTERED_TO_COURSE")) {
                examCodeStatusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                examCodeStatusLabel.setText("You are not registered to the course of this exam.");
            }

            else if (command.equals("EXAM_ALREADY_SUBMITTED")) {
                Platform.runLater(() -> {
                    examCodeStatusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                    examCodeStatusLabel.setText("You have already submitted this exam and cannot take it again.");
                });
            }

            else if (command.equals("SERVER_ERROR")) {
                examCodeStatusLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                examCodeStatusLabel.setText("Server error. Please try again.");
            }
        });
    }
}
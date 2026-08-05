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
            studentInfoLabel.setText(student.getPersonalName());
            // Safety net: no study bot while taking an exam (the real gate is in BotChatScreenGUI).
            botBtn.setDisable(student.getActiveExam() != null);
        } else {
            studentInfoLabel.setText("Student");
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
            setStatus("Please enter an exam code.", "text-danger");
            return;
        }

        setStatus("Checking exam code...", "text-muted");

        StudentControl.getInstance().checkExamCode(activationCode.trim());
    }

    private void setStatus(String text, String styleClass) {
        examCodeStatusLabel.getStyleClass().removeAll("text-danger", "text-success", "text-muted");
        examCodeStatusLabel.getStyleClass().add(styleClass);
        examCodeStatusLabel.setText(text);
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

                setStatus("Exam found. Opening exam screen...", "text-success");

                try {
                    if (EventBus.getDefault().isRegistered(this)) {
                        EventBus.getDefault().unregister(this);
                    }

                    App.setRoot("studentPreExamIdentityScreen");

                } catch (IOException e) {
                    e.printStackTrace();
                    setStatus("Failed to open exam screen.", "text-danger");
                }
            }

            else if (command.equals("EXAM_CODE_NOT_FOUND")) {
                setStatus("Invalid exam code or exam is not active.", "text-danger");
            }

            else if (command.equals("STUDENT_NOT_REGISTERED_TO_COURSE")) {
                setStatus("You are not registered to the course of this exam.", "text-danger");
            }

            else if (command.equals("EXAM_ALREADY_SUBMITTED")) {
                Platform.runLater(() -> setStatus("You have already submitted this exam and cannot take it again.", "text-danger"));
            }

            else if (command.equals("SERVER_ERROR")) {
                setStatus("Server error. Please try again.", "text-danger");
            }
        });
    }
}
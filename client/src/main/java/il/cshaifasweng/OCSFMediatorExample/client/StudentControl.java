package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.ActiveExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;

import java.io.IOException;

public class StudentControl {

    private static StudentControl instance = null;
    private Student loggedInStudent;
    private ActiveExam selectedActiveExam;

    private StudentControl() {
    }

    public static StudentControl getInstance() {
        if (instance == null) {
            instance = new StudentControl();
        }

        return instance;
    }

    public Student getLoggedInStudent() {
        return loggedInStudent;
    }

    public void setLoggedInStudent(Student loggedInStudent) {
        this.loggedInStudent = loggedInStudent;
    }

    public ActiveExam getSelectedActiveExam() {
        return selectedActiveExam;
    }

    public void setSelectedActiveExam(ActiveExam selectedActiveExam) {
        this.selectedActiveExam = selectedActiveExam;
    }

    public void checkExamCode(String activationCode) {
        if (loggedInStudent == null) {
            System.out.println("No logged in student.");
            return;
        }

        try {
            Object[] data = {
                    loggedInStudent.getUserID(),
                    activationCode
            };

            Message message = new Message("CHECK_EXAM_CODE", data);
            SimpleClient.getClient().sendToServer(message);

            System.out.println("Sent CHECK_EXAM_CODE request for code: " + activationCode);

        } catch (IOException e) {
            System.err.println("Error sending exam code check request: " + e.getMessage());
        }
    }
}
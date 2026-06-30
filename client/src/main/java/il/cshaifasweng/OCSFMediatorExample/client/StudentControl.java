package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.ActiveExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.SolvedExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;

import java.io.IOException;
import java.util.List;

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

    public void submitSolvedExam(List<Integer> answers, int timeUsed) {
        if (loggedInStudent == null) {
            System.out.println("No logged in student.");
            return;
        }

        if (selectedActiveExam == null || selectedActiveExam.getExam() == null) {
            System.out.println("No selected active exam.");
            return;
        }

        try {
            SolvedExam solvedExam = new SolvedExam(
                    selectedActiveExam.getExam(),
                    String.valueOf(loggedInStudent.getUserID()),
                    answers,
                    timeUsed
            );

            Message message = new Message("SUBMIT_SOLVED_EXAM", solvedExam);
            SimpleClient.getClient().sendToServer(message);

            System.out.println("Sent SUBMIT_SOLVED_EXAM request.");

        } catch (IOException e) {
            System.err.println("Error sending solved exam: " + e.getMessage());
        }
    }
    
    public void requestBots() {
        if (loggedInStudent == null) {
            System.err.println("No logged in student found.");
            return;
        }
        try {
            Message message = new Message("GET_BOTS", loggedInStudent.getCourseList());
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending bots request: " + e.getMessage());
        }
    }

    public void requestStudentResults() {
    try {
        if (loggedInStudent == null) {
            System.err.println("No logged in student found.");
            return;
        }

        SimpleClient.getClient().sendToServer(
                new Message("GET_STUDENT_RESULTS", loggedInStudent.getUserID())
        );

    } catch (IOException e) {
        e.printStackTrace();
    }
}
}
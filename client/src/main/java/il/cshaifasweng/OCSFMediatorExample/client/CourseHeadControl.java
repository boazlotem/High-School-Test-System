package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.CourseHead;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;

import java.io.IOException;

public class    CourseHeadControl {

    private static CourseHeadControl instance;

    private CourseHeadControl() {}

    public static CourseHeadControl getInstance() {
        if (instance == null) {
            instance = new CourseHeadControl();
        }
        return instance;
    }

    public void requestPendingExams() {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        try {
            SimpleClient.getClient().sendToServer(new Message("GET_EXAMS_TO_APPROVE", null));
        } catch (IOException e) {
            System.err.println("Error sending pending exams request: " + e.getMessage());
        }
    }

    public void requestApprovedExams() {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        try {
            SimpleClient.getClient().sendToServer(new Message("GET_APPROVED_EXAMS", null));
        } catch (IOException e) {
            System.err.println("Error sending approved exams request: " + e.getMessage());
        }
    }

    public void requestRejectedExams() {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        try {
            SimpleClient.getClient().sendToServer(new Message("GET_REJECTED_EXAMS", null));
        } catch (IOException e) {
            System.err.println("Error sending rejected exams request: " + e.getMessage());
        }
    }

    public void approveExam(String examNum) {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        try {
            SimpleClient.getClient().sendToServer(new Message("APPROVE_EXAM", examNum));
        } catch (IOException e) {
            System.err.println("Error sending approve exam request: " + e.getMessage());
        }
    }

    public void disapproveExam(String examNum, String reason) {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        try {
            SimpleClient.getClient().sendToServer(new Message("DISAPPROVE_EXAM", new Object[]{examNum, reason}));
        } catch (IOException e) {
            System.err.println("Error sending disapprove exam request: " + e.getMessage());
        }
    }
}

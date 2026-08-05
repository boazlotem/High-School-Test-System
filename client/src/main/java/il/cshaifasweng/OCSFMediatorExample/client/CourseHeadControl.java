package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.CourseHead;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;

import java.io.IOException;

// Sends the course head's requests to the server. Every method here only sends; the reply
// comes back through the EventBus to whichever screen is subscribed.
// The server decides which exams this course head may see, by matching their subject
// against each exam - the subject is never sent from here.
public class    CourseHeadControl {

    private static CourseHeadControl instance;

    // Private so the only way to reach this class is through getInstance().
    private CourseHeadControl() {}

    // Returns the one shared instance, creating it on first use.
    public static CourseHeadControl getInstance() {
        if (instance == null) {
            instance = new CourseHeadControl();
        }
        return instance;
    }

    // Asks for the exams waiting for this course head's decision.
    // Sends GET_EXAMS_TO_APPROVE; the reply arrives as EXAMS_PENDING_LIST.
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

    // Asks for the exams this course head has already approved.
    // Sends GET_APPROVED_EXAMS; the reply arrives as APPROVED_EXAMS_LIST.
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

    // Asks for the exams this course head has rejected.
    // Sends GET_REJECTED_EXAMS.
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

    // Approves one exam so its teacher can publish it.
    // Sends APPROVE_EXAM; the reply arrives as EXAM_APPROVE_SUCCESS or EXAM_APPROVE_FAILED.
    // The server also pushes EXAM_STATUS_UPDATED to the teachers of that course.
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

    // Rejects one exam and tells the teacher why. The exam number and the reason travel
    // together as a two-item array, in that order.
    // Sends DISAPPROVE_EXAM; the reply arrives as EXAM_DISAPPROVE_SUCCESS or
    // EXAM_DISAPPROVE_FAILED.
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

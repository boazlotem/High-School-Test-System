package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.ActiveExam;
import il.cshaifasweng.OCSFMediatorExample.entities.ChatRequest;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.SolvedExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;

import java.io.IOException;
import java.util.List;

// Holds the signed-in student and sends all of their requests to the server: entering an
// exam, handing it in, chatting with the study bots and viewing results. Every method here
// only sends; replies come back through the EventBus to whichever screen is subscribed.
// All of them quietly do nothing when nobody is signed in.
public class StudentControl {

    private static StudentControl instance = null;
    private Student loggedInStudent;
    // The exam the student is about to take or is taking now, remembered here so the
    // identity screen and the exam screen can share it.
    private ActiveExam selectedActiveExam;

    // Private so the only way to reach this class is through getInstance().
    private StudentControl() {
    }

    // Returns the one shared instance, creating it on first use.
    public static StudentControl getInstance() {
        if (instance == null) {
            instance = new StudentControl();
        }

        return instance;
    }

    // Returns the signed-in student, or null if nobody is signed in.
    public Student getLoggedInStudent() {
        return loggedInStudent;
    }

    // Records the student who just signed in.
    public void setLoggedInStudent(Student loggedInStudent) {
        this.loggedInStudent = loggedInStudent;
    }

    // Returns the exam the student is about to take, or null if none was chosen.
    public ActiveExam getSelectedActiveExam() {
        return selectedActiveExam;
    }

    // Remembers which exam the student is about to take.
    public void setSelectedActiveExam(ActiveExam selectedActiveExam) {
      this.selectedActiveExam = selectedActiveExam;
    }

    // Checks the code a student typed to enter an exam. The student ID and the code travel
    // together as a two-item array, in that order, so the server can also confirm the
    // student is registered to the course.
    // Sends CHECK_EXAM_CODE.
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

    // Hands in the student's answers for the exam they are taking. The answers are 0-based
    // option indexes lined up by position with the exam's questions, and -1 marks a
    // question left unanswered. Does nothing if no exam was chosen first.
    // Sends SUBMIT_SOLVED_EXAM.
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

    // Sends a message to the server asking for the bots with the "GET_BOTS" command
    // and the students course list (to showcase the student's available bots in the StudentBotSelectionGUI screen).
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

    // Asks the server for the saved conversation with this bot so the chat window
    // can replay it on open (history survives close/reopen and logout).
    public void requestChatHistory(int botID) {
        if (loggedInStudent == null) {
            System.err.println("No logged in student found.");
            return;
        }
        try {
            SimpleClient.getClient().sendToServer(new Message("GET_CHAT_HISTORY", botID));
        } catch (IOException e) {
            System.err.println("Error requesting chat history: " + e.getMessage());
        }
    }

    // Sends one student message to the bot. The server persists the turn,
    // asks Gemini (with prior history), and replies with CHAT_REPLY.
    public void sendChatMessage(ChatRequest request) {
        if (loggedInStudent == null) {
            System.err.println("No logged in student found.");
            return;
        }
        try {
            // This is for a single message, the rest of the history is added in the SimpleServer
            SimpleClient.getClient().sendToServer(new Message("CHAT_MESSAGE", request));
        } catch (IOException e) {
            System.err.println("Error sending chat message: " + e.getMessage());
        }
    }

    // Asks for this student's published exam results.
    // Sends GET_STUDENT_RESULTS.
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
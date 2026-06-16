package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Message; // Assuming you have a Message class
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import org.greenrobot.eventbus.EventBus;

import java.io.IOException;

public class TeacherControl
{
    // Implementing the Singleton pattern to ensure only one instance of the controller exists throughout the program runtime
    private static TeacherControl instance;
    private Teacher loggedInTeacher;

    private TeacherControl()
    {
        // Private constructor
    }

    public static TeacherControl getInstance()
    {
        if (instance == null) {
            instance = new TeacherControl();
        }
        return instance;
    }

    public void setLoggedInTeacher(Teacher teacher) {
        this.loggedInTeacher = teacher;
    }

    public Teacher getLoggedInTeacher() {
        return this.loggedInTeacher;
    }

    // Request the question bank from the server.
    // Triggered by TeacherGUI as soon as the screen loads, to populate the table.
    public void requestQuestionBank() {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant questions
            Message message = new Message("GET_QUESTIONS");
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending question bank request: " + e.getMessage());
        }
    }

    public void requestEditQuestion(Question question)
    {
        try {
            // Optional but recommended: Send a request to the server to "lock" the question for editing
            // so that another teacher cannot edit it simultaneously
            Message message = new Message("LOCK_QUESTION_FOR_EDIT", question.getId());
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error requesting to edit question: " + e.getMessage());
        }
    }
}
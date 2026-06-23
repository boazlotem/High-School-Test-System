package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import java.io.IOException;
import java.util.List;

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
    public void requestQuestionBank(List<Course> courseList)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant questions
            if(courseList==null)
            {
                courseList=loggedInTeacher.getCourseList();
            }
            Message message = new Message("GET_QUESTIONS", courseList);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending question bank request: " + e.getMessage());
        }
    }

    public void requestExamBank(List<Course> courseList)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant exams
            if(courseList==null)
            {
                courseList=loggedInTeacher.getCourseList();
            }
            Message message = new Message("GET_EXAMS", courseList);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending exam bank request: " + e.getMessage());
        }
    }

    public void requestApprovedExamBank(List<Course> courseList)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant questions
            if(courseList==null)
            {
                courseList=loggedInTeacher.getCourseList();
            }
            Message message = new Message("GET_APPROVED_EXAMS", courseList);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending approved exam bank request: " + e.getMessage());
        }
    }

    public void requestCheckedExamBank(List<Course> courseList)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant questions
            if(courseList==null)
            {
                courseList=loggedInTeacher.getCourseList();
            }
            Message message = new Message("GET_CHECKED_EXAMS", courseList);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending checked exam bank request: " + e.getMessage());
        }
    }

    public void requestActiveExamBank(List<Course> courseList)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant questions
            if(courseList==null)
            {
                courseList=loggedInTeacher.getCourseList();
            }
            Message message = new Message("GET_ACTIVE_EXAMS", courseList);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending active exam bank request: " + e.getMessage());
        }
    }

}
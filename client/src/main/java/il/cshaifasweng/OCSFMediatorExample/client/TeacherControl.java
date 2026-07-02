package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.scene.control.Alert;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    public void requestExamBank(List<Course> courseList, Exam.ExamStatus status)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant exams
            if(courseList==null || courseList.isEmpty())
            {
                courseList=loggedInTeacher.getCourseList();
            }
            Object [] arr={courseList, status};

            Message message = new Message("GET_EXAMS", arr);
            SimpleClient.getClient().sendToServer(message);

        } catch (IOException e) {
            System.err.println("Error sending exam bank request: " + e.getMessage());
        }
    }

    public void requestActiveExamBank(List<Course> courseList)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant exams
            if(courseList==null || courseList.isEmpty())
            {
                courseList=loggedInTeacher.getCourseList();
            }

            Message message = new Message("GET_ACTIVE_EXAMS", courseList);
            SimpleClient.getClient().sendToServer(message);

        } catch (IOException e) {
            System.err.println("Error sending active exam bank request: " + e.getMessage());
        }
    }

    public void requestSolvedExamBank(List<Course> courseList)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            // Create a request to the server to fetch all relevant questions
            if(courseList==null || courseList.isEmpty())
            {
                courseList=loggedInTeacher.getCourseList();
            }
            Message message = new Message("GET_SOLVED_EXAMS", courseList);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending checked exam bank request: " + e.getMessage());
        }
    }
    public void saveCheckedExam(CheckedExam checkedExam) throws IOException {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        Message message = new Message("SAVE_CHECKED_EXAM", checkedExam);
        SimpleClient.getClient().sendToServer(message);
    }

    public void requestBots(List<Course> courseList)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            if (courseList == null) {
                courseList = loggedInTeacher.getCourseList();
            }
            Message message = new Message("GET_BOTS", courseList);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending bots request: " + e.getMessage());
        }
    }

    public void createBot(Bot bot)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            Message message = new Message("CREATE_BOT", bot);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending create bot request: " + e.getMessage());
        }
    }

    public void deleteBot(int botID)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            Message message = new Message("DELETE_BOT", botID);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending delete bot request: " + e.getMessage());
        }
    }

    // Activate (active=true) or disable (active=false) a bot. The server persists the change
    // and pushes BOT_LIST_UPDATED so teacher and student tables refresh live.
    public void setBotStatus(int botID, boolean active)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            Message message = new Message("SET_BOT_STATUS", new Object[]{ botID, active });
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending set bot status request: " + e.getMessage());
        }
    }

    // Ask the server for the list of materials attached to a bot (file names only).
    public void requestMaterials(int botID)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            Message message = new Message("GET_MATERIALS", botID);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending get materials request: " + e.getMessage());
        }
    }

    // Upload one file's raw bytes; the server parses it to text and stores it for the bot.
    public void addMaterial(int botID, String fileName, byte[] data)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            Message message = new Message("ADD_MATERIAL", new Object[]{ botID, fileName, data });
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending add material request: " + e.getMessage());
        }
    }

    // Remove one uploaded material by its id.
    public void deleteMaterial(int materialID)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            Message message = new Message("DELETE_MATERIAL", materialID);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending delete material request: " + e.getMessage());
        }
    }

    // Ask the server for the list of questions this bot has been asked (Bot History view).
    public void requestBotHistory(int botID)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            Message message = new Message("GET_BOT_HISTORY", botID);
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending bot history request: " + e.getMessage());
        }
    }

    public void getAutoExamQuestions(String courseID, int numOfQuestions, List<String> topics, List<String> difficultLevel) throws IOException {
        Object [] arr={courseID, numOfQuestions, topics, difficultLevel};
        Message message= new Message("GET_AUTO_EXAM_QUESTIONS", arr);
        SimpleClient.getClient().sendToServer(message);
    }

    public void createAutoExam(Course course, String teacherNotes, String studentNotes, int duration, List<Question> selectedQuestions, List<Integer> assignedPoints) throws IOException {
        Exam newExam = new Exam(
                course.getId(),
                course.getSubject(),
                teacherNotes,
                studentNotes,
                String.valueOf(loggedInTeacher.getUserID()),
                loggedInTeacher.getPersonalName(),
                duration,
                selectedQuestions,
                assignedPoints,
                course.getCourseName()
        );
        SimpleClient.getClient().sendToServer(new Message("SAVE_NEW_EXAM", newExam));
        requestExamBank(null, null);
    }

    public void getAllTopics(String courseID) throws IOException {
        Message message= new Message("GET_TOPICS", courseID);
        SimpleClient.getClient().sendToServer(message);
    }
    public void createManualExam(Course course, int duration, List<Question> questionList, Map<String, String> map, String teacherNotes, String studentNotes) throws IOException {
        List<Question> selectedQuestions = new ArrayList<>();
        List<Integer> assignedPoints = new ArrayList<>();
        int totalSum = 0;

        for (Question q : questionList) {
            String ptsStr = map.get(q.getId());
            if (ptsStr != null && !ptsStr.trim().isEmpty()) {
                try {
                    int pts = Integer.parseInt(ptsStr);
                    if (pts > 0) {
                        selectedQuestions.add(q);
                        assignedPoints.add(pts);
                        totalSum += pts;
                    }
                } catch (NumberFormatException e) {
                    // wrpng format
                }
            }
        }

        if (totalSum != 100) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Validation Error");
            alert.setHeaderText(null);
            alert.setContentText("Total points must equal exactly 100. Current total: " + totalSum);
            alert.showAndWait();
            return;
        }
        Exam newExam = new Exam(
                course.getId(),
                course.getSubject(),
                teacherNotes,
                studentNotes,
                String.valueOf(loggedInTeacher.getUserID()),
                loggedInTeacher.getPersonalName(),
                duration,
                selectedQuestions,
                assignedPoints,
                course.getCourseName()
        );

        SimpleClient.getClient().sendToServer(new Message("SAVE_NEW_EXAM", newExam));
        requestExamBank(null, null);
    }

    public void publishActiveExam(Exam exam, LocalDateTime fullStartDateTime, LocalDateTime fullEndDateTime, String code) {

        try {
            ActiveExam newActiveExam = new ActiveExam((String) exam.getExamNum(), exam, (int)exam.getExamTime(), fullStartDateTime, fullEndDateTime, code);
            SimpleClient.getClient().sendToServer(new Message("PUBLISH_ACTIVE_EXAM", newActiveExam));

        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "An error occurred while trying to publish the exam. Please check your time inputs.");
            alert.show();
        }
    }
}
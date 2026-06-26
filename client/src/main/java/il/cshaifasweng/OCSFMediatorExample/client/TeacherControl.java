package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import il.cshaifasweng.OCSFMediatorExample.server.DataManager;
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
                loggedInTeacher.getPersonalName(),
                duration,
                selectedQuestions,
                assignedPoints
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
                loggedInTeacher.getPersonalName(),
                duration,
                selectedQuestions,
                assignedPoints
        );
        SimpleClient.getClient().sendToServer(new Message("SAVE_NEW_EXAM", newExam));
        requestExamBank(null, null);
    }

    public void publishActiveExam(Exam exam, Map<String, String> startDatesMap,Map<String, String> endDatesMap, Map<String, String> startTimesMap, Map<String, String> endTimesMap, Map<String, String> examCodesMap) {
        String startDate = startDatesMap.get(exam.getExamNum());
        String endDate = endDatesMap.get(exam.getExamNum());
        String startTime = startTimesMap.get(exam.getExamNum());
        String endTime = endTimesMap.get(exam.getExamNum());
        String code = examCodesMap.get(exam.getExamNum());

        if (startDate == null || endDate == null || startTime == null || endTime == null || code == null || code.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Please fill all scheduling fields (Dates, Times, and Code) before publishing.");
            alert.show();
            return;
        }

        try {
            String[] startParts = startTime.split(":");
            String[] endParts = endTime.split(":");

            LocalDateTime fullStartDateTime = LocalDateTime.of(
                    LocalDate.parse(startDate),
                    LocalTime.of(Integer.parseInt(startParts[0]), Integer.parseInt(startParts[1]))
            );

            LocalDateTime fullEndDateTime = LocalDateTime.of(
                    LocalDate.parse(endDate),
                    LocalTime.of(Integer.parseInt(endParts[0]), Integer.parseInt(endParts[1]))
            );
            ActiveExam newActiveExam = new ActiveExam((String) exam.getExamNum(), exam, (int)exam.getExamTime(), fullStartDateTime, fullEndDateTime, code);
            SimpleClient.getClient().sendToServer(new Message("PUBLISH_ACTIVE_EXAM", newActiveExam));

        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "An error occurred while trying to publish the exam. Please check your time inputs.");
            alert.show();
        }
    }
    public CheckedExam checkExam(SolvedExam solvedExam)
    {
        int grade=0;
        List<Question> examQuestions=solvedExam.getExamInstance().getQuestions();
        List<Integer> examQuestionsPoints=solvedExam.getExamInstance().getPoints();
        List<Integer> studentAnswer=solvedExam.getStudentAnswer();
        for(int i=0; i<studentAnswer.size(); i++)
        {
            if(examQuestions.get(i).getCorrectAnswer()==studentAnswer.get(i))
            {
                grade+=examQuestionsPoints.get(i);
            }
        }
        return new CheckedExam(solvedExam, "", grade);
    }
}
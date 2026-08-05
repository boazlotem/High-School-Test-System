package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.scene.control.Alert;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Holds the signed-in teacher and sends all of their requests to the server. Most methods
// only send; replies come back through the EventBus to whichever screen is subscribed.
// Several request methods accept a null course list and fall back to the teacher's own
// courses, so callers who just want "everything I teach" can pass null.
public class TeacherControl
{
    // Implementing the Singleton pattern to ensure only one instance of the controller exists throughout the program runtime
    private static TeacherControl instance;
    private Teacher loggedInTeacher;

    // Private so the only way to reach this class is through getInstance().
    private TeacherControl()
    {
        // Private constructor
    }

    // Returns the one shared instance, creating it on first use.
    public static TeacherControl getInstance()
    {
        if (instance == null) {
            instance = new TeacherControl();
        }
        return instance;
    }

    // Records the teacher who just signed in. Their course list is what later requests
    // fall back to when given null.
    public void setLoggedInTeacher(Teacher teacher) {
        this.loggedInTeacher = teacher;
    }

    // Returns the signed-in teacher, or null if nobody is signed in.
    public Teacher getLoggedInTeacher() {
        return this.loggedInTeacher;
    }

    // Request the question bank from the server.
    // Triggered by TeacherGUI as soon as the screen loads, to populate the table.
    // Pass null to get the questions for every course this teacher teaches.
    // Sends GET_QUESTIONS; the reply arrives as QUESTIONS_LIST.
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

    // Asks for this teacher's exams, optionally narrowed to one status. Pass null or an
    // empty list for all of their courses, and a null status for every status.
    // The course list and status travel together as a two-item array, in that order.
    // Sends GET_EXAMS; the reply arrives as EXAM_LIST.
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

    // Asks for the exams currently open to students. Pass null or an empty list for all of
    // this teacher's courses.
    // Sends GET_ACTIVE_EXAMS.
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

    // Asks for the student submissions waiting to be graded. Pass null or an empty list
    // for all of this teacher's courses.
    // Sends GET_SOLVED_EXAMS.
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
    // Saves a grade and its comments for one submission.
    // Sends SAVE_CHECKED_EXAM. Unlike the request methods above, this lets an IOException
    // reach the caller so the screen can tell the teacher the grade was not saved.
    public void saveCheckedExam(CheckedExam checkedExam) throws IOException {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        Message message = new Message("SAVE_CHECKED_EXAM", checkedExam);
        SimpleClient.getClient().sendToServer(message);
    }

    // Asks for the study bots belonging to the given courses. Pass null for all of this
    // teacher's courses.
    // Sends GET_BOTS.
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

    // Creates a new study bot for one of this teacher's courses.
    // Sends CREATE_BOT.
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

    // Deletes a study bot.
    // Sends DELETE_BOT.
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
    // The bot ID and the new state travel together as a two-item array, in that order.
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
    // The bot ID, file name and bytes travel together as a three-item array, in that
    // order. The file name matters because the server picks its parser from the extension.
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

    // Asks the server to pick questions for an automatically generated exam, matching the
    // given topics and difficulty levels. The four arguments travel together as an array,
    // in the order listed.
    // Sends GET_AUTO_EXAM_QUESTIONS.
    public void getAutoExamQuestions(String courseID, int numOfQuestions, List<String> topics, List<String> difficultLevel) throws IOException {
        Object [] arr={courseID, numOfQuestions, topics, difficultLevel};
        Message message= new Message("GET_AUTO_EXAM_QUESTIONS", arr);
        SimpleClient.getClient().sendToServer(message);
    }

    // Builds an exam from questions the server picked and saves it. The new exam starts as
    // PENDING, so it goes to the course head for review. The exam list is re-requested
    // straight afterwards so the teacher's dashboard shows it.
    // Unlike createManualExam, this trusts the points it is given and does not check that
    // they add up to 100.
    // Sends SAVE_NEW_EXAM.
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

    // Asks for the list of topics used by a course's questions, to fill the topic chooser.
    // Sends GET_TOPICS.
    public void getAllTopics(String courseID) throws IOException {
        Message message= new Message("GET_TOPICS", courseID);
        SimpleClient.getClient().sendToServer(message);
    }
    // Builds an exam from the questions the teacher chose by hand and saves it.
    // The map holds the points the teacher typed, keyed by question ID; a question counts
    // as chosen only when its entry is a number above zero. The points must add up to
    // exactly 100, otherwise nothing is sent and the teacher sees an error.
    // On success the new exam starts as PENDING and goes to the course head for review.
    // Sends SAVE_NEW_EXAM.
    public void createManualExam(Course course, int duration, List<Question> questionList, Map<String, String> map, String teacherNotes, String studentNotes) throws IOException {
        List<Question> selectedQuestions = new ArrayList<>();
        List<Integer> assignedPoints = new ArrayList<>();
        int totalSum = 0;

        // Walk the questions in their displayed order, so selectedQuestions and
        // assignedPoints come out lined up by position, which is what Exam expects.
        for (Question q : questionList) {
            String ptsStr = map.get(q.getId());
            if (ptsStr != null && !ptsStr.trim().isEmpty()) {
                try {
                    int pts = Integer.parseInt(ptsStr);
                    // Zero or negative points mean the question was not really chosen.
                    if (pts > 0) {
                        selectedQuestions.add(q);
                        assignedPoints.add(pts);
                        totalSum += pts;
                    }
                } catch (NumberFormatException e) {
                    // Not a number, so treat the question as not chosen. It is ignored
                    // rather than reported, because the total check below will catch it.
                }
            }
        }

        // The exam is only valid at exactly 100 points, so stop before sending anything.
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

    // Opens an approved exam to students, within the given time window and behind the
    // given access code. The time allowed starts as the exam's own duration and can be
    // extended later. Any failure is shown to the teacher rather than thrown, since this
    // is called straight from a button handler.
    // Sends PUBLISH_ACTIVE_EXAM.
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
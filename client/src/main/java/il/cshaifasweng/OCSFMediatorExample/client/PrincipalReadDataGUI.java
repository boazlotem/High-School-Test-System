package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import java.io.IOException;
import java.util.*;

// The principal's read-only browser over the whole school: questions, exams and results,
// one tab each, with filters on every tab. Nothing here can be edited.
// Filtering happens on the client - each table is backed by a filtered view of a master
// list - so it does not need the server. The chosen tab and filters are remembered in
// static fields, so returning from a view screen puts the principal back where they were.
public class PrincipalReadDataGUI
{
    @FXML private Button backBtn;

    @FXML private TabPane mainTabPane;

    // Which tab to show when this screen is (re)built; remembered so returning from a view screen
    // lands on the tab the user was on (e.g. Exams) instead of resetting to the first tab.
    private static int selectedTabIndex = 0;

    @FXML private TableView<Question> questionsTable;
    @FXML private TableColumn<Question, String> questionIdCol;
    @FXML private TableColumn<Question, String> questionCourseCol;
    @FXML private TableColumn<Question, String> questionTopicCol;
    @FXML private TableColumn<Question, String> questionTextCol;
    @FXML private TableColumn<Question, String> questionDifficultyCol;

    @FXML private ComboBox<String> topicFilter;
    @FXML private ComboBox<String> courseFilter;
    @FXML private ComboBox<String> difficultyFilter;
    @FXML private Button clearFiltersBtn;

    @FXML private ComboBox<String> examCourseFilter;
    @FXML private ComboBox<String> examTeacherFilter;
    @FXML private Button clearExamFiltersBtn;

    @FXML private Button viewQuestionBtn;
    @FXML private Button viewExamBtn;

    @FXML private TableView<Exam> examsTable;
    @FXML private TableColumn<Exam, String> examNumCol;
    @FXML private TableColumn<Exam, String> examCourseCol;
    @FXML private TableColumn<Exam, String> examTeacherCol;
    @FXML private TableColumn<Exam, Integer> examDurationCol;
    @FXML private TableColumn<Exam, String> examStatusCol;

    @FXML private TableView<CheckedExam> resultsTable;
    @FXML private TableColumn<CheckedExam, String> resultExamNumCol;
    @FXML private TableColumn<CheckedExam, String> resultCourseCol;
    @FXML private TableColumn<CheckedExam, String> resultStudentCol;
    @FXML private TableColumn<CheckedExam, String> resultTeacherCol;
    @FXML private TableColumn<CheckedExam, String> resultGradeCol;
    @FXML private TableColumn<CheckedExam, String> resultCommentsCol;
    @FXML private ComboBox<String> resultsCourseFilter;
    @FXML private ComboBox<String> resultsTeacherFilter;
    @FXML private Button clearResultsFiltersBtn;
    @FXML private Button viewResultBtn;


    // courseID -> courseName, populated once the course list arrives from the server.
    private final Map<String, String> courseNames = new HashMap<>();

    // "Show everything" sentinel used as the first entry of every filter combo box.
    private static final String ALL = "All";

    // Remembered filter selections so returning from a view screen keeps the user's filters
    // instead of resetting them all to "All" when the screen is rebuilt.
    private static String savedTopic = ALL;
    private static String savedCourse = ALL;
    private static String savedDifficulty = ALL;
    private static String savedExamCourse = ALL;
    private static String savedExamTeacher = ALL;
    private static String savedResultsCourse = ALL;
    private static String savedResultsTeacher = ALL;

    // One-shot guards: the remembered selections are restored on the first populate where their
    // values actually exist in the combo options (the data arrives in several messages, so the
    // first populate can run before the relevant list is loaded).
    private boolean questionFiltersRestored = false;
    private boolean examFiltersRestored = false;
    private boolean resultsFiltersRestored = false;

    // Master list of every question; the table is backed by a filtered view of this list.
    private final ObservableList<Question> allQuestions = FXCollections.observableArrayList();
    private FilteredList<Question> filteredQuestions;

    // Master list of every exam; the table is backed by a filtered view of this list.
    private final ObservableList<Exam> allExams = FXCollections.observableArrayList();
    private FilteredList<Exam> filteredExams;

    private final ObservableList<CheckedExam> allResults = FXCollections.observableArrayList();
    private FilteredList<CheckedExam> filteredResults;

    // Sets up the read-only tables, wires their columns, registers on the EventBus, and requests the data from the server.
    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        // Restore the tab the user was on (e.g. Exams) when returning from a view screen.
        mainTabPane.getSelectionModel().select(selectedTabIndex);

        // Read-only tables: no editing, no row actions.
        questionsTable.setEditable(false);
        examsTable.setEditable(false);
        resultsTable.setEditable(false);


        questionIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        questionCourseCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(courseNameFor(cellData.getValue().getCourseID())));
        questionTopicCol.setCellValueFactory(new PropertyValueFactory<>("topic"));
        questionTextCol.setCellValueFactory(new PropertyValueFactory<>("questionText"));
        questionDifficultyCol.setCellValueFactory(new PropertyValueFactory<>("difficultyLevel"));

        // Back the questions table with a filtered view; the three combo boxes drive the predicate.
        filteredQuestions = new FilteredList<>(allQuestions, q -> true);
        questionsTable.setItems(filteredQuestions);

        topicFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyQuestionFilter());
        courseFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyQuestionFilter());
        difficultyFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyQuestionFilter());

        examNumCol.setCellValueFactory(new PropertyValueFactory<>("examNum"));
        examCourseCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(courseNameFor(cellData.getValue().getCourseID())));
        examTeacherCol.setCellValueFactory(new PropertyValueFactory<>("teacherName"));
        examDurationCol.setCellValueFactory(new PropertyValueFactory<>("examTime"));
        examStatusCol.setCellValueFactory(cellData -> {
            Exam.ExamStatus status = cellData.getValue().getExamStatus();
            if (status == Exam.ExamStatus.APPROVED) return new SimpleStringProperty("Approved");
            if (status == Exam.ExamStatus.PENDING) return new SimpleStringProperty("Waiting for approval");
            if (status == Exam.ExamStatus.REJECTED) return new SimpleStringProperty("Rejected");
            return new SimpleStringProperty("");
        });

        // Back the exams table with a filtered view; the two combo boxes drive the predicate.
        filteredExams = new FilteredList<>(allExams, e -> true);
        examsTable.setItems(filteredExams);

        examCourseFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyExamFilter());
        examTeacherFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyExamFilter());


        resultExamNumCol.setCellValueFactory(cellData->{
            String examNum = cellData.getValue().getSolvedExam().getExamInstance().getExamNum();
            return new SimpleStringProperty(examNum);
        });
        resultCourseCol.setCellValueFactory(cellData->{
            String courseName = cellData.getValue().getSolvedExam().getExamInstance().getCourseName();
            return new SimpleStringProperty(courseName);
        });
        resultStudentCol.setCellValueFactory(cellData->{
            String studentID = cellData.getValue().getSolvedExam().getStudentID();
            return new SimpleStringProperty(studentID);
        });
        resultTeacherCol.setCellValueFactory(cellData->{
            String teacherName = cellData.getValue().getSolvedExam().getExamInstance().getTeacherName();
            return new SimpleStringProperty(teacherName);
        });
        resultGradeCol.setCellValueFactory(cellData -> {
            Integer grade = cellData.getValue().getGrade();
            String gradeStr = (grade != null) ? grade.toString() : "N/A";
            return new SimpleStringProperty(gradeStr);
        });
        resultCommentsCol.setCellValueFactory(new PropertyValueFactory<>("comments"));

        filteredResults = new FilteredList<>(allResults, e -> true);
        resultsTable.setItems(filteredResults);

        resultsCourseFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyResultsFilter());
        resultsTeacherFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyResultsFilter());


        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else {
            // Course names first so the tables can resolve them as the data arrives.
            PrincipalControl.getInstance().requestAllCourses();
            PrincipalControl.getInstance().requestAllQuestions();
            PrincipalControl.getInstance().requestAllExams();
            PrincipalControl.getInstance().requestAllCheckedExams();
        }
    }

    // Resolves a course ID to its display name, falling back to the raw ID if the name isn't loaded yet.
    // Turns a course ID into its name for display, falling back to the raw ID when the
    // course list has not arrived yet or the ID is unknown.
    private String courseNameFor(String courseId)
    {
        return courseNames.getOrDefault(courseId, courseId);
    }

    // Rebuilds the distinct values shown in the topic/course/difficulty combo boxes from the loaded questions,
    // keeping the current selection if it is still valid.
    // Rebuilds the question tab's three filters from the questions actually loaded, so they
    // only ever offer values that exist in the data.
    private void populateQuestionFilters()
    {
        TreeSet<String> topics = new TreeSet<>();
        TreeSet<String> courses = new TreeSet<>();
        TreeSet<String> difficulties = new TreeSet<>();

        for (Question q : allQuestions) {
            if (q.getTopic() != null) topics.add(q.getTopic());
            if (q.getCourseID() != null) courses.add(courseNameFor(q.getCourseID()));
            if (q.getDifficultyLevel() != null) difficulties.add(q.getDifficultyLevel());
        }

        rebuildFilterOptions(topicFilter, topics);
        rebuildFilterOptions(courseFilter, courses);
        rebuildFilterOptions(difficultyFilter, difficulties);

        restoreQuestionFiltersIfNeeded();
    }

    // Replaces a combo box's options with "All" plus the given values, preserving the current selection when possible.
    // Refills one filter box with "All" followed by the sorted values found in the data,
    // keeping the current selection if it still exists and falling back to "All" if not.
    private void rebuildFilterOptions(ComboBox<String> combo, TreeSet<String> values)
    {
        String previous = combo.getValue();
        ObservableList<String> options = FXCollections.observableArrayList();
        options.add(ALL);
        options.addAll(values);
        combo.setItems(options);
        combo.setValue(options.contains(previous) ? previous : ALL);
    }

    // Restores the remembered question-filter selections once their values are present in the
    // combo options. Runs only once: the data arrives in several messages, so this is retried on
    // each populate until every non-"All" saved value is available, then it stops forcing.
    // Puts back the question filters the principal had before they left this screen.
    // It runs only once, and only when the remembered values are actually available -
    // the data arrives in several messages, so an earlier attempt could find nothing.
    private void restoreQuestionFiltersIfNeeded()
    {
        if (questionFiltersRestored) return;

        boolean allAvailable =
                isFilterValueAvailable(topicFilter, savedTopic)
                && isFilterValueAvailable(courseFilter, savedCourse)
                && isFilterValueAvailable(difficultyFilter, savedDifficulty);

        applyRememberedValue(topicFilter, savedTopic);
        applyRememberedValue(courseFilter, savedCourse);
        applyRememberedValue(difficultyFilter, savedDifficulty);

        if (allAvailable) questionFiltersRestored = true;
    }

    // True if the remembered value is "All" (always available) or present in the combo's options.
    // True when a remembered value can still be chosen in this box. "All" always counts,
    // since every box offers it.
    private boolean isFilterValueAvailable(ComboBox<String> combo, String value)
    {
        return ALL.equals(value) || combo.getItems().contains(value);
    }

    // Sets the combo to the remembered value if it is currently available, otherwise leaves it as-is.
    // Selects a remembered value in a filter box, ignoring anything that is no longer on
    // offer so a stale filter cannot leave the box in an impossible state.
    private void applyRememberedValue(ComboBox<String> combo, String value)
    {
        if (isFilterValueAvailable(combo, value)) combo.setValue(value);
    }

    // Applies the three combo-box selections as a combined predicate on the questions table.
    // Narrows the questions table to rows matching all three filters at once. A filter set
    // to "All" places no restriction. Runs on the client, without asking the server.
    private void applyQuestionFilter()
    {
        if (filteredQuestions == null) return;

        String topic = topicFilter.getValue();
        String course = courseFilter.getValue();
        String difficulty = difficultyFilter.getValue();

        filteredQuestions.setPredicate(q -> {
            if (topic != null && !ALL.equals(topic) && !topic.equals(q.getTopic())) return false;
            if (course != null && !ALL.equals(course) && !course.equals(courseNameFor(q.getCourseID()))) return false;
            if (difficulty != null && !ALL.equals(difficulty) && !difficulty.equals(q.getDifficultyLevel())) return false;
            return true;
        });
    }

    // Resets all three filters back to "All".
    // Resets the question tab's filters to "All", showing every question again.
    @FXML
    void clearFilters(ActionEvent event)
    {
        topicFilter.setValue(ALL);
        courseFilter.setValue(ALL);
        difficultyFilter.setValue(ALL);
    }

    // Rebuilds the distinct values shown in the exam course/teacher combo boxes from the loaded exams,
    // keeping the current selection if it is still valid.
    // Rebuilds the exam tab's course and teacher filters from the exams actually loaded.
    private void populateExamFilters()
    {
        TreeSet<String> courses = new TreeSet<>();
        TreeSet<String> teachers = new TreeSet<>();

        for (Exam e : allExams) {
            if (e.getCourseID() != null) courses.add(courseNameFor(e.getCourseID()));
            if (e.getTeacherName() != null) teachers.add(e.getTeacherName());
        }

        rebuildFilterOptions(examCourseFilter, courses);
        rebuildFilterOptions(examTeacherFilter, teachers);

        restoreExamFiltersIfNeeded();
    }



    // Restores the remembered exam-filter selections once their values are present in the combo
    // options. Like the question version, runs only once after the data has finished loading.
    // Puts back the exam filters the principal had before they left. Runs only once, and
    // only when the remembered values are actually available.
    private void restoreExamFiltersIfNeeded()
    {
        if (examFiltersRestored) return;

        boolean allAvailable =
                isFilterValueAvailable(examCourseFilter, savedExamCourse)
                && isFilterValueAvailable(examTeacherFilter, savedExamTeacher);

        applyRememberedValue(examCourseFilter, savedExamCourse);
        applyRememberedValue(examTeacherFilter, savedExamTeacher);

        if (allAvailable) examFiltersRestored = true;
    }

    // Applies the two combo-box selections as a combined predicate on the exams table.
    // Narrows the exams table to rows matching both filters. A filter set to "All" places
    // no restriction.
    private void applyExamFilter()
    {
        if (filteredExams == null) return;

        String course = examCourseFilter.getValue();
        String teacher = examTeacherFilter.getValue();

        filteredExams.setPredicate(e -> {
            if (course != null && !ALL.equals(course) && !course.equals(courseNameFor(e.getCourseID()))) return false;
            if (teacher != null && !ALL.equals(teacher) && !teacher.equals(e.getTeacherName())) return false;
            return true;
        });
    }

    // Rebuilds the results tab's course and teacher filters from the results loaded.
    private void populateResultsFilters()
    {
        TreeSet<String> courses = new TreeSet<>();
        TreeSet<String> teachers = new TreeSet<>();

        for (CheckedExam ce : allResults) {
            if (ce.getSolvedExam().getExamInstance().getCourseID() != null)
                courses.add(courseNameFor(ce.getSolvedExam().getExamInstance().getCourseID()));
            if (ce.getSolvedExam().getExamInstance().getTeacherName() != null)
                teachers.add(ce.getSolvedExam().getExamInstance().getTeacherName());
        }

        rebuildFilterOptions(resultsCourseFilter, courses);
        rebuildFilterOptions(resultsTeacherFilter, teachers);

        restoreResultsFiltersIfNeeded();
    }



    // Restores the remembered exam-filter selections once their values are present in the combo
    // options. Like the question version, runs only once after the data has finished loading.
    // Puts back the results filters the principal had before they left. Runs only once, and
    // only when the remembered values are actually available.
    private void restoreResultsFiltersIfNeeded()
    {
        if (resultsFiltersRestored)
            return;

        boolean allAvailable =
                isFilterValueAvailable(resultsCourseFilter, savedResultsCourse)
                        && isFilterValueAvailable(resultsTeacherFilter, savedResultsTeacher);

        applyRememberedValue(resultsCourseFilter, savedResultsCourse);
        applyRememberedValue(resultsTeacherFilter, savedResultsTeacher);

        if (allAvailable)
            resultsFiltersRestored = true;
    }

    // Narrows the results table to rows matching both filters. A filter set to "All" places
    // no restriction.
    private void applyResultsFilter()
    {
        if (filteredResults == null)
            return;

        String course = resultsCourseFilter.getValue();
        String teacher = resultsTeacherFilter.getValue();

        filteredResults.setPredicate(checkedExam -> {
            if (course != null && !ALL.equals(course) && !course.equals(courseNameFor(checkedExam.getSolvedExam().getExamInstance().getCourseID())))
                return false;
            if (teacher != null && !ALL.equals(teacher) && !teacher.equals(checkedExam.getSolvedExam().getExamInstance().getTeacherName()))
                return false;

            return true;
        });
    }
    // Resets both results filters back to "All".
    @FXML
    void clearResultsFilters(ActionEvent event)
    {
        resultsCourseFilter.setValue(ALL);
        resultsTeacherFilter.setValue(ALL);
    }

    // Resets both exam filters back to "All".
    @FXML
    void clearExamFilters(ActionEvent event)
    {
        examCourseFilter.setValue(ALL);
        examTeacherFilter.setValue(ALL);
    }

    // Handles server responses: fills the course-name map, populates the questions/exams tables, or shows a server error.
    // ALL_COURSES_LIST - course names, which may arrive after the data that needs them, so
    //   the tables are refreshed and the filters rebuilt when it lands.
    // ALL_QUESTIONS_LIST / ALL_EXAMS_LIST / ALL_CHECKED_EXAMS_LIST - fill one tab each.
    // SERVER_ERROR - shows an error pop-up.
    // UPDATE_PRINCIPAL_SCREEN - pushed when the data changes elsewhere; re-requests all
    //   three sets so the principal is not left looking at stale figures.
    @Subscribe
    public void onServerMessage(Message message) {
        String command = message.getCommand();

        if (command.equals("ALL_COURSES_LIST")) {
            List<Course> courses = (List<Course>) message.getData();
            Platform.runLater(() -> {
                PrincipalControl.getInstance().setCoursesList(courses);
                courseNames.clear();

                for (Course c : courses) {
                    courseNames.put(c.getId(), c.getCourseName());
                }
                // Refresh so already-loaded rows pick up the resolved course names.
                questionsTable.refresh();
                examsTable.refresh();
                // Course names may have arrived after the data, so rebuild the filter options now.
                populateQuestionFilters();
                populateExamFilters();
            });
        }
        else if (command.equals("ALL_QUESTIONS_LIST")) {
            List<Question> questions = (List<Question>) message.getData();
            Platform.runLater(() -> {
                allQuestions.setAll(questions);
                populateQuestionFilters();
            });
        }
        else if (command.equals("ALL_EXAMS_LIST")) {
            List<Exam> exams = (List<Exam>) message.getData();
            Platform.runLater(() -> {
                allExams.setAll(exams);
                populateExamFilters();
            });
        }
        else if (command.equals("ALL_CHECKED_EXAMS_LIST")) {
            List<CheckedExam> checkedExams = (List<CheckedExam>) message.getData();
            Platform.runLater(() -> {
                allResults.setAll(checkedExams);
                populateResultsFilters();
            });
        }
        else if (command.equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Server Error");
                alert.setHeaderText("Server Error");
                alert.setContentText("An error occurred while communicating with the server.");
                alert.showAndWait();
            });
        } else if (command.equals("UPDATE_PRINCIPAL_SCREEN")) {
            Platform.runLater(() -> {
                System.out.println("checkcheck");
                PrincipalControl.getInstance().requestAllExams();
                PrincipalControl.getInstance().requestAllQuestions();
                PrincipalControl.getInstance().requestAllCheckedExams();
            });
        }
    }


    // Opens the read-only question view (with the correct answer marked) for the selected question.
    @FXML
    void viewQuestion(ActionEvent event) throws IOException
    {
        Question selected = questionsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        // Remember the current filters/tab so returning here restores them.
        saveFilterSelections();
        selectedTabIndex = 0;
        ViewQuestionGUI.returnScreen = "principalReadDataScreen";
        ViewQuestionGUI.setCourseName(courseNameFor(selected.getCourseID()));
        App.setRoot("viewQuestionScreen");
        ViewQuestionGUI.getInstance().loadQuestion(selected);
    }

    // Opens the read-only exam view (with the correct answers marked) for the selected exam.
    @FXML
    void viewExam(ActionEvent event) throws IOException
    {
        Exam selected = examsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        // Remember the current filters/tab so returning here restores them.
        saveFilterSelections();
        selectedTabIndex = 1;
        ViewExamGUI.returnScreen = "principalReadDataScreen";
        ViewExamGUI.setSelectedExam(selected);
        // The principal isn't a teacher, so supply the course name from our own resolved map.
        ViewExamGUI.setCourseName(courseNameFor(selected.getCourseID()));
        App.setRoot("viewExam");
    }

    // Opens the marked exam behind the selected result, reusing the screen students see.
    // Remembers the current tab and filters so returning lands back here unchanged.
    // Does nothing when no row is selected.
    @FXML
    void viewCheckedExam(ActionEvent event) throws IOException
    {
        CheckedExam selected = resultsTable.getSelectionModel().getSelectedItem();
        if (selected == null)
            return;

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        // Remember the current filters/tab so returning here restores them.
        saveFilterSelections();
        selectedTabIndex = 2;
        StudentViewResultGUI.returnScreen = "principalReadDataScreen";
        StudentViewResultGUI.setSelectedResult(selected);
        App.setRoot("studentViewResult");
    }

    // Unregisters from the EventBus and navigates back to the principal main screen.
    @FXML
    void back(ActionEvent event) throws IOException
    {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        // Leaving the screen entirely: next entry should start fresh (Questions tab, no filters).
        selectedTabIndex = 0;
        resetFilterSelections();
        App.setRoot("principalMainScreen");
    }

    // Snapshots the current filter selections so they can be restored when the screen is rebuilt.
    private void saveFilterSelections()
    {
        savedTopic = topicFilter.getValue();
        savedCourse = courseFilter.getValue();
        savedDifficulty = difficultyFilter.getValue();
        savedExamCourse = examCourseFilter.getValue();
        savedExamTeacher = examTeacherFilter.getValue();
        savedResultsCourse = resultsCourseFilter.getValue();
        savedResultsTeacher = resultsTeacherFilter.getValue();
    }

    // Clears the remembered filter selections back to "All".
    private static void resetFilterSelections()
    {
        savedTopic = ALL;
        savedCourse = ALL;
        savedDifficulty = ALL;
        savedExamCourse = ALL;
        savedExamTeacher = ALL;
        savedResultsCourse = ALL;
        savedResultsTeacher = ALL;
    }
}
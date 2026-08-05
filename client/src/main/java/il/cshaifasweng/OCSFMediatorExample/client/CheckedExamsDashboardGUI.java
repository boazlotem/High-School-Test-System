package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// Lists the student submissions for a teacher's courses, showing whether each grade has
// been approved yet. From here a teacher reviews one submission at a time, or releases all
// the grades on screen at once.
// The table holds submissions rather than grades, so opening one first asks the server for
// its graded version.
public class CheckedExamsDashboardGUI {

    @FXML
    private Label usernameLabel;

    @FXML
    private TableView<SolvedExam> solvedExamsTable;
    @FXML
    private TableColumn<SolvedExam, String> examNumCol;
    @FXML
    private TableColumn<SolvedExam, String> courseCol;
    @FXML
    private TableColumn<SolvedExam, String> timeCol;
    @FXML
    private TableColumn<SolvedExam, String> gradeStatusCol;
    @FXML
    private ComboBox<Course> courseSelectCombo;
    @FXML
    private Button publishAllBtn;
    @FXML
    private Button viewExamBtn;
    @FXML
    private Button backBtn;


    // Runs when the screen loads: subscribes to the EventBus, sets up the table columns,
    // fills the course filter and asks for this teacher's submissions.
    // Each column reaches through SolvedExam to the exam behind it, so every step is
    // checked for null and falls back to "N/A" rather than failing.
        @FXML
    public void initialize() {
        System.out.println("CheckedExamsDashboardGUI initialized");

        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
            System.out.println("CheckedExamsDashboardGUI registered to EventBus");
        }

        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");

        examNumCol.setCellValueFactory(cellData -> {
            if (cellData.getValue() == null || cellData.getValue().getExamInstance() == null) {
                return new SimpleStringProperty("N/A");
            }

            return new SimpleStringProperty(cellData.getValue().getExamInstance().getExamNum());
        });

        timeCol.setCellValueFactory(cellData -> {
            if (cellData.getValue() == null) {
                return new SimpleStringProperty("N/A");
            }

            return new SimpleStringProperty(String.valueOf(cellData.getValue().getTime()));
        });

        courseCol.setCellValueFactory(cellData -> {
            if (cellData.getValue() == null || cellData.getValue().getExamInstance() == null) {
                return new SimpleStringProperty("N/A");
            }

            // Show the course's name by looking its ID up in the teacher's own courses,
            // falling back to the raw ID when it is not found.
            String examCourseID = cellData.getValue().getExamInstance().getCourseID();

            Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();

            if (teacher != null && teacher.getCourseList() != null) {
                for (Course c : teacher.getCourseList()) {
                    if (c.getId().equals(examCourseID)) {
                        return new SimpleStringProperty(c.getCourseName());
                    }
                }
            }

            return new SimpleStringProperty(examCourseID);
        });

        gradeStatusCol.setCellValueFactory(cellData -> {
        if (cellData.getValue() == null) {
            return new SimpleStringProperty("N/A");
        }

        if (cellData.getValue().isGradeApproved()) {
            return new SimpleStringProperty("Approved");
        }

        return new SimpleStringProperty("Pending Approval");
        });
        gradeStatusCol.setCellFactory(col -> new TableCell<SolvedExam, String>() {
            private final Label pill = new Label();
            {
                pill.getStyleClass().add("status-pill");
            }
            // Redraws this cell when its row changes. Cells are reused as the user scrolls, so every part shown must be set on each call.
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                pill.setText(item);
                pill.getStyleClass().removeAll("status-pill-neutral", "status-pill-solid");
                pill.getStyleClass().add("Approved".equals(item) ? "status-pill-solid" : "status-pill-neutral");
                setGraphic(pill);
            }
        });

        Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();

        if (teacher == null || teacher.getCourseList() == null) {
            System.err.println("Logged in teacher or course list is null");
            return;
        }

        List<Course> courses = teacher.getCourseList();
        setupCourseComboBox(courses);

        TeacherControl.getInstance().requestSolvedExamBank(null);
    }

    // Fills the course filter. The converter makes each entry show its course name, and an
    // empty selection reads "Select course...".
    private void setupCourseComboBox(List<Course> courses) {
        courseSelectCombo.setConverter(new StringConverter<Course>() {
            // Returns the text shown for this entry in the box.
            @Override
            public String toString(Course course) {
                return course == null ? "Select course..." : course.getCourseName();
            }
            // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
            @Override
            public Course fromString(String string) {
                return null;
            }
        });
        courseSelectCombo.getItems().addAll(courses);
    }

    // Re-fetches the submissions narrowed to the chosen course. Filtering happens on the
    // server, not in the table.
    @FXML
    void handleCourseSelection(ActionEvent event) {
        if (courseSelectCombo.getValue() == null)
            return;

        List<Course> selectedCourses = new ArrayList<>();
        if (courseSelectCombo.getValue() != null)
            selectedCourses.add(courseSelectCombo.getValue());

        TeacherControl.getInstance().requestSolvedExamBank(selectedCourses);
    }

    // Handles the server's replies for this screen.
    // SOLVED_EXAM_LIST - the submissions; replaces the table's contents.
    // FOUND_CHECKED_EXAM - the graded version asked for by handleViewExam; opens the
    //   review screen with it.
    // CHECKED_EXAMS_UPDATED - pushed when grading changes elsewhere; reloads the table.
    // PUBLISH_ALL_SUCCESS - grades released; reloads so the statuses update.
    // PUBLISH_ALL_FAILED / SERVER_ERROR - shows an error pop-up.
    @Subscribe
    public void onSolvedExamReceived(Message message) {
        System.out.println("CheckedExamsDashboardGUI received command: " + message.getCommand());

        if (message.getCommand().equals("SOLVED_EXAM_LIST")) {
            List<SolvedExam> solvedExams = (List<SolvedExam>) message.getData();

            System.out.println("Solved exams received in client: " + solvedExams.size());

            Platform.runLater(() -> {
                solvedExamsTable.getItems().clear();
                solvedExamsTable.getItems().addAll(solvedExams);
                solvedExamsTable.refresh();

                System.out.println("Table items after update: " + solvedExamsTable.getItems().size());
            });
        }

        else if (message.getCommand().equals("FOUND_CHECKED_EXAM")) {
            CheckedExam checkedExam = (CheckedExam) message.getData();

            Platform.runLater(() -> {
                try {
                    ViewCheckedExamGUI.setSelectedExam(checkedExam);

                    if (EventBus.getDefault().isRegistered(this)) {
                        EventBus.getDefault().unregister(this);
                    }

                    App.setRoot("viewCheckedExam");

                } catch (IOException e) {
                    e.printStackTrace();

                    Alert alert = new Alert(Alert.AlertType.ERROR, "Failed to open checked exam screen.");
                    alert.setTitle("Navigation Error");
                    alert.showAndWait();
                }
            });
        }

        else if (message.getCommand().equals("CHECKED_EXAMS_UPDATED")) {
            Platform.runLater(() -> {
                System.out.println("Checked exams updated. Reloading checked exams dashboard...");
                reloadSolvedExamsTable();
            });
        }

        else if (message.getCommand().equals("PUBLISH_ALL_SUCCESS")) {
            Platform.runLater(() -> {
                System.out.println("Grades published successfully. Reloading checked exams dashboard...");
                reloadSolvedExamsTable();
            });
        }

        else if (message.getCommand().equals("PUBLISH_ALL_FAILED")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Publish Failed");
                alert.setHeaderText(null);
                alert.setContentText("Failed to publish grades.");
                alert.showAndWait();
            });
        }

        else if (message.getCommand().equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR, "An error occurred while communicating with the server.");
                alert.setTitle("Server Error");
                alert.showAndWait();
            });
        }
    }

    // Re-fetches the submissions while keeping whatever course filter is on screen, so a
    // refresh does not silently widen the teacher's view.
    private void reloadSolvedExamsTable() {
        Course selectedCourse = courseSelectCombo.getValue();

        if (selectedCourse != null) {
            List<Course> selectedCourses = new ArrayList<>();
            selectedCourses.add(selectedCourse);
            TeacherControl.getInstance().requestSolvedExamBank(selectedCourses);
        } else {
            TeacherControl.getInstance().requestSolvedExamBank(null);
        }
    }

    // Opens the selected submission for review. The table holds submissions, not grades,
    // so this asks the server for the graded version first; the screen is then opened by
    // the FOUND_CHECKED_EXAM handler above.
    // Shows a warning when no row is selected.
    // Sends FIND_CHECKED_EXAM.
    @FXML
    void handleViewExam(ActionEvent event) throws IOException {
        SolvedExam selected = solvedExamsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Please select an exam first.");
            alert.setTitle("No Exam Selected");
            alert.showAndWait();
            return;
        }

        SimpleClient.getClient().sendToServer(new Message("FIND_CHECKED_EXAM", selected));
    }
    // Returns to the teacher's home screen, leaving the EventBus first so this screen stops
    // receiving pushed updates once it is gone.
    private void returnToDashboard()
    {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("teacherMainScreen");
        }
        catch (IOException e)
        {
            System.err.println("Failed to load teacher dashboard: " + e.getMessage());
        }
    }

    // Handles the Back button and returns to the teacher's home screen.
    @FXML
    void handleBack(ActionEvent event) throws IOException
    {
        returnToDashboard();
    }

    // Opens the exam dashboard.
    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("examDashBoard");
    }

    // Opens the screen for creating a new exam.
    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("createExamChoice");
    }

    // Opens the question bank.
    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("questionDashBoard");
    }

    // Opens the study bot management screen.
    @FXML
    void handleCreateBot(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("botCreationScreen");
    }

    // Signs the teacher out and returns to the login screen.
    @FXML
    void logout(ActionEvent event) throws IOException {
        User currentUser = UserControl.getInstance().getLoggedInUser();
        if (currentUser != null) {
            UserControl.getInstance().logout(currentUser.getUserID());
            TeacherControl.getInstance().setLoggedInTeacher(null);
        }
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("login");
    }


    // Clears the course filter and reloads every submission this teacher can see.
    @FXML void clearFilters(ActionEvent event)
    {
        courseSelectCombo.setValue(null);
        TeacherControl.getInstance().requestSolvedExamBank(null);
    }

    // Releases the grades for every submission currently in the table, making them visible
    // to those students. Note this covers what the filter is showing, not necessarily
    // every submission the teacher has.
    // Sends PUBLISH_ALL_GRADES.
    @FXML
    void handlePublishAllGrades(ActionEvent event) {
        List<SolvedExam> solvedExams = new ArrayList<>(solvedExamsTable.getItems());
        try {
            SimpleClient.getClient().sendToServer(new Message("PUBLISH_ALL_GRADES", solvedExams));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
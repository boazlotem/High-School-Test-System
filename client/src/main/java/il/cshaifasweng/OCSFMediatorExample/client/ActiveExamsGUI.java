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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Lists the exams currently open to students and lets a teacher grant extra time on one.
// The extension is broadcast to everyone, so a student sitting that exam sees their clock
// grow while they work.
public class ActiveExamsGUI {

    @FXML private TableView<ActiveExam> activeExamsTable;
    @FXML private TableColumn<ActiveExam, String> examNumCol;
    @FXML private TableColumn<ActiveExam, String> courseCol;
    @FXML private TableColumn<ActiveExam, String> startTimeCol;
    @FXML private TableColumn<ActiveExam, String> endTimeCol;
    @FXML private TableColumn<ActiveExam, String> realTimeCol;
    @FXML private ComboBox<Course> courseSelectCombo;

    @FXML private TextField minutesToAddField;

    // Runs when the screen loads: subscribes to the EventBus, sets up the table columns,
    // fills the course filter and asks for every active exam this teacher can see.
    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        examNumCol.setCellValueFactory(new PropertyValueFactory<>("examNumber"));
        startTimeCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStartDateTime().toString()));
        endTimeCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEndDateTime().toString()));
        realTimeCol.setCellValueFactory(new PropertyValueFactory<>("realTime"));
        // Show the course's name by looking its ID up in the teacher's own courses,
        // falling back to the raw ID when it is not found.
        courseCol.setCellValueFactory(cellData -> {

            if (cellData.getValue() == null || cellData.getValue().getExam() == null) {
                System.err.println("ActiveExam or its Exam object is NULL!");
                return new SimpleStringProperty("N/A");
            }
            String examCourseID = cellData.getValue().getExam().getCourseID();
            Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();
            if (teacher != null && teacher.getCourseList() != null) {
                for (Course c : teacher.getCourseList()) {
                    if (c.getId().equals(examCourseID)) return new SimpleStringProperty(c.getCourseName());
                }
            }
            return new SimpleStringProperty(examCourseID);
        });

        List<Course> courses=TeacherControl.getInstance().getLoggedInTeacher().getCourseList();
        setupCourseComboBox(courses);
        TeacherControl.getInstance().requestActiveExamBank(null);

    }
    // Fills the course filter. The converter makes each entry show its course name instead
    // of the object's default text, and an empty selection reads "Choose a course...".
    private void setupCourseComboBox(List<Course> courses) {
        courseSelectCombo.setConverter(new StringConverter<Course>() {
            // Returns the text shown for this entry in the box.
            @Override
            public String toString(Course course) {
                return course == null ? "Choose a course..." : course.getCourseName();
            }
            // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
            @Override
            public Course fromString(String string) { return null; }
        });
        courseSelectCombo.getItems().addAll(courses);
    }

    // Re-fetches the list narrowed to the chosen course. Filtering happens on the server,
    // not in the table.
    @FXML
    void handleCourseSelection(ActionEvent event) {
        if (courseSelectCombo.getValue() == null)
            return;

        List<Course> selectedCourses = new ArrayList<>();
        if(courseSelectCombo.getValue() != null)
            selectedCourses.add(courseSelectCombo.getValue());

        TeacherControl.getInstance().requestActiveExamBank(selectedCourses);
    }

    // Handles the server's replies for this screen.
    // ACTIVE_EXAM_LIST - the active exams; replaces the table's contents.
    // ACTIVE_EXAM_TIME_CHANGE_FAIL - the extension could not be saved.
    // TIME_EXTENDED - the extension worked; confirms it and reloads so the table shows the
    //   new time. This is broadcast to everyone, which is also how students hear about it.
    // SERVER_ERROR - reports the problem and returns to the dashboard.
    @Subscribe
    public void onActiveExamReceived(Message message)
    {
        System.out.println("Received message command: " + message.getCommand());
        if (message.getCommand().equals("ACTIVE_EXAM_LIST")) {
            List<ActiveExam> activeExams = (List<ActiveExam>) message.getData();
            Platform.runLater(() -> {
                activeExamsTable.getItems().clear();
                activeExamsTable.getItems().addAll(activeExams);
            });
        }

        else if(message.getCommand().equals("ACTIVE_EXAM_TIME_CHANGE_FAIL"))
        {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("change failed");
            alert.setHeaderText("failed to change exam time");
            alert.setContentText("failed to change exam time");
            alert.showAndWait();
        }
        else if(message.getCommand().equals("TIME_EXTENDED"))
        {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.INFORMATION, "Exam time has been changed");
                alert.setTitle("Time changed");
                alert.setHeaderText(null);
                alert.setContentText("Exam time has been changed");
                alert.showAndWait();

                List<Course> selectedCourses = null;
                if (courseSelectCombo.getValue() != null) {
                    selectedCourses = new ArrayList<>();
                    selectedCourses.add(courseSelectCombo.getValue());
                }
                TeacherControl.getInstance().requestActiveExamBank(selectedCourses);
            });
        }
        else if (message.getCommand().equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR, "An error occurred while communicating with the server.");
                alert.setTitle("Server Error");
                alert.showAndWait();
                returnToDashboard();
            });
        }
    }

    // Grants extra minutes on the selected exam. Does nothing when no row is selected, and
    // refuses an exam whose window has already closed - reloading the list in that case,
    // since what is on screen is out of date.
    // The exam and the extra minutes travel together as a two-item array, in that order.
    // Sends UPDATE_ACTIVE_EXAM_TIME.
    @FXML
    void handleUpdateActiveExam(ActionEvent event) throws IOException {
        ActiveExam selected = activeExamsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        if(selected.getEndDateTime().isBefore(LocalDateTime.now())) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Cannot update an exam that has already ended.");
            alert.setTitle("Update Error");
            alert.showAndWait();
            TeacherControl.getInstance().requestActiveExamBank(null);
            return;
        }
        // setRealTime adds to the time rather than replacing it, so this passes the extra
        // minutes, not a new total.
        int minutesToAdd = Integer.parseInt(minutesToAddField.getText());
        selected.setRealTime(minutesToAdd);
        Object [] extensionData={selected, minutesToAdd};
        SimpleClient.getClient().sendToServer(new Message("UPDATE_ACTIVE_EXAM_TIME", extensionData));
    }
    // Returns to the exam dashboard, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
    private void returnToDashboard()
    {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("examDashBoard");
        }
        catch (IOException e)
        {
            System.err.println("Failed to load teacher dashboard: " + e.getMessage());
        }
    }

    // Handles the Back button and returns to the exam dashboard.
    @FXML
    void handleBack(ActionEvent event) throws IOException
    {
        returnToDashboard();
    }


    // Clears the course filter and reloads every active exam this teacher can see.
    @FXML void clearFilters(ActionEvent event)
    {
        courseSelectCombo.setValue(null);
        TeacherControl.getInstance().requestActiveExamBank(null);
    }
}
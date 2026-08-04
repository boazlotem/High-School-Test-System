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

public class ActiveExamsGUI {

    @FXML private TableView<ActiveExam> activeExamsTable;
    @FXML private TableColumn<ActiveExam, String> examNumCol;
    @FXML private TableColumn<ActiveExam, String> courseCol;
    @FXML private TableColumn<ActiveExam, String> startTimeCol;
    @FXML private TableColumn<ActiveExam, String> endTimeCol;
    @FXML private TableColumn<ActiveExam, String> realTimeCol;
    @FXML private ComboBox<Course> courseSelectCombo;

    @FXML private TextField minutesToAddField;

    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        examNumCol.setCellValueFactory(new PropertyValueFactory<>("examNumber"));
        startTimeCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStartDateTime().toString()));
        endTimeCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEndDateTime().toString()));
        realTimeCol.setCellValueFactory(new PropertyValueFactory<>("realTime"));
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
    private void setupCourseComboBox(List<Course> courses) {
        courseSelectCombo.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                return course == null ? "Choose a course..." : course.getCourseName();
            }
            @Override
            public Course fromString(String string) { return null; }
        });
        courseSelectCombo.getItems().addAll(courses);
    }

    @FXML
    void handleCourseSelection(ActionEvent event) {
        if (courseSelectCombo.getValue() == null)
            return;

        List<Course> selectedCourses = new ArrayList<>();
        if(courseSelectCombo.getValue() != null)
            selectedCourses.add(courseSelectCombo.getValue());

        TeacherControl.getInstance().requestActiveExamBank(selectedCourses);
    }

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
        int minutesToAdd = Integer.parseInt(minutesToAddField.getText());
        selected.setRealTime(minutesToAdd);
        Object [] extensionData={selected, minutesToAdd};
        SimpleClient.getClient().sendToServer(new Message("UPDATE_ACTIVE_EXAM_TIME", extensionData));
    }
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

    @FXML
    void handleBack(ActionEvent event) throws IOException
    {
        returnToDashboard();
    }


    @FXML void clearFilters(ActionEvent event)
    {
        courseSelectCombo.setValue(null);
        TeacherControl.getInstance().requestActiveExamBank(null);
    }
}
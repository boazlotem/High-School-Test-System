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

public class CheckedExamsDashboardGUI {

    @FXML
    private TableView<SolvedExam> solvedExamsTable;
    @FXML
    private TableColumn<SolvedExam, String> examNumCol;
    @FXML
    private TableColumn<SolvedExam, String> courseCol;
    @FXML
    private TableColumn<SolvedExam, String> timeCol;
    @FXML
    private ComboBox<Course> courseSelectCombo;
    @FXML
    private Button publishAllBtn;
    @FXML
    private Button viewExamBtn;
    @FXML
    private Button backBtn;


    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        examNumCol.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getExamInstance().getExamNum()));
        timeCol.setCellValueFactory(new PropertyValueFactory<>("time"));
        courseCol.setCellValueFactory(cellData -> {

            if (cellData.getValue() == null || cellData.getValue().getExamInstance() == null) {
                System.err.println("ActiveExam or its Exam object is NULL!");
                return new SimpleStringProperty("N/A");
            }
            String examCourseID = cellData.getValue().getExamInstance().getCourseID();
            Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();
            if (teacher != null && teacher.getCourseList() != null) {
                for (Course c : teacher.getCourseList()) {
                    if (c.getId().equals(examCourseID)) return new SimpleStringProperty(c.getCourseName());
                }
            }
            return new SimpleStringProperty(examCourseID);
        });

        List<Course> courses = TeacherControl.getInstance().getLoggedInTeacher().getCourseList();
        setupCourseComboBox(courses);
        TeacherControl.getInstance().requestSolvedExamBank(null);
    }

    private void setupCourseComboBox(List<Course> courses) {
        courseSelectCombo.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                return course == null ? "Select course..." : course.getCourseName();
            }

            @Override
            public Course fromString(String string) {
                return null;
            }
        });
        courseSelectCombo.getItems().addAll(courses);
    }

    @FXML
    void handleCourseSelection(ActionEvent event) {
        if (courseSelectCombo.getValue() == null)
            return;

        List<Course> selectedCourses = new ArrayList<>();
        if (courseSelectCombo.getValue() != null)
            selectedCourses.add(courseSelectCombo.getValue());

        TeacherControl.getInstance().requestSolvedExamBank(selectedCourses);
    }

    @Subscribe
    public void onSolvedExamReceived(Message message) {
        if (message.getCommand().equals("SOLVED_EXAM_LIST")) {
            List<SolvedExam> solvedExams = (List<SolvedExam>) message.getData();
            Platform.runLater(() -> {
                solvedExamsTable.getItems().clear();
                solvedExamsTable.getItems().addAll(solvedExams);
            });
        }
        if (message.getCommand().equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR, "An error occurred while communicating with the server.");
                alert.setTitle("Server Error");
                alert.showAndWait();
                returnToDashboard();
            });
        }
    }

    @FXML
    void handleViewExam(ActionEvent event) throws IOException {
        SolvedExam selected = solvedExamsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        CheckedExam checkedExam=TeacherControl.getInstance().checkExam(selected);
        ViewCheckedExamGUI.setSelectedExam(checkedExam);
        App.setRoot("viewCheckedExam");
        SimpleClient.getClient().sendToServer(new Message("FIND_CHECKED_EXAM", selected));
    }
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

    @FXML
    void handleBack(ActionEvent event) throws IOException
    {
        returnToDashboard();
    }


    @FXML void clearFilters(ActionEvent event)
    {
        courseSelectCombo.setValue(null);
        TeacherControl.getInstance().requestSolvedExamBank(null);
    }

    @FXML
    void handlePublishAllGrades(ActionEvent event) {
        List<SolvedExam> solvedExams = new ArrayList<>(solvedExamsTable.getItems());
        try {
            SimpleClient.getClient().sendToServer(new Message("PUBLISH_ALL_GRADES", solvedExams));
            TeacherControl.getInstance().requestSolvedExamBank(null);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
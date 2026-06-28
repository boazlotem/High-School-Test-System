package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ExamDashboardGUI {

    @FXML
    private Button logoutBtn;

    @FXML
    private Button viewSpecificBtn;

    @FXML
    private Button clearFilterBtn;

    @FXML
    private Button publishBtn;

    @FXML
    private ComboBox<Course> courseFilterCombo;

    @FXML
    private ComboBox<Exam.ExamStatus> statusFilterCombo;

    @FXML
    private TableView<Exam> examsTable;

    @FXML
    private TableColumn<Exam, String> examIdCol;

    @FXML
    private TableColumn<Exam, String> courseCol;

    @FXML
    private TableColumn<Exam, Integer> durationCol;

    @FXML
    private TableColumn<Exam, String> statusCol;

    @FXML
    private HBox approvedExamActions;

    @FXML
    private TextField startTimeField;

    @FXML
    private TextField endTimeField;

    @FXML
    private TextField examCodeField;

    @FXML
    private Button publishExamExecutionBtn;

    @FXML
    private MenuButton newExamButton;

    private static ExamDashboardGUI instance;

    @FXML
    public void initialize()
    {
        instance=this;
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        examIdCol.setCellValueFactory(new PropertyValueFactory<>("examID"));
        courseCol.setCellValueFactory(cellData -> {
            String examCourseID = cellData.getValue().getCourseID();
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
        durationCol.setCellValueFactory(new PropertyValueFactory<>("examTime"));
        statusCol.setCellValueFactory(cellData-> {
            Exam.ExamStatus status=cellData.getValue().getExamStatus();
            if(status== Exam.ExamStatus.APPROVED)
                return new SimpleStringProperty("Approved");
            else if(status== Exam.ExamStatus.PENDING)
                return new SimpleStringProperty("Waiting for approval");
            else
                return new SimpleStringProperty("Rejected");
        });
        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else
        {
            TeacherControl.getInstance().requestExamBank(null, null);
        }
        statusFilterCombo.getItems().addAll(Exam.ExamStatus.PENDING, Exam.ExamStatus.APPROVED, Exam.ExamStatus.REJECTED);
        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null)
            setCourseFilterComboBox(loggedInTeacher);

    }

    public static ExamDashboardGUI getInstance()
    {
        return instance;
    }

    public void setCourseFilterComboBox(Teacher teacher)
    {
        List<Course> courseList=teacher.getCourseList();
        courseFilterCombo.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                if(course==null)
                    return "Select Course...";
                return course.getCourseName();
            }

            @Override
            public Course fromString(String s) {
                return null;
            }
        });
        courseFilterCombo.getItems().clear();
        courseFilterCombo.getItems().addAll(courseList);
    }

    @FXML
    void handleFilterChange(ActionEvent event) {
        if (courseFilterCombo.getValue() == null && statusFilterCombo.getValue()==null)
        {
            return;
        }
        List<Course> selectedCourses = new ArrayList<>();
        if(courseFilterCombo.getValue()!=null)
        {
            selectedCourses.add(courseFilterCombo.getValue());
        }
        Exam.ExamStatus status=statusFilterCombo.getValue();
        TeacherControl.getInstance().requestExamBank(selectedCourses, status);
    }
    @FXML
    public void setOnMouseClicked(EventHandler onMouseClicked)
    {
        Exam selectedExam=examsTable.getSelectionModel().getSelectedItem();
        if(selectedExam.getExamStatus()== Exam.ExamStatus.APPROVED)
        {
            approvedExamActions.setVisible(true);
        }
    }


    @FXML
    void clearFilters(ActionEvent event) {
        courseFilterCombo.setValue(null);
        statusFilterCombo.setValue(null);
        TeacherControl.getInstance().requestExamBank(null, null);
    }

    @Subscribe
    public void onExamListChanged(Message message) {
        String cmd = message.getCommand();
        if (cmd.equals("EXAM_STATUS_UPDATED") || cmd.equals("NEW_EXAM_IN_COURSE")) {
            Platform.runLater(() -> {
                List<Course> selectedCourses = null;
                if (courseFilterCombo.getValue() != null) {
                    selectedCourses = new ArrayList<>();
                    selectedCourses.add(courseFilterCombo.getValue());
                }
                Exam.ExamStatus status = statusFilterCombo.getValue();
                TeacherControl.getInstance().requestExamBank(selectedCourses, status);
            });
        }
    }

    @Subscribe
    public void onExamBankReceived(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("EXAM_LIST")) {
            List<Exam> exams = (List<Exam>) message.getData();
            Platform.runLater(() -> {
                examsTable.getItems().clear();
                examsTable.getItems().addAll(exams);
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
        }
    }


    @FXML
    void logout(ActionEvent event) throws IOException {
        Teacher currentTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (currentTeacher != null) {
            // call the logout method in UserControl to update the database
            UserControl.getInstance().logout(currentTeacher.getUserID());
            TeacherControl.getInstance().setLoggedInTeacher(null);
        }

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }

    @FXML
    void handleManualCreate(ActionEvent event) {
        try {
            App.setRoot("createManualExam");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void handleAutoCreate(ActionEvent event) {
        try {
            App.setRoot("createAutoExam");
        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    @FXML
    void handleViewExam(ActionEvent event)
    {
        Exam exam=examsTable.getSelectionModel().getSelectedItem();
        if(exam==null)
            return;
        try {
            ViewExamGUI.setSelectedExam(exam);
            App.setRoot("viewExam");
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }


    @FXML
    void handlePublishExamExecution(ActionEvent event)
    {

    }
}

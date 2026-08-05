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

    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("examDashBoard");
    }

    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("createExamChoice");
    }

    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("questionDashBoard");
    }

    @FXML
    void handleCreateBot(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this);
        App.setRoot("botCreationScreen");
    }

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
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
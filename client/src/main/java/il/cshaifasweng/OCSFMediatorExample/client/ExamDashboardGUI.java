package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExamDashboardGUI {

    @FXML
    private Button logoutBtn;

    @FXML
    private Button viewSpecificBtn;

    @FXML
    private Button clearFilterBtn;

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
    private MenuButton newExamButton;


    @FXML
    private TableColumn<Exam, String> startTimeCol;

    @FXML
    private TableColumn<Exam, String> endTimeCol;

    @FXML
    private TableColumn<Exam, String> examCodeCol;

    @FXML
    private TableColumn<Exam, Void> publishCol;
    @FXML
    private TableColumn<Exam, String> dateCol;

    private Map<String, String> datesMap = new HashMap<>();

    private Map<String, String> startTimesMap = new HashMap<>();
    private Map<String, String> endTimesMap = new HashMap<>();
    private Map<String, String> examCodesMap = new HashMap<>();

    private static ExamDashboardGUI instance;

    @FXML
    public void initialize() {
        instance = this;
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        examsTable.setEditable(true);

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

        statusCol.setCellValueFactory(cellData -> {
            Exam.ExamStatus status = cellData.getValue().getExamStatus();
            if (status == Exam.ExamStatus.APPROVED)
                return new SimpleStringProperty("Approved");
            else if (status == Exam.ExamStatus.PENDING)
                return new SimpleStringProperty("Waiting for approval");
            else
                return new SimpleStringProperty("Rejected");
        });


        startTimeCol.setCellValueFactory(cellData -> new SimpleStringProperty(startTimesMap.getOrDefault(cellData.getValue().getExamNum(), "")));
        startTimeCol.setCellFactory(TextFieldTableCell.forTableColumn());
        startTimeCol.setOnEditCommit(event -> startTimesMap.put(event.getRowValue().getExamNum(), event.getNewValue()));

        endTimeCol.setCellValueFactory(cellData -> new SimpleStringProperty(endTimesMap.getOrDefault(cellData.getValue().getExamNum(), "")));
        endTimeCol.setCellFactory(TextFieldTableCell.forTableColumn());
        endTimeCol.setOnEditCommit(event -> endTimesMap.put(event.getRowValue().getExamNum(), event.getNewValue()));

        examCodeCol.setCellValueFactory(cellData -> new SimpleStringProperty(examCodesMap.getOrDefault(cellData.getValue().getExamNum(), "")));
        examCodeCol.setCellFactory(TextFieldTableCell.forTableColumn());
        examCodeCol.setOnEditCommit(event -> examCodesMap.put(event.getRowValue().getExamNum(), event.getNewValue()));

        dateCol.setCellFactory(param -> new TableCell<Exam, String>() {
            private final DatePicker datePicker = new DatePicker();

            {
                // מותח את לוח השנה על כל התא
                datePicker.setMaxWidth(Double.MAX_VALUE);

                // כשהמורה בוחרת תאריך - נשמור אותו במפה שלנו
                datePicker.setOnAction(event -> {
                    Exam exam = getTableView().getItems().get(getIndex());
                    if (datePicker.getValue() != null) {
                        datesMap.put(exam.getExamNum(), datePicker.getValue().toString());
                    }
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Exam currentExam = getTableView().getItems().get(getIndex());
                    setStyle("-fx-padding: 0;"); // מסיר שוליים

                    // טעינת תאריך קיים אם המורה כבר בחרה משהו קודם לכן
                    String savedDate = datesMap.get(currentExam.getExamNum());
                    if (savedDate != null && !savedDate.isEmpty()) {
                        datePicker.setValue(LocalDate.parse(savedDate));
                    } else {
                        datePicker.setValue(null);
                    }

                    // נעילת בחירת התאריך אם המבחן לא מאושר
                    if (currentExam.getExamStatus() != Exam.ExamStatus.APPROVED) {
                        datePicker.setDisable(true);
                    } else {
                        datePicker.setDisable(false);
                    }

                    setGraphic(datePicker);
                }
            }
        });

        publishCol.setCellFactory(param -> new TableCell<Exam, Void>() {
            private final Button btn = new Button("Publish");

            {
                btn.setMaxWidth(Double.MAX_VALUE);
                btn.setMaxHeight(Double.MAX_VALUE);
                btn.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-background-radius: 0;");
                btn.setOnAction(event -> {
                    Exam exam = getTableView().getItems().get(getIndex());

                    // משיכת כל הנתונים, כולל התאריך!
                    String date = datesMap.get(exam.getExamNum());
                    String start = startTimesMap.get(exam.getExamNum());
                    String end = endTimesMap.get(exam.getExamNum());
                    String code = examCodesMap.get(exam.getExamNum());

                    if (date == null || date.isEmpty() || start == null || start.isEmpty() ||
                            end == null || end.isEmpty() || code == null || code.isEmpty()) {

                        Alert alert = new Alert(Alert.AlertType.WARNING, "Please fill in Date, Start Time, End Time, and Exam Code before publishing.");
                        alert.show();
                        return;
                    }

                    // פה אתה שולח לשרת את כל החבילה
                    System.out.println("Ready to Publish! Exam: " + exam.getExamNum() +
                            ", Date: " + date + ", Start: " + start +
                            ", End: " + end + ", Code: " + code);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Exam currentExam = getTableView().getItems().get(getIndex());
                    if (currentExam.getExamStatus() != Exam.ExamStatus.APPROVED) {
                        btn.setDisable(true);
                        btn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-font-weight: bold;"); // צבע אפור כבוי
                    } else {
                        btn.setDisable(false);
                        btn.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand;"); // צבע כחול רגיל
                    }
                    setGraphic(btn);
                }
            }
        });

        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else {
            TeacherControl.getInstance().requestExamBank(null, null);
        }

        statusFilterCombo.getItems().addAll(Exam.ExamStatus.PENDING, Exam.ExamStatus.APPROVED, Exam.ExamStatus.REJECTED);
        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null)
            setCourseFilterComboBox(loggedInTeacher);
    }

    public static ExamDashboardGUI getInstance() {
        return instance;
    }

    public void setCourseFilterComboBox(Teacher teacher) {
        List<Course> courseList = teacher.getCourseList();
        courseFilterCombo.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                if(course == null) return "Select Course...";
                return course.getCourseName();
            }
            @Override
            public Course fromString(String s) { return null; }
        });
        courseFilterCombo.getItems().clear();
        courseFilterCombo.getItems().addAll(courseList);
    }

    @FXML
    void handleFilterChange(ActionEvent event) {
        if (courseFilterCombo.getValue() == null && statusFilterCombo.getValue() == null) {
            return;
        }
        List<Course> selectedCourses = new ArrayList<>();
        if(courseFilterCombo.getValue() != null) {
            selectedCourses.add(courseFilterCombo.getValue());
        }
        Exam.ExamStatus status = statusFilterCombo.getValue();
        TeacherControl.getInstance().requestExamBank(selectedCourses, status);
    }

    @FXML
    void clearFilters(ActionEvent event) {
        courseFilterCombo.setValue(null);
        statusFilterCombo.setValue(null);
        TeacherControl.getInstance().requestExamBank(null, null);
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
        } else if (command.equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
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
        try { App.setRoot("createManualExam"); } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    void handleAutoCreate(ActionEvent event) {
        try { App.setRoot("createAutoExam"); } catch (IOException e) { e.printStackTrace(); }
    }

    @FXML
    void handleViewExam(ActionEvent event) {
        Exam exam = examsTable.getSelectionModel().getSelectedItem();
        if(exam == null) return;
        try {
            ViewExamGUI.setSelectedExam(exam);
            App.setRoot("viewExam");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    @FXML
    void handleViewActiveExams(ActionEvent event) {
        System.out.println("Moving to Active Exams Screen...");
    }
}
package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The teacher's exam dashboard: lists their exams with a status count, filters by course
// and status, and is where an approved exam gets published to students.
// The scheduling columns (dates, times, access code) are editable in place but only for
// approved exams, and what the teacher types is held in the maps below until they press
// Publish. The table refreshes itself when the server reports an exam's status changed.
public class ExamDashboardGUI {
    @FXML private Label usernameLabel;
    @FXML private Label totalCountLabel;
    @FXML private Label pendingCountLabel;
    @FXML private Label approvedCountLabel;
    @FXML private Label rejectedCountLabel;
    @FXML private Button viewSpecificBtn;
    @FXML private Button editExamBtn;
    @FXML private Button clearFilterBtn;
    @FXML private ComboBox<Course> courseFilterCombo;
    @FXML private ComboBox<Exam.ExamStatus> statusFilterCombo;

    @FXML private TableView<Exam> examsTable;
    @FXML private TableColumn<Exam, String> examIdCol;
    @FXML private TableColumn<Exam, String> courseCol;
    @FXML private TableColumn<Exam, Integer> durationCol;
    @FXML private TableColumn<Exam, String> statusCol;
    @FXML private TableColumn<Exam, String> startDateCol;
    @FXML private TableColumn<Exam, String> startTimeCol;
    @FXML private TableColumn<Exam, String> endDateCol;
    @FXML private TableColumn<Exam, String> endTimeCol;
    @FXML private TableColumn<Exam, String> examCodeCol;
    @FXML private TableColumn<Exam, Void> publishCol;

    // What the teacher has typed into the scheduling columns, keyed by exam number.
    // Held outside the table because table cells are reused as the user scrolls, so a cell
    // cannot be trusted to remember its own contents.
    private Map<String, String> startDatesMap = new HashMap<>();
    private Map<String, String> endDatesMap = new HashMap<>();
    private Map<String, String> startTimesMap = new HashMap<>();
    private Map<String, String> endTimesMap = new HashMap<>();
    private Map<String, String> examCodesMap = new HashMap<>();

    // The screen that is currently loaded, so other classes can reach this controller.
    private static ExamDashboardGUI instance;

    // Runs when the screen loads: subscribes to the EventBus, builds every table column,
    // asks the server for this teacher's exams, and fills the two filter drop-downs.
    // The counts at the top keep themselves up to date through a listener on the table.
    @FXML
    public void initialize() {
        instance = this;
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");

        examsTable.setEditable(true);
        examsTable.getItems().addListener((javafx.collections.ListChangeListener<Exam>) change -> updateStatCounts());

        examIdCol.setCellValueFactory(new PropertyValueFactory<>("examID"));

        courseCol.setCellValueFactory(cellData -> {
            String examCourseID = cellData.getValue().getCourseID();
            Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();
            if (teacher != null && teacher.getCourseList() != null) {
                for (Course c : teacher.getCourseList()) {
                    if (c.getId().equals(examCourseID)) return new SimpleStringProperty(c.getCourseName());
                }
            }
            return new SimpleStringProperty(examCourseID);
        });

        durationCol.setCellValueFactory(new PropertyValueFactory<>("examTime"));

        statusCol.setCellValueFactory(cellData -> {
            Exam.ExamStatus status = cellData.getValue().getExamStatus();
            if (status == Exam.ExamStatus.APPROVED)
                return new SimpleStringProperty("Approved");
            if (status == Exam.ExamStatus.PENDING)
                return new SimpleStringProperty("Waiting for approval");
            if( status== Exam.ExamStatus.PUBLISHED)
                return new SimpleStringProperty("Published");
            return new SimpleStringProperty("Rejected");
        });
        statusCol.setCellFactory(col -> new TableCell<Exam, String>() {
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
                Exam.ExamStatus status = getTableView().getItems().get(getIndex()).getExamStatus();
                pill.setText(item);
                pill.getStyleClass().removeAll("status-pill-neutral", "status-pill-solid", "status-pill-outline");
                if (status == Exam.ExamStatus.APPROVED || status == Exam.ExamStatus.PUBLISHED) {
                    pill.getStyleClass().add("status-pill-solid");
                } else if (status == Exam.ExamStatus.REJECTED) {
                    pill.getStyleClass().add("status-pill-outline");
                } else {
                    pill.getStyleClass().add("status-pill-neutral");
                }
                setGraphic(pill);
            }
        });

        setupDateColumns(startDateCol, startDatesMap);
        setupDateColumns(endDateCol, endDatesMap);
        setupTimeColumns();
        setupPublishColumn();
        setupExamCodeColumn();

        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else {
            TeacherControl.getInstance().requestExamBank(null, null);
        }

        statusFilterCombo.getItems().addAll(Exam.ExamStatus.PENDING, Exam.ExamStatus.APPROVED, Exam.ExamStatus.REJECTED);
        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null) {
            setCourseFilterComboBox(loggedInTeacher);
        }
    }

    // Returns the controller of the screen currently loaded, or null if it is not open.
    public static ExamDashboardGUI getInstance() {
        return instance;
    }

    // Builds a date-picker column backed by the given map. Used for both the start and end
    // date columns, which differ only in which map they write to.
    // The picker is only enabled for approved exams, so a date cannot be set on an exam
    // that is not ready to publish.
    private void setupDateColumns(TableColumn<Exam, String> DateCol, Map<String, String> DatesMap) {
        DateCol.setCellFactory(param -> new TableCell<Exam, String>() {
            private final DatePicker datePicker = new DatePicker();
            {
                datePicker.setMaxWidth(Double.MAX_VALUE);
                datePicker.setOnAction(event -> {
                    Exam exam = getTableView().getItems().get(getIndex());
                    if (datePicker.getValue() != null) DatesMap.put(exam.getExamNum(), datePicker.getValue().toString());
                });
            }
            // Redraws this cell when its row changes. Cells are reused as the user scrolls, so every part shown must be set on each call.
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); } else {
                    Exam exam = getTableView().getItems().get(getIndex());
                    if (!getStyleClass().contains("cell-pad-0")) getStyleClass().add("cell-pad-0");
                    String savedDate = DatesMap.get(exam.getExamNum());
                    datePicker.setValue(savedDate != null ? LocalDate.parse(savedDate) : null);
                    datePicker.setDisable(exam.getExamStatus() != Exam.ExamStatus.APPROVED || exam.getExamStatus() == Exam.ExamStatus.PUBLISHED);
                    setGraphic(datePicker);
                }
            }
        });
    }

    // Builds the start and end time columns, each writing to its own map.
    private void setupTimeColumns() {
        startTimeCol.setCellFactory(param -> createTimeCell(startTimesMap));
        endTimeCol.setCellFactory(param -> createTimeCell(endTimesMap));
    }

    // Builds the access code column. What the teacher types is saved as they type, and the
    // field is only enabled for approved exams.
    private void setupExamCodeColumn() {
        examCodeCol.setCellFactory(param -> new TableCell<Exam, String>() {
            private final TextField textField = new TextField();
            {
                textField.textProperty().addListener((obs, oldText, newText) -> {
                    Exam exam = getTableView().getItems().get(getIndex());
                    if (exam != null) examCodesMap.put(exam.getExamNum(), newText);
                });
            }
            // Redraws this cell when its row changes. Cells are reused as the user scrolls, so every part shown must be set on each call.
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableView().getItems().get(getIndex()) == null) {
                    setGraphic(null);
                } else {
                    Exam exam = getTableView().getItems().get(getIndex());
                    if (!getStyleClass().contains("cell-pad-sm")) getStyleClass().add("cell-pad-sm");
                    textField.setText(examCodesMap.getOrDefault(exam.getExamNum(), ""));
                    textField.setDisable(exam.getExamStatus() != Exam.ExamStatus.APPROVED || exam.getExamStatus() == Exam.ExamStatus.PUBLISHED);
                    setGraphic(textField);
                }
            }
        });
    }

    // Builds one time cell: an hour and a minute drop-down that together write "HH:mm"
    // into the given map. Picking only an hour fills the minutes in as "00", so a
    // half-finished time still counts as set.
    // The isUpdating flag stops the code from reacting to its own changes, which would
    // otherwise loop when a cell is refilled during scrolling.
    private TableCell<Exam, String> createTimeCell(Map<String, String> targetMap) {
        return new TableCell<Exam, String>() {
            private final ComboBox<String> hourCombo = new ComboBox<>();
            private final ComboBox<String> minuteCombo = new ComboBox<>();
            private final Label colonLabel = new Label(":");
            private final HBox hbox = new HBox(3, hourCombo, colonLabel, minuteCombo);
            private boolean isUpdating = false;

            {
                for (int i = 0; i < 24; i++) hourCombo.getItems().add(String.format("%02d", i));
                for (int i = 0; i < 60; i++) minuteCombo.getItems().add(String.format("%02d", i));
                hourCombo.setPrefWidth(72);
                minuteCombo.setPrefWidth(72);
                hbox.setAlignment(javafx.geometry.Pos.CENTER);

                javafx.event.EventHandler<ActionEvent> updateTimeEvent = event -> {
                    if (isUpdating) return;

                    int index = getIndex();
                    if (index < 0 || index >= getTableView().getItems().size()) return;

                    Exam exam = getTableView().getItems().get(index);
                    if (exam == null) return;

                    String h = hourCombo.getValue();
                    String m = minuteCombo.getValue();

                    if (h != null && m == null) {
                        m = "00";
                        isUpdating = true;
                        minuteCombo.setValue(m);
                        isUpdating = false;
                    }

                    if (h != null && m != null) {
                        targetMap.put(exam.getExamNum(), h + ":" + m);
                    } else {
                        targetMap.remove(exam.getExamNum());
                    }
                };

                hourCombo.setOnAction(updateTimeEvent);
                minuteCombo.setOnAction(updateTimeEvent);
            }
            // Redraws this cell when its row changes. Cells are reused as the user scrolls, so every part shown must be set on each call.
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);

                isUpdating = true;

                if (empty || getTableView().getItems().get(getIndex()) == null) {
                    setGraphic(null);
                } else {
                    Exam exam = getTableView().getItems().get(getIndex());
                    if (!getStyleClass().contains("cell-pad-sm")) getStyleClass().add("cell-pad-sm");

                    String savedTime = targetMap.get(exam.getExamNum());
                    if (savedTime != null && savedTime.contains(":")) {
                        String[] parts = savedTime.split(":");
                        hourCombo.setValue(parts[0]);
                        minuteCombo.setValue(parts[1]);
                    } else {
                        hourCombo.setValue(null);
                        minuteCombo.setValue(null);
                    }

                    hbox.setDisable(exam.getExamStatus() != Exam.ExamStatus.APPROVED || exam.getExamStatus() == Exam.ExamStatus.PUBLISHED);
                    setGraphic(hbox);
                }

                isUpdating = false;
            }
        };
    }

    // Builds the Publish column. The button is only active for approved exams; a published
    // exam shows a disabled "Published" instead.
    // Before publishing it checks that every scheduling field is filled, that the code is
    // exactly 4 characters, and that the start is not after the end. The row is switched
    // to PUBLISHED straight away for immediate feedback, and put back to APPROVED if the
    // server reports a failure.
    private void setupPublishColumn() {
        publishCol.setCellFactory(param -> new TableCell<Exam, Void>() {
            private final Button btn = new Button("Publish");
            {
                btn.setMaxWidth(Double.MAX_VALUE);
                btn.setMaxHeight(Double.MAX_VALUE);

                btn.setOnAction(event -> {
                    Exam exam = getTableView().getItems().get(getIndex());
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
                    if(code.length()!=4) {
                        Alert alert = new Alert(Alert.AlertType.WARNING, "Exam code length must equal to 4!");
                        alert.show();
                        return;
                    }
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
                    if(fullStartDateTime.isAfter(fullEndDateTime)) {
                        Alert alert = new Alert(Alert.AlertType.WARNING, "Start time and date must be before end time and date!");
                        alert.show();
                        return;
                    }
                    exam.setExamStatus(Exam.ExamStatus.PUBLISHED);
                    getTableView().refresh();
                    TeacherControl.getInstance().publishActiveExam(exam, fullStartDateTime, fullEndDateTime, code);
                });
            }
            // Redraws this cell when its row changes. Cells are reused as the user scrolls, so every part shown must be set on each call.
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Exam currentExam = getTableView().getItems().get(getIndex());
                    if (!getStyleClass().contains("cell-pad-0")) getStyleClass().add("cell-pad-0");

                    btn.getStyleClass().removeAll("btn-primary", "btn-disabled-tone");
                    if (currentExam.getExamStatus() == Exam.ExamStatus.PUBLISHED) {
                        btn.setDisable(true);
                        btn.getStyleClass().add("btn-disabled-tone");
                        btn.setText("Published");
                    } else if (currentExam.getExamStatus() != Exam.ExamStatus.APPROVED) {
                        btn.setDisable(true);
                        btn.getStyleClass().add("btn-disabled-tone");
                    } else {
                        btn.setDisable(false);
                        btn.getStyleClass().add("btn-primary");
                    }
                    setGraphic(btn);
                }
            }
        });
    }

    // Fills the course filter with the teacher's courses. The converter makes each entry
    // show its course name instead of the object's default text, and an empty selection
    // reads "Select Course...".
    public void setCourseFilterComboBox(Teacher teacher) {
        List<Course> courseList = teacher.getCourseList();
        courseFilterCombo.setConverter(new StringConverter<Course>() {
            // Returns the text shown for this entry in the box.
            @Override
            public String toString(Course course) {
                if(course == null) return "Select Course...";
                return course.getCourseName();
            }
            // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
            @Override
            public Course fromString(String s) { return null; }
        });
        courseFilterCombo.getItems().clear();
        courseFilterCombo.getItems().addAll(courseList);
    }

    // Re-fetches the exam list whenever a filter changes. Filtering happens on the server,
    // not in the table. Does nothing while both filters are empty, since clearFilters
    // already covers that case.
    @FXML
    void handleFilterChange(ActionEvent event) {
        if (courseFilterCombo.getValue() == null && statusFilterCombo.getValue() == null) return;

        List<Course> selectedCourses = new ArrayList<>();
        if(courseFilterCombo.getValue() != null) selectedCourses.add(courseFilterCombo.getValue());

        Exam.ExamStatus status = statusFilterCombo.getValue();
        TeacherControl.getInstance().requestExamBank(selectedCourses, status);
    }

    // Clears both filters and reloads every exam this teacher can see.
    @FXML
    void clearFilters(ActionEvent event) {
        courseFilterCombo.setValue(null);
        statusFilterCombo.setValue(null);
        TeacherControl.getInstance().requestExamBank(null, null);
    }

    // Reacts to the server pushing news that this teacher's exams have changed, which
    // happens when a course head approves or rejects one (EXAM_STATUS_UPDATED) or a new
    // exam appears in one of their courses (NEW_EXAM_IN_COURSE).
    // It re-fetches using the filters currently on screen, so the teacher's view is
    // refreshed without being reset.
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

    // Receives the exam list (EXAM_LIST) and puts it in the table, replacing whatever was
    // there. Shows an error pop-up on SERVER_ERROR instead.
    @Subscribe
    public void onExamBankReceived(Message message) {
        String command = message.getCommand();

        if (command.equals("EXAM_LIST")) {
            List<Exam> exams = (List<Exam>) message.getData();
            Platform.runLater(() -> {
                examsTable.getItems().clear();
                examsTable.getItems().addAll(exams);
            });
        } else if (command.equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR, "An error occurred while communicating with the server.");
                alert.setTitle("Server Error");
                alert.showAndWait();
            });
        }
    }

    // Handles the outcome of publishing. On PUBLISH_SUCCESS it reloads the list so the
    // exam's real status comes from the server. On failure it puts the exam back to
    // APPROVED, undoing the optimistic change made when the button was pressed, and tells
    // the teacher.
    @Subscribe
    public void onPublishedActiveExamReceived(Message message) {
        Exam data = (Exam) message.getData();
        if (message.getCommand().equals("PUBLISH_SUCCESS")) {
            Platform.runLater(()->{
                TeacherControl.getInstance().requestExamBank(null, null);
            });
        } else if (message.getCommand().equals("UPDATE_EXAM_ERROR") || message.getCommand().equals("PUBLISH_FAILED")) {
            data.setExamStatus(Exam.ExamStatus.APPROVED);
            Platform.runLater(() -> {
                examsTable.refresh();
                Alert alert = new Alert(Alert.AlertType.ERROR, "An error occurred while communicating with the server.");
                alert.setTitle("Server Error");
                alert.showAndWait();
            });
        }
    }

    // Returns to the teacher's home screen, leaving the EventBus first so this screen stops
    // receiving pushed updates once it is gone.
    @FXML
    void goHome(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("teacherMainScreen");
    }

    // Opens the screen for creating a new exam.
    @FXML
    void handleCreateExam(ActionEvent event) throws IOException {
        App.setRoot("createExamChoice");
    }

    // Opens the question bank.
    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        App.setRoot("questionDashBoard");
    }

    // Opens the list of submissions waiting to be graded.
    @FXML
    void handleCheckedExams(ActionEvent event) throws IOException {
        App.setRoot("checkedExamsDashBoard");
    }

    // Opens the study bot management screen.
    @FXML
    void handleCreateBot(ActionEvent event) throws IOException {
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
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }

    // Recounts the summary figures at the top of the screen. Called automatically whenever
    // the table's contents change.
    // Published exams are counted as approved, so the three figures plus any others still
    // add up to the total.
    private void updateStatCounts() {
        List<Exam> exams = examsTable.getItems();
        int pending = 0, approved = 0, rejected = 0;
        for (Exam exam : exams) {
            Exam.ExamStatus status = exam.getExamStatus();
            if (status == Exam.ExamStatus.PENDING) pending++;
            else if (status == Exam.ExamStatus.APPROVED || status == Exam.ExamStatus.PUBLISHED) approved++;
            else if (status == Exam.ExamStatus.REJECTED) rejected++;
        }
        totalCountLabel.setText(String.valueOf(exams.size()));
        pendingCountLabel.setText(String.valueOf(pending));
        approvedCountLabel.setText(String.valueOf(approved));
        rejectedCountLabel.setText(String.valueOf(rejected));
    }

    // Opens this teacher's results report. It asks the server for the data and switches
    // screens at once, so the reply arrives after the report screen has loaded.
    @FXML
    public void handleReports(ActionEvent event){
        try {
            Message message=new Message("GET_TEACHER_CHECKED_EXAMS_RESULTS_LIST", TeacherControl.getInstance().getLoggedInTeacher().getUserID());
            SimpleClient.getClient().sendToServer(message);
            App.setRoot("teacherCheckedExamsResults");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Opens a read-only preview of the selected exam. It tells that screen to come back
    // here, and clears any course name left over so it works the name out itself.
    // Does nothing when no row is selected.
    @FXML
    void handleViewExam(ActionEvent event) {
        Exam exam = examsTable.getSelectionModel().getSelectedItem();
        if(exam == null) return;
        try {
            ViewExamGUI.returnScreen = "examDashBoard";
            ViewExamGUI.setSelectedExam(exam);
            ViewExamGUI.setCourseName(null);
            App.setRoot("viewExam");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Handles a click on the "Edit Exam" button.
    // Only exams still waiting or already rejected may be edited: an approved or published
    // exam is refused, since students may already have seen it.
    // The screen is switched first and the exam handed to its controller afterwards,
    // because that controller does not exist until the screen has loaded.
    @FXML
    void handleEditExam(ActionEvent event) {
        Exam selectedExam = examsTable.getSelectionModel().getSelectedItem();
        if (selectedExam == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Please select an exam from the table to edit.");
            alert.setTitle("No Exam Selected");
            alert.setHeaderText(null);
            alert.showAndWait();
            return;
        }
        else if(selectedExam.getExamStatus() == Exam.ExamStatus.APPROVED) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "You cannot edit an approved exam.");
            alert.setTitle("Edit Not Allowed");
            alert.setHeaderText(null);
            alert.showAndWait();
            return;
        }
        else if(selectedExam.getExamStatus() == Exam.ExamStatus.PUBLISHED) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "You cannot edit a published exam.");
            alert.setTitle("Edit Not Allowed");
            alert.setHeaderText(null);
            alert.showAndWait();
            return;
        }

        try {
            App.setRoot("editExamScreen");
            if (EditExamGUI.getInstance() != null) {
                EditExamGUI.getInstance().loadExam(selectedExam);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Opens the list of exams currently open to students, where time can be extended.
    @FXML
    void handleViewActiveExams(ActionEvent event) throws IOException {
        App.setRoot("activeExams");
    }
}
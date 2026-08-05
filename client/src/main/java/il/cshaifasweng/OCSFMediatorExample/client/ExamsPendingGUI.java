package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Exam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

// Lists the exams waiting for this course head's decision. Opening one leads to the review
// screen, where it can be approved or rejected.
// The list refreshes itself when the server reports that a teacher has submitted a new
// exam in this course head's subject.
public class ExamsPendingGUI {

    @FXML
    private Label usernameLabel;

    @FXML
    private Button backBtn;

    @FXML
    private Button viewExamBtn;

    @FXML
    private TableView<Exam> examsTable;

    @FXML
    private TableColumn<Exam, String> examIdCol;

    @FXML
    private TableColumn<Exam, String> courseCol;

    @FXML
    private TableColumn<Exam, String> subjectCol;

    @FXML
    private TableColumn<Exam, String> statusCol;

    @FXML
    private TableColumn<Exam, String> submittedAtCol;

    // Runs when the screen loads: subscribes to the EventBus, sets up the table columns and
    // asks the server for the waiting exams.
    // Every exam here is by definition waiting, so the status column is a fixed label
    // rather than something read from the exam.
    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        examIdCol.setCellValueFactory(new PropertyValueFactory<>("examID"));
        // Show the course's name, falling back to its ID if the name is missing.
        courseCol.setCellValueFactory(cellData ->
            new SimpleStringProperty(cellData.getValue().getCourseName() != null
                ? cellData.getValue().getCourseName()
                : cellData.getValue().getCourseID()));
        subjectCol.setCellValueFactory(new PropertyValueFactory<>("teacherName"));
        statusCol.setCellValueFactory(cellData -> new SimpleStringProperty("Waiting for approval"));
        statusCol.setCellFactory(col -> new TableCell<Exam, String>() {
            private final Label pill = new Label();
            { pill.getStyleClass().addAll("status-pill", "status-pill-neutral"); }
            // Redraws this cell when its row changes. Cells are reused as the user scrolls, so every part shown must be set on each call.
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                pill.setText(item);
                setGraphic(pill);
            }
        });
        // Show when the exam was submitted, as "2026-08-05 14:30". A dash stands in when
        // no time was recorded.
        submittedAtCol.setCellValueFactory(cellData -> {
            LocalDateTime dt = cellData.getValue().getCreatedAt();
            if (dt == null) return new SimpleStringProperty("-");
            return new SimpleStringProperty(dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        });

        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");

        CourseHeadControl.getInstance().requestPendingExams();
    }

    // Handles the server's replies for this screen.
    // EXAMS_PENDING_LIST - the waiting exams; replaces the table's contents.
    // NEW_EXAM_PENDING - pushed when a teacher submits a new exam in this subject, so the
    //   list is fetched again to include it.
    // SERVER_ERROR - shows an error pop-up.
    @Subscribe
    public void onExamsPendingReceived(Message message) {
        String command = message.getCommand();

        if (command.equals("EXAMS_PENDING_LIST")) {
            List<Exam> exams = (List<Exam>) message.getData();
            Platform.runLater(() -> {
                examsTable.getItems().clear();
                examsTable.getItems().addAll(exams);
            });
        } else if (command.equals("NEW_EXAM_PENDING")) {
            Platform.runLater(() -> CourseHeadControl.getInstance().requestPendingExams());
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

    // Returns to the course head's home screen. Every navigation here leaves the EventBus
    // first, so replies never arrive at a screen that has gone.
    @FXML
    void goBack(ActionEvent event) {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("CourseHeadDashboard");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Switches to the list of approved exams.
    @FXML
    void goApproved(ActionEvent event) {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("examsApproved");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Switches to the list of rejected exams.
    @FXML
    void goRejected(ActionEvent event) {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("examsRejected");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Signs the course head out and returns to the login screen.
    @FXML
    void logout(ActionEvent event) {
        User currentUser = UserControl.getInstance().getLoggedInUser();
        if (currentUser != null) {
            UserControl.getInstance().logout(currentUser.getUserID());
        }
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("login");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Opens the selected exam for review, with the approve and reject buttons available.
    // Unlike the approved and rejected lists this does not set viewOnly, relying on the
    // review screen resetting it to false when it is left. The screen is switched first
    // and the exam handed over afterwards, because that controller does not exist until
    // the screen has loaded.
    // Does nothing but log when no row is selected.
    @FXML
    void handleViewExam(ActionEvent event) {
        Exam selectedExam = examsTable.getSelectionModel().getSelectedItem();
        if (selectedExam != null) {
            try {
                CourseHeadViewExamGUI.returnScreen = "examsPending";
                EventBus.getDefault().unregister(this);
                App.setRoot("viewExamCourseHead");
                CourseHeadViewExamGUI.getInstance().loadExam(selectedExam);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            System.out.println("Please select an exam from the table first.");
        }
    }
}

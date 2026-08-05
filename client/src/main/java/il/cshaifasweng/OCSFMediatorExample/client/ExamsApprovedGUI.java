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
import java.util.List;

// Lists the exams this course head has already approved. It is a record of past decisions,
// so exams open from here in view-only mode with no approve or reject buttons.
public class ExamsApprovedGUI {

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

    // Runs when the screen loads: subscribes to the EventBus, sets up the table columns and
    // asks the server for the approved exams.
    // Every exam here is approved, so the status column is a fixed label.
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
        statusCol.setCellValueFactory(cellData -> new SimpleStringProperty("Approved"));
        statusCol.setCellFactory(col -> new TableCell<Exam, String>() {
            private final Label pill = new Label();
            { pill.getStyleClass().addAll("status-pill", "status-pill-solid"); }
            // Redraws this cell when its row changes. Cells are reused as the user scrolls, so every part shown must be set on each call.
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                pill.setText(item);
                setGraphic(pill);
            }
        });

        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");

        CourseHeadControl.getInstance().requestApprovedExams();
    }

    // Receives the approved exams (APPROVED_EXAMS_LIST) and replaces the table's contents,
    // or shows an error pop-up on SERVER_ERROR.
    @Subscribe
    public void onApprovedExamsReceived(Message message) {
        String command = message.getCommand();

        if (command.equals("APPROVED_EXAMS_LIST")) {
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

    // Switches to the list of exams still waiting for a decision.
    @FXML
    void goPending(ActionEvent event) {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("examsPending");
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

    // Opens the selected exam in view-only mode, so the approve and reject buttons stay
    // hidden - this exam has already been decided. The screen is switched first and the
    // exam handed over afterwards, because that controller does not exist until the screen
    // has loaded.
    // Does nothing but log when no row is selected.
    @FXML
    void handleViewExam(ActionEvent event) {
        Exam selectedExam = examsTable.getSelectionModel().getSelectedItem();
        if (selectedExam != null) {
            try {
                CourseHeadViewExamGUI.viewOnly = true;
                CourseHeadViewExamGUI.returnScreen = "examsApproved";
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

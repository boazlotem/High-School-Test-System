package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.List;

// Shows a teacher every grade they have awarded, across all their exams, and offers a way
// through to the statistics screen.
// The exam dashboard asks the server for the data just before switching here, so this
// screen only waits for the reply rather than requesting it itself.
public class TeacherCheckedExamsResultsGUI {

    @FXML
    private TableView<CheckedExam> checkedExamsTable;
    @FXML
    private TableColumn<CheckedExam, String> examNumCol;
    @FXML
    private TableColumn<CheckedExam, String> studentIdCol;
    @FXML
    private TableColumn<CheckedExam, String> gradeCol;
    @FXML
    private TableColumn<CheckedExam, String> commentsCol;
    @FXML
    private Button backBtn;
    @FXML
    private Button statisticsBtn;

    // Runs when the screen loads: subscribes to the EventBus and sets up the table columns.
    // Each column reaches through CheckedExam to the submission and the exam behind it, so
    // every step is checked for null and falls back to "N/A" rather than failing on a
    // partly loaded record.
    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        examNumCol.setCellValueFactory(cellData -> {
            if (cellData.getValue() == null
                    || cellData.getValue().getSolvedExam() == null
                    || cellData.getValue().getSolvedExam().getExamInstance() == null) {
                return new SimpleStringProperty("N/A");
            }
            return new SimpleStringProperty(cellData.getValue().getSolvedExam().getExamInstance().getExamNum());
        });

        studentIdCol.setCellValueFactory(cellData -> {
            if (cellData.getValue() == null || cellData.getValue().getSolvedExam() == null) {
                return new SimpleStringProperty("N/A");
            }
            return new SimpleStringProperty(cellData.getValue().getSolvedExam().getStudentID());
        });

        gradeCol.setCellValueFactory(cellData -> {
            if (cellData.getValue() == null) {
                return new SimpleStringProperty("N/A");
            }
            return new SimpleStringProperty(String.valueOf(cellData.getValue().getGrade()));
        });

        commentsCol.setCellValueFactory(cellData -> {
            if (cellData.getValue() == null || cellData.getValue().getExamComments() == null) {
                return new SimpleStringProperty("");
            }
            return new SimpleStringProperty(cellData.getValue().getExamComments());
        });
    }

    // Receives the graded exams (CHECKED_EXAMS_RESULTS_LIST) and replaces the table's
    // contents.
    @Subscribe
    public void onMessage(Message message) {
        if (message.getCommand().equals("CHECKED_EXAMS_RESULTS_LIST")) {
            List<CheckedExam> checkedExams = (List<CheckedExam>) message.getData();
            Platform.runLater(() -> {
                checkedExamsTable.getItems().clear();
                checkedExamsTable.getItems().addAll(checkedExams);
                checkedExamsTable.refresh();
            });
        }
    }

    // Opens the statistics screen. That screen is shared with the principal, so the
    // teacher is handed over as the current viewer and it then reports on their data only.
    @FXML
    void handleStatistics(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        PrincipalStatisticsGUI.setLoggedInUser(TeacherControl.getInstance().getLoggedInTeacher());
        App.setRoot("principalStatisticsScreen");
    }

    // Returns to the exam dashboard, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
    @FXML
    void handleBack(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("examDashBoard");
    }
}

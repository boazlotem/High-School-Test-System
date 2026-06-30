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

    @FXML
    void handleStatistics(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        PrincipalStatisticsGUI.setLoggedInUser(TeacherControl.getInstance().getLoggedInTeacher());
        App.setRoot("principalStatisticsScreen");
    }

    @FXML
    void handleBack(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("examDashBoard");
    }
}

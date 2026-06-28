package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Exam;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ExamsPendingGUI {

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

    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        examIdCol.setCellValueFactory(new PropertyValueFactory<>("examID"));
        courseCol.setCellValueFactory(cellData ->
            new SimpleStringProperty(cellData.getValue().getCourseName() != null
                ? cellData.getValue().getCourseName()
                : cellData.getValue().getCourseID()));
        subjectCol.setCellValueFactory(new PropertyValueFactory<>("teacherName"));
        statusCol.setCellValueFactory(cellData -> new SimpleStringProperty("Waiting for approval"));
        submittedAtCol.setCellValueFactory(cellData -> {
            LocalDateTime dt = cellData.getValue().getCreatedAt();
            if (dt == null) return new SimpleStringProperty("-");
            return new SimpleStringProperty(dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        });

        CourseHeadControl.getInstance().requestPendingExams();
    }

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

    @FXML
    void goBack(ActionEvent event) {
        try {
            EventBus.getDefault().unregister(this);
            App.setRoot("CourseHeadDashboard");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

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

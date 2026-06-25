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
import java.util.List;

public class ExamsToApproveGUI {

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
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        examIdCol.setCellValueFactory(new PropertyValueFactory<>("examID"));
        courseCol.setCellValueFactory(new PropertyValueFactory<>("courseID"));
        subjectCol.setCellValueFactory(new PropertyValueFactory<>("subjectID"));
        statusCol.setCellValueFactory(cellData -> new SimpleStringProperty("Waiting for approval"));

        requestExamsToApprove();
    }

    private void requestExamsToApprove() {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }

        try {
            SimpleClient.getClient().sendToServer(new Message("GET_EXAMS_TO_APPROVE", null));
        } catch (IOException e) {
            System.err.println("Error sending exams-to-approve request: " + e.getMessage());
        }
    }

    @Subscribe
    public void onExamsToApproveReceived(Message message) {
        String command = message.getCommand();

        if (command.equals("EXAMS_TO_APPROVE_LIST")) {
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

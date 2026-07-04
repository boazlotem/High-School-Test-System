package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.CheckedExam;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;


import java.io.IOException;
import java.util.List;

public class StudentResultsGUI {

    @FXML
    private TableView<CheckedExam> resultsTable;

    @FXML
    private TableColumn<CheckedExam, String> examNumCol;

    @FXML
    private TableColumn<CheckedExam, String> courseCol;

    @FXML
    private TableColumn<CheckedExam, String> gradeCol;

    @FXML
    private TableColumn<CheckedExam, String> commentsCol;

    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        examNumCol.setCellValueFactory(cellData -> {
            CheckedExam checkedExam = cellData.getValue();

            if (checkedExam == null ||
                    checkedExam.getSolvedExam() == null ||
                    checkedExam.getSolvedExam().getExamInstance() == null) {
                return new SimpleStringProperty("N/A");
            }

            return new SimpleStringProperty(
                    checkedExam.getSolvedExam().getExamInstance().getExamNum()
            );
        });

        courseCol.setCellValueFactory(cellData -> {
            CheckedExam checkedExam = cellData.getValue();

            if (checkedExam == null ||
                    checkedExam.getSolvedExam() == null ||
                    checkedExam.getSolvedExam().getExamInstance() == null) {
                return new SimpleStringProperty("N/A");
            }

            String courseId = checkedExam.getSolvedExam().getExamInstance().getCourseID();

            Student student = StudentControl.getInstance().getLoggedInStudent();

            if (student != null && student.getCourseList() != null) {
                for (Course course : student.getCourseList()) {
                    if (course != null && course.getId().equals(courseId)) {
                        return new SimpleStringProperty(course.getCourseName());
                    }
                }
            }

            return new SimpleStringProperty(courseId);
        });

        gradeCol.setCellValueFactory(cellData -> {
            CheckedExam checkedExam = cellData.getValue();

            if (checkedExam == null) {
                return new SimpleStringProperty("N/A");
            }

            return new SimpleStringProperty(String.valueOf(checkedExam.getGrade()));
        });

        commentsCol.setCellValueFactory(cellData -> {
            CheckedExam checkedExam = cellData.getValue();

            if (checkedExam == null || checkedExam.getExamComments() == null || checkedExam.getExamComments().isEmpty()) {
                return new SimpleStringProperty("");
            }

            return new SimpleStringProperty(checkedExam.getExamComments());
        });

        StudentControl.getInstance().requestStudentResults();
    }

    @Subscribe
    public void onStudentResultsReceived(Message message) {
        System.out.println("StudentResultsGUI received command: " + message.getCommand());

        if (message.getCommand().equals("STUDENT_RESULTS_LIST")) {
            List<CheckedExam> results = (List<CheckedExam>) message.getData();

            Platform.runLater(() -> {
                resultsTable.getItems().clear();
                resultsTable.getItems().addAll(results);
                resultsTable.refresh();

                System.out.println("Student results loaded: " + resultsTable.getItems().size());
            });
        }

        else if (message.getCommand().equals("STUDENT_RESULTS_UPDATED")) {
            Platform.runLater(() -> {
                System.out.println("Student results updated. Reloading My Results...");
                StudentControl.getInstance().requestStudentResults();
            });
        }

        else if (message.getCommand().equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Server Error");
                alert.setHeaderText(null);
                alert.setContentText("Failed to load student results.");
                alert.showAndWait();
            });
        }
    }

    @FXML
    void handleBackToDashboard() {
        try {
            if (EventBus.getDefault().isRegistered(this)) {
                EventBus.getDefault().unregister(this);
            }

            App.setRoot("studentScreen");

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    @FXML
    void handleViewResult() {
        CheckedExam selected = resultsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("No Result Selected");
            alert.setHeaderText(null);
            alert.setContentText("Please select a result first.");
            alert.showAndWait();
            return;
        }

        try {
            StudentViewResultGUI.setSelectedResult(selected);

            if (EventBus.getDefault().isRegistered(this)) {
                EventBus.getDefault().unregister(this);
            }
            StudentViewResultGUI.returnScreen = "studentResults";
            App.setRoot("studentViewResult");

        } catch (IOException e) {
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText(null);
            alert.setContentText("Failed to open result view.");
            alert.showAndWait();
        }
    }

}
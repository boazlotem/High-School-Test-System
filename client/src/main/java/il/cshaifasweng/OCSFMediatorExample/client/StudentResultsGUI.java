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

// Lists a student's published exam results. Selecting one opens the full marked exam.
// The list refreshes itself when the server reports that a teacher has released a new
// grade, so a result can appear while the student is looking at the screen.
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

    // Runs when the screen loads: subscribes to the EventBus, sets up the table columns and
    // asks the server for this student's results.
    // Each column reaches through CheckedExam to the submission and the exam behind it, so
    // every step is checked for null and falls back to "N/A" rather than failing.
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

            // The exam only carries a course ID, so look the name up in the student's own
            // courses and fall back to showing the raw ID if it is not found.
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

    // Handles the server's replies for this screen.
    // STUDENT_RESULTS_LIST - the student's results; replaces the table's contents.
    // STUDENT_RESULTS_UPDATED - pushed when a teacher releases a new grade, so the list is
    //   fetched again to include it.
    // SERVER_ERROR - shows an error pop-up.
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

    // Returns to the student's home screen, leaving the EventBus first so this screen stops
    // receiving pushed updates once it is gone.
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
    // Opens the full marked exam for the selected result, telling that screen to come back
    // here. Shows a warning when no row is selected.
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
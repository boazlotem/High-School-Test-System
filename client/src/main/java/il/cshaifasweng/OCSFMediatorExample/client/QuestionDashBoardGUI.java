package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.ComboBox;

public class QuestionDashBoardGUI
{
    @FXML
    private Label welcomeLabel;

    @FXML
    private TableView<Question> questionsTable;

    @FXML
    private TableColumn<Question, String> idColumn;

    @FXML
    private Button viewBtn;

    @FXML
    private Button editBtn;

    @FXML
    private Button backBtn;

    @FXML
    private Button createBtn;

    @FXML
    private TableColumn<Question, String> courseColumn;

    @FXML
    private TableColumn<Question, String> topicColumn;

    @FXML
    private TableColumn<Question, String> textColumn;

    @FXML
    private TableColumn<Question, String> difficultyColumn;

    @FXML
    private ComboBox<Course> courseFilterComboBox;

    @FXML
    private Button clearFilterBtn;

    private static QuestionDashBoardGUI instance;

    @FXML
    public void initialize()
    {
        instance=this;
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        courseColumn.setCellValueFactory(cellData -> {
            String qCourseId = cellData.getValue().getCourseID();
            Teacher teacher = TeacherControl.getInstance().getLoggedInTeacher();
            if (teacher != null && teacher.getCourseList() != null) {
                for (Course c : teacher.getCourseList()) {
                    if (c.getId().equals(qCourseId)) {
                        return new SimpleStringProperty(c.getCourseName());
                    }
                }
            }
            return new SimpleStringProperty(qCourseId);
        });
        topicColumn.setCellValueFactory(new PropertyValueFactory<>("topic"));
        textColumn.setCellValueFactory(new PropertyValueFactory<>("questionText"));
        difficultyColumn.setCellValueFactory(new PropertyValueFactory<>("difficultyLevel"));
        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else {
            TeacherControl.getInstance().requestQuestionBank(null);
        }
        Teacher loggedInTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (loggedInTeacher != null)
            setCourseFilterComboBox(loggedInTeacher);

    }

    public static QuestionDashBoardGUI getInstance() {
        return instance;
    }

    public void setCourseFilterComboBox(Teacher teacher)
    {
        List<Course> courseList=teacher.getCourseList();
        courseFilterComboBox.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                if(course==null)
                    return "Select Course...";
                return course.getCourseName();
            }

            @Override
            public Course fromString(String s) {
                return null;
            }
        });
        courseFilterComboBox.getItems().clear();
        courseFilterComboBox.getItems().addAll(courseList);
    }

    @FXML
    void handleCourseFilter(ActionEvent event) {
        if (courseFilterComboBox.getValue() == null) {
            return;
        }
        List<Course> selectedCourse = new ArrayList<>();
        selectedCourse.add(courseFilterComboBox.getValue());
        if (selectedCourse!=null && !selectedCourse.isEmpty())
            TeacherControl.getInstance().requestQuestionBank(selectedCourse);
        }
    @FXML
    void clearFilter(ActionEvent event) {
        courseFilterComboBox.setValue(null);
        TeacherControl.getInstance().requestQuestionBank(null);
    }


    @Subscribe
    public void onQuestionBankReceived(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("QUESTIONS_LIST")) {
            List<Question> questions = (List<Question>) message.getData();
            Platform.runLater(() -> {
                questionsTable.getItems().clear();
                questionsTable.getItems().addAll(questions);
            });
        }

        else if (command.equals("SERVER_ERROR")) {
            Platform.runLater(() -> {
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Server Error");
                alert.setHeaderText("Server Error");
                alert.setContentText("An error occurred while communicating with the server.");
                alert.showAndWait();
            });
        }
    }
    @FXML
    public void back(ActionEvent event) throws IOException {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("teacherMainScreen");
    }

    @FXML
    void logout(ActionEvent event) throws IOException {
        // Teacher currentTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        User currentUser = UserControl.getInstance().getLoggedInUser();
        if (currentUser != null) {
            // call the logout method in UserControl to update the database
            UserControl.getInstance().logout(currentUser.getUserID());
            //TeacherControl.getInstance().setLoggedInTeacher(null);
        }

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }

    @FXML
    private void viewQuestion(ActionEvent event)
    {
        Question selectedQuestion = questionsTable.getSelectionModel().getSelectedItem();
        if (selectedQuestion == null) return;

        try {
            ViewQuestionGUI.returnScreen = "questionDashBoard";
            App.setRoot("viewQuestionScreen");
            ViewQuestionGUI.getInstance().loadQuestion(selectedQuestion);

        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }

    @FXML
    void editQuestion(ActionEvent event) throws IOException
    {
        Question selectedQuestion = questionsTable.getSelectionModel().getSelectedItem();
        if (selectedQuestion == null) return;

        try {
            App.setRoot("editQuestionScreen");
            EditQuestionGUI.getInstance().loadQuestion(selectedQuestion);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void createNewQuestion(ActionEvent event) throws IOException {
        try {
            App.setRoot("createQuestionScreen");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}


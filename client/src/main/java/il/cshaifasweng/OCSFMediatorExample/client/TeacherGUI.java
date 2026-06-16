package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import java.io.IOException;
import java.util.List;

public class TeacherGUI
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
    private Button logoutBtn;

    @FXML
    private TableColumn<Question, String> courseColumn;

    @FXML
    private TableColumn<Question, String> topicColumn;

    @FXML
    private TableColumn<Question, String> textColumn;

    @FXML
    private TableColumn<Question, String> difficultyColumn;

    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        courseColumn.setCellValueFactory(new PropertyValueFactory<>("courseID"));
        topicColumn.setCellValueFactory(new PropertyValueFactory<>("topic"));
        textColumn.setCellValueFactory(new PropertyValueFactory<>("questionText"));
        difficultyColumn.setCellValueFactory(new PropertyValueFactory<>("difficultyLevel"));
        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else {
            System.out.println("Client is connected to server to port: "+SimpleClient.getClient().getPort());
            TeacherControl.getInstance().requestQuestionBank();
        }
    }

    @Subscribe
    public void onQuestionBankReceived(Message message) {
        String command = message.getCommand();

        if (message.getCommand().equals("QUESTIONS_LIST") || command.equals("UPDATE_SUCCESS_WITH_LIST")) {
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
    void logout(ActionEvent event) throws IOException {
        Teacher currentTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (currentTeacher != null) {
            // call the logout method in UserControl to update the database
            UserControl.getInstance().logout(currentTeacher.getUserID());
            TeacherControl.getInstance().setLoggedInTeacher(null);
        }

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }

    @FXML
    private void viewQuestion()
    {
        Question selectedQuestion = questionsTable.getSelectionModel().getSelectedItem();
        if (selectedQuestion == null) return;

        try {
            FXMLLoader loader = App.setRootWithLoader("viewQuestionScreen");
            ViewQuestionGUI controller = loader.getController();
            controller.loadQuestion(selectedQuestion);

        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }

    @FXML
    void editQuestion() throws IOException
    {
        Question selectedQuestion = questionsTable.getSelectionModel().getSelectedItem();
        if (selectedQuestion == null) return;

        try {
            FXMLLoader loader = App.setRootWithLoader("editQuestionScreen");;
            EditQuestionGUI controller = loader.getController();
            controller.loadQuestion(selectedQuestion);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import java.io.IOException;

public class CourseHeadDashboardGUI
{
    @FXML
    private Label usernameLabel;

    @FXML
    private Button Exams;

    @FXML
    private Button approvedBtn;

    @FXML
    private Button rejectedBtn;

    @FXML
    private Button btnLogout;

    private static CourseHeadDashboardGUI instance;

    @FXML
    public void initialize()
    {
        instance = this;
        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");
    }

    public static CourseHeadDashboardGUI getInstance()
    {
        return instance;
    }

    @FXML
    private void viewPendingExams(ActionEvent event)
    {
        try {
            App.setRoot("examsPending");
        } catch (IOException e)
        {
            e.printStackTrace();
        }
    }

    @FXML
    private void viewApprovedExams(ActionEvent event)
    {
        try {
            App.setRoot("examsApproved");
        } catch (IOException e)
        {
            e.printStackTrace();
        }
    }

    @FXML
    private void viewRejectedExams(ActionEvent event)
    {
        try {
            App.setRoot("examsRejected");
        } catch (IOException e)
        {
            e.printStackTrace();
        }
    }

    @FXML
    void logout(ActionEvent event) throws IOException
    {
        User currentUser = UserControl.getInstance().getLoggedInUser();
        if (currentUser != null) {
            UserControl.getInstance().logout(currentUser.getUserID());
        }

        App.setRoot("login");
    }
}

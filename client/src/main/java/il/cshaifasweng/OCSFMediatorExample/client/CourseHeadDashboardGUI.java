package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import java.io.IOException;

// The course head's home screen, offering the three exam lists they work with: waiting,
// approved and rejected. Every button just switches to another screen.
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

    // The screen that is currently loaded, so other classes can reach this controller.
    private static CourseHeadDashboardGUI instance;

    // Runs when the screen loads. Records this controller as the current one and shows the
    // signed-in course head's name.
    @FXML
    public void initialize()
    {
        instance = this;
        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");
    }

    // Returns the controller of the screen currently loaded, or null if it is not open.
    public static CourseHeadDashboardGUI getInstance()
    {
        return instance;
    }

    // Opens the list of exams waiting for this course head's decision. A failure to load
    // the screen is only printed, leaving the user on this screen.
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

    // Opens the list of exams this course head has approved.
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

    // Opens the list of exams this course head has rejected.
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

    // Signs the course head out and returns to the login screen.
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

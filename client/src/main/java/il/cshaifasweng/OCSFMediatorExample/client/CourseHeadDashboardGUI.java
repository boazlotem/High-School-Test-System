package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import java.io.IOException;

public class CourseHeadDashboardGUI
{
    @FXML
    private Button Exams;

    @FXML
    private Button btnLogout;

    private static CourseHeadDashboardGUI instance;

    @FXML
    public void initialize()
    {
        instance = this;
    }

    public static CourseHeadDashboardGUI getInstance()
    {
        return instance;
    }

    @FXML
    private void viewExamsToApprove(ActionEvent event)
    {
        try {
            App.setRoot("examsToApprove");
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

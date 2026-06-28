package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.CourseHead;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Principal;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelReader;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import java.io.IOException;

public class UserGUI {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginBtn;
    @FXML private Label errorLabel;

    @FXML
    // calls any time the scene is loaded, even when returning
    // from another screen, so we can re-register to EventBus if needed
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
    }

    @FXML
    void loginAction(ActionEvent event)
    {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty())
        {
            errorLabel.setText("Please enter both username and password.");
            return;
        }

        errorLabel.setText("");
        try
        {
            String[] credentials = {username, password};
            Message message = new Message("LOGIN_REQUEST", credentials);
            SimpleClient.getClient().sendToServer(message);
        }
        catch (IOException e)
        {
            errorLabel.setText("Network error. Cannot connect to server.");
        }
    }

    @Subscribe
    public void onLoginResponse(Message message) {
        Platform.runLater(() -> {
            String command = message.getCommand();
            if (command.equals("LOGIN_SUCCESS")) {
                System.out.println("Check");
                User loggedInUser = (User) message.getData();

                try {
                    if (loggedInUser instanceof Teacher)
                    {
                        UserControl.getInstance().setLoggedInUser(loggedInUser);
                        TeacherControl.getInstance().setLoggedInTeacher((Teacher) loggedInUser);
                        // also called to initialize functions in TeacherGUI
                        App.setRoot("teacherMainScreen");
                        EventBus.getDefault().unregister(this);
                    }
                    else if (loggedInUser instanceof Student)
                    {
                        UserControl.getInstance().setLoggedInUser(loggedInUser);
                        StudentControl.getInstance().setLoggedInStudent((Student) loggedInUser);

                        App.setRoot("studentScreen");
                        EventBus.getDefault().unregister(this);
                    }
                    else if (loggedInUser instanceof Principal)
                    {
                        UserControl.getInstance().setLoggedInUser(loggedInUser);
                        PrincipalControl.getInstance().setLoggedInPrincipal((Principal) loggedInUser);
                        App.setRoot("principalMainScreen");
                        EventBus.getDefault().unregister(this);
                    }
                    else if (loggedInUser instanceof CourseHead)
                    {
                        UserControl.getInstance().setLoggedInUser(loggedInUser);
                        App.setRoot("CourseHeadDashboard");
                        EventBus.getDefault().unregister(this);
                    }

                } catch (IOException e) {
                    errorLabel.setText("Error loading the dashboard screen.");
                }

            } else if (command.equals("LOGIN_FAILED")) {
                errorLabel.setText("Invalid username or password. Please try again.");

            } else if (command.equals("ALREADY_LOGGED_IN")) {
                errorLabel.setText("This user is already logged in from another device.");
            }
        });
    }
}
package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;

// The principal's home screen, offering the two things they can do: browse the school's
// data and view grade statistics. It subscribes to the EventBus while open and leaves it
// again before every navigation, so replies never arrive at a screen that has gone.
public class PrincipalGUI
{
    @FXML
    private Label usernameLabel;

    @FXML
    private Button btnReadData;

    @FXML
    private Button btnStatistics;

    @FXML
    private Button btnLogout;

    // Runs when the screen loads. Subscribes to the EventBus, guarding against a second
    // registration, and shows the signed-in principal's name.
    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");
    }

    // Opens the data browsing screen, leaving the EventBus first so this screen stops
    // receiving server messages once it is gone.
    @FXML
    void handleReadData(ActionEvent event) throws IOException
    {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("principalReadDataScreen");
    }

    // Opens the statistics screen. It hands the principal over to that screen first,
    // because the statistics screen needs to know who is viewing before it loads.
    @FXML
    void handleStatistics(ActionEvent event) throws IOException
    {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        PrincipalStatisticsGUI.setLoggedInUser(PrincipalControl.getInstance().getLoggedInPrincipal());
        App.setRoot("principalStatisticsScreen");
    }

    // Signs the principal out and returns to the login screen.
    @FXML
    void logout(ActionEvent event) throws IOException
    {
        User currentUser = UserControl.getInstance().getLoggedInUser();
        if (currentUser != null) {
            // update the database (mark the user as logged out)
            UserControl.getInstance().logout(currentUser.getUserID());
        }

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }

    // Shows a "not available yet" pop-up for a named feature. Currently unused, kept for
    // buttons that are still to be wired up.
    private void showNotImplemented(String feature)
    {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(feature);
        alert.setHeaderText(feature);
        alert.setContentText("This feature is not available yet.");
        alert.showAndWait();
    }

    // Deliberately empty. This screen has nothing to do with server messages, but the
    // EventBus requires a class to have at least one @Subscribe method before it can be
    // registered, so this exists only to satisfy that.
    @Subscribe
    public void onServerMessage(Message message)
    {
        //just to subscribe
    }
}
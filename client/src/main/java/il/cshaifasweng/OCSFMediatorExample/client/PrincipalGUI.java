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

    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        User currentUser = UserControl.getInstance().getLoggedInUser();
        usernameLabel.setText(currentUser != null ? currentUser.getPersonalName() : "");
    }

    @FXML
    void handleReadData(ActionEvent event) throws IOException
    {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("principalReadDataScreen");
    }

    @FXML
    void handleStatistics(ActionEvent event) throws IOException
    {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        PrincipalStatisticsGUI.setLoggedInUser(PrincipalControl.getInstance().getLoggedInPrincipal());
        App.setRoot("principalStatisticsScreen");
    }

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

    private void showNotImplemented(String feature)
    {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(feature);
        alert.setHeaderText(feature);
        alert.setContentText("This feature is not available yet.");
        alert.showAndWait();
    }

    @Subscribe
    public void onServerMessage(Message message)
    {
        //just to subscribe
    }
}
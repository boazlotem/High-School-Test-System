package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import java.io.IOException;

public class UserControl
{
    private static UserControl instance;
    private User loggedInUser;
    private UserControl() {
    }
    public static UserControl getInstance()
    {
        if (instance == null) {
            instance = new UserControl();
        }
        return instance;
    }

    public User getLoggedInUser() {
        return loggedInUser;
    }

    public void setLoggedInUser(User loggedInUser) {
        this.loggedInUser = loggedInUser;
    }

    public void logout(int userId)
    {
        if (loggedInUser != null)
        {
            try {
                Message message = new Message("LOGOUT_REQUEST", userId);
                SimpleClient.getClient().sendToServer(message);
            }
            catch (IOException e)
            {
                System.err.println("Error sending logout request to server: " + e.getMessage());
            }
            this.loggedInUser = null;
        }
    }
}
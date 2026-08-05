package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import java.io.IOException;

// Remembers who is logged in on this client. A single shared instance, so any screen can
// ask who the current user is without passing the object around.
public class UserControl
{
    private static UserControl instance;
    // The user currently signed in, or null when nobody is.
    private User loggedInUser;
    // Private so the only way to reach this class is through getInstance().
    private UserControl() {
    }
    // Returns the one shared instance, creating it on first use.
    public static UserControl getInstance()
    {
        if (instance == null) {
            instance = new UserControl();
        }
        return instance;
    }

    // Returns the signed-in user, or null if nobody is signed in.
    public User getLoggedInUser() {
        return loggedInUser;
    }

    // Records the user who just signed in successfully.
    public void setLoggedInUser(User loggedInUser) {
        this.loggedInUser = loggedInUser;
    }

    // Signs the user out: tells the server with LOGOUT_REQUEST so it can clear the login
    // flag, then forgets the user locally. The local user is cleared even if the message
    // fails to send, so a network problem cannot leave the client stuck as signed in.
    // Does nothing when nobody is signed in.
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
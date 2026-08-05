package il.cshaifasweng.OCSFMediatorExample.client;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import java.io.IOException;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;

// The JavaFX application itself. It owns the one window and its single scene, and screen
// changes work by swapping that scene's CHANGE_ME rather than opening new windows - which is
// what setRoot does.
public class App extends Application {

    // The one scene for the whole application; setRoot swaps what is inside it.
    private static Scene scene;

    // The icon is supplied at several sizes so Windows can pick the sharpest one for the
    // taskbar, the title bar and Alt-Tab.
    private static final String[] ICON_SIZES = {"16", "32", "64", "128", "256", "512"};

    // Builds the window when the application starts, and shows the first screen.
    @Override
    public void start(Stage stage) throws IOException
    {
        // opens the connect screen, which asks for the server address and only
        // moves on to the login screen once the connection is established
        scene = new Scene(loadFXML("connect"), 640, 480);
        stage.setScene(scene);
        stage.setTitle("HSTS - High School Testing System");
        for (String size : ICON_SIZES) {
            stage.getIcons().add(new Image(App.class.getResourceAsStream("images/hsts-icon-" + size + ".png")));
        }
        stage.show();
    }

    // Switches to another screen by replacing the scene's contents. Pass the FXML file's
    // name without the ".fxml" ending, e.g. setRoot("login"). This is how every screen
    // change in the application happens.
    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    // Loads one FXML file from this package and returns its CHANGE_ME node. Loading also
    // creates the screen's controller and runs its initialize() method.
    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    // Runs when the window is closed. Tells the server the user is leaving so it can clear
    // their login flag, then closes the connection. The short pause gives the message time
    // to reach the server before the socket is shut. Errors are only logged, because
    // shutdown must continue whatever happens.
    @Override
	public void stop() throws Exception {
		// TODO Auto-generated method stub

        // getClientIfExists, not getClient: quitting from the connect screen must not
        // create a connection just to close it.
        SimpleClient client = SimpleClient.getClientIfExists();
        if (client != null && client.isConnected()) {
            try {

                if (UserControl.getInstance().getLoggedInUser() != null) {
                    int currentUserId = UserControl.getInstance().getLoggedInUser().getUserID();

                    client.sendToServer(new Message("CLIENT_DISCONNECTING", currentUserId));
                    Thread.sleep(100);
                }
            } catch (IOException | InterruptedException e) {
                System.err.println("Could not notify server: " + e.getMessage());
            }
            client.closeConnection();
        }
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
		super.stop();
	}
    


	// Starts the JavaFX runtime, which then calls start().
	public static void main(String[] args) {
        launch();
    }
}

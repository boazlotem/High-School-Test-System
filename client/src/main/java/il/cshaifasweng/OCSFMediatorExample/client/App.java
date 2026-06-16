package il.cshaifasweng.OCSFMediatorExample.client;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.stage.Stage;
import java.io.IOException;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;

public class App extends Application {

    private static Scene scene;
    private SimpleClient client;

    @Override
    public void start(Stage stage) throws IOException
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
    	client = SimpleClient.getClient();
        // creates a connection to the server and opens the login screen
    	client.openConnection();
        scene = new Scene(loadFXML("login"), 640, 480);
        stage.setScene(scene);
        stage.show();
    }

    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static FXMLLoader setRootWithLoader(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        Parent CHANGE_ME = fxmlLoader.load();
        scene.setRoot(CHANGE_ME); // changes the scene's CHANGE_ME to the new FXML's CHANGE_ME
        return fxmlLoader;   // returns the loader so we can access its controller
    }

    @Override
	public void stop() throws Exception {
		// TODO Auto-generated method stub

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
    
    @Subscribe
    public void onWarningEvent(WarningEvent event) {
    	Platform.runLater(() -> {
    		Alert alert = new Alert(AlertType.WARNING,
        			String.format("Message: %s\nTimestamp: %s\n",
        					event.getWarning().getMessage(),
        					event.getWarning().getTime().toString())
        	);
        	alert.show();
    	});
    }
	public static void main(String[] args) {
        launch();
    }
}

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

public class App extends Application {

    private static Scene scene;

    private static final String[] ICON_SIZES = {"16", "32", "64", "128", "256", "512"};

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

    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    @Override
	public void stop() throws Exception {
		// TODO Auto-generated method stub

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
    


	public static void main(String[] args) {
        launch();
    }
}

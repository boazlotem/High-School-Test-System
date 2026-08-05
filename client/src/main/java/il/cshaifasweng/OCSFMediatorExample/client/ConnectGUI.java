package il.cshaifasweng.OCSFMediatorExample.client;

import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import java.io.IOException;
import java.util.prefs.Preferences;

// The first screen the user sees. It asks where the server is, opens the connection, and
// only moves on to the login screen once that has worked.
// The address is remembered between runs, so it usually just needs confirming.
public class ConnectGUI {

    @FXML private TextField ipField;
    @FXML private TextField portField;
    @FXML private Button connectBtn;
    @FXML private Label statusLabel;

    private static final int DEFAULT_PORT = 3000;
    // Keys under which the last working address is remembered between runs.
    private static final String HOST_PREF_KEY = "serverHost";
    private static final String PORT_PREF_KEY = "serverPort";

    // Small per-user store the operating system provides; no file of our own is needed.
    private final Preferences prefs = Preferences.userNodeForPackage(ConnectGUI.class);

    // Runs when the screen loads. Fills in the last address that worked and makes Connect
    // the default button, so pressing Enter connects.
    @FXML
    public void initialize() {
        // pre-fill with the last address we connected to successfully
        ipField.setText(prefs.get(HOST_PREF_KEY, "localhost"));
        portField.setText(String.valueOf(prefs.getInt(PORT_PREF_KEY, DEFAULT_PORT)));
        connectBtn.setDefaultButton(true);
    }

    // Checks what was typed and tries to connect. The connection is opened on a background
    // thread so the window does not freeze while it waits, and the address is only
    // remembered once it has actually worked.
    // On success it moves to the login screen; on failure it says so and lets the user try
    // again.
    @FXML
    void connectAction(ActionEvent event)
    {
        String ip = ipField.getText().trim();
        String portText = portField.getText().trim();

        if (ip.isEmpty())
        {
            showError("Please enter the server IP address.");
            return;
        }

        // an empty port falls back to the default rather than blocking the user
        int port = DEFAULT_PORT;
        if (!portText.isEmpty())
        {
            try
            {
                port = Integer.parseInt(portText);
            }
            catch (NumberFormatException e)
            {
                showError("Port must be a number.");
                return;
            }

            if (port < 1 || port > 65535)
            {
                showError("Port must be between 1 and 65535.");
                return;
            }
        }

        final int serverPort = port;
        setBusy(true);

        Task<Void> connectTask = new Task<>() {
            // Runs on a background thread, so the window stays responsive while the connection is attempted.
            @Override
            protected Void call() throws Exception {
                // no pre-flight probe here: OCSF's ConnectionToClient blocks reading a
                // serialization header, so a bare connect-then-close kills the server's
                // listener thread. the only socket we open must be the real one.
                SimpleClient.configure(ip, serverPort);
                SimpleClient.getClient().openConnection();
                return null;
            }
        };

        // both handlers run on the JavaFX thread
        connectTask.setOnSucceeded(e -> {
            prefs.put(HOST_PREF_KEY, ip);
            prefs.putInt(PORT_PREF_KEY, serverPort);
            try {
                App.setRoot("login");
            } catch (IOException ex) {
                setBusy(false);
                showError("Connected, but the login screen could not be loaded.");
            }
        });

        connectTask.setOnFailed(e -> {
            setBusy(false);
            showError("Could not connect to " + ip + ":" + serverPort + ". Check the address and that the server is running.");
        });

        // A daemon thread, so a connection attempt still running cannot keep the
        // application alive after the window is closed.
        Thread connectThread = new Thread(connectTask);
        connectThread.setDaemon(true);
        connectThread.start();
    }

    // Locks the fields and the button while a connection attempt is in flight, so the user
    // cannot start a second one, and shows "Connecting...".
    private void setBusy(boolean busy) {
        connectBtn.setDisable(busy);
        ipField.setDisable(busy);
        portField.setDisable(busy);
        if (busy) {
            statusLabel.getStyleClass().setAll("text-muted", "text-small");
            statusLabel.setText("Connecting...");
        }
    }

    // Shows a message in red on the status line. setAll replaces the styles rather than
    // adding to them, so an earlier message's colour cannot linger.
    private void showError(String message) {
        statusLabel.getStyleClass().setAll("text-danger", "text-small", "text-strong");
        statusLabel.setText(message);
    }
}
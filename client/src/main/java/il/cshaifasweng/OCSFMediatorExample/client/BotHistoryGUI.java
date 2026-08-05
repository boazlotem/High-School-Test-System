package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Bot;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.util.List;

// Read-only pop-up that shows every question one bot has been asked (all students' "user" turns),
// oldest first. Opened from the teacher's Bot Creation screen.
public class BotHistoryGUI {

    @FXML
    private Label headerLabel;

    @FXML
    private ListView<String> questionsList;

    private Bot bot;

    // Runs when the window loads: subscribes to the EventBus and sets the message shown
    // while the list is empty. The bot itself arrives later, through setBot.
    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        questionsList.setPlaceholder(new Label("This bot hasn't been asked anything yet."));
    }

    // Tells the window which bot it represents, then loads that bot's questions.
    public void setBot(Bot bot) {
        this.bot = bot;
        headerLabel.setText("Bot History - " + bot.getBotName());
        TeacherControl.getInstance().requestBotHistory(bot.getBotID());
    }

    // Handles the server's replies for this window.
    // BOT_HISTORY - carries the bot ID and its questions as a two-item array; the list is
    //   filled only when the reply is for this window's bot.
    // SERVER_ERROR - shows a warning pop-up.
    @Subscribe
    public void onServerMessage(Message message) {
        String command = message.getCommand();
        switch (command) {
            case "BOT_HISTORY":
                Object[] payload = (Object[]) message.getData();
                int botID = (int) payload[0];
                List<String> questions = (List<String>) payload[1];
                // EventBus broadcasts to every open window; only take the reply for this bot.
                if (bot != null && botID != bot.getBotID()) {
                    break;
                }
                Platform.runLater(() -> questionsList.getItems().setAll(questions));
                break;
            case "SERVER_ERROR":
                Platform.runLater(() -> showAlert("Could not load the bot's history. Please try again."));
                break;
        }
    }

    // Unregisters from the EventBus; called when the window is closed.
    public void cleanup() {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
    }

    // Shows a warning pop-up and waits for it to be dismissed.
    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Bot History");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
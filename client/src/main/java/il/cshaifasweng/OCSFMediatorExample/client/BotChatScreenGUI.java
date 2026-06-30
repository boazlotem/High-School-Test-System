package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Bot;
import il.cshaifasweng.OCSFMediatorExample.entities.ChatMessage;
import il.cshaifasweng.OCSFMediatorExample.entities.ChatRequest;
import il.cshaifasweng.OCSFMediatorExample.entities.ChatResponse;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.List;

public class BotChatScreenGUI {

    @FXML
    private Label headerLabel;

    @FXML
    private ScrollPane chatScroll;

    @FXML
    private VBox messageContainer;

    @FXML
    private TextField inputField;

    @FXML
    private Button sendBtn;

    private Bot bot;

    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
    }

    // Called by the opener (StudentBotSelectionGUI) to tell the chat which bot it talks to.
    public void setBot(Bot bot) {
        this.bot = bot;
        if (bot != null) {
            headerLabel.setText("Chat with " + bot.getBotName());
            // Load any saved conversation with this bot so it survives close/reopen and logout.
            try {
                SimpleClient.getClient().sendToServer(new Message("GET_CHAT_HISTORY", bot.getBotID()));
            } catch (IOException e) {
                System.err.println("Could not request chat history: " + e.getMessage());
            }
        }
    }

    @FXML
    void handleSend(ActionEvent event) {
        String text = inputField.getText();
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        if (bot == null || SimpleClient.getClient() == null) {
            return;
        }

        addMessage(text.trim(), true);
        inputField.clear();

        try {
            ChatRequest request = new ChatRequest(bot.getBotID(), bot.getBotCourse(), text.trim());
            SimpleClient.getClient().sendToServer(new Message("CHAT_MESSAGE", request));
        } catch (IOException e) {
            addMessage("(Could not reach the server.)", false);
        }
    }


    // Receives the response from Gemini
    @Subscribe
    public void onServerMessage(Message message) {
        // The saved conversation, sent when the window opens. Render it before any new replies.
        if ("CHAT_HISTORY".equals(message.getCommand())) {
            @SuppressWarnings("unchecked")
            List<ChatMessage> history = (List<ChatMessage>) message.getData();
            Platform.runLater(() -> {
                for (ChatMessage m : history) {
                    // The EventBus broadcasts to every open chat window; keep only this bot's turns.
                    if (bot != null && m.getBotID() == bot.getBotID()) {
                        addMessage(m.getContent(), "user".equals(m.getRole()));
                    }
                }
            });
            return;
        }
        if (!"CHAT_REPLY".equals(message.getCommand())) {
            return;
        }
        // Casts the data to ChatResponse
        ChatResponse response = (ChatResponse) message.getData();

        // because the EventBus broadcasts to every open chat window,
        // each window only reacts to the reply whose botID matches its own bot.
        // This is what keeps replies from landing in the wrong window when multiple chats are open
        if (bot == null || response.getBotID() != bot.getBotID()) {
            return;
        }
        // Calling addMessage with "false" so the chat bubble will be left-aligned and gray
        Platform.runLater(() -> addMessage(response.getReplyText(), false));
    }

    // Called when the chat window is closed, so we stop receiving EventBus messages.
    public void cleanup() {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
    }

    // Adds a chat bubble. fromUser = true → right-aligned blue; false → left-aligned gray.
    private void addMessage(String text, boolean fromUser) {
        Label bubble = new Label(text);
        bubble.setWrapText(true);
        bubble.setMaxWidth(280);
        bubble.setStyle(fromUser
                ? "-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 8 12; -fx-background-radius: 12;"
                : "-fx-background-color: #dfe4ea; -fx-text-fill: #2c3e50; -fx-padding: 8 12; -fx-background-radius: 12;");

        HBox row = new HBox(bubble);
        row.setAlignment(fromUser ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        messageContainer.getChildren().add(row);

        // Keep the latest message in view.
        chatScroll.layout();
        chatScroll.setVvalue(1.0);
    }
}
package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Bot;
import il.cshaifasweng.OCSFMediatorExample.entities.ChatMessage;
import il.cshaifasweng.OCSFMediatorExample.entities.ChatRequest;
import il.cshaifasweng.OCSFMediatorExample.entities.ChatResponse;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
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
import javafx.stage.Stage;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.util.List;

// One chat window with one study bot, opened as a pop-up from the bot selection screen.
// Several can be open at once, and because the EventBus broadcasts to all of them, every
// handler here checks the bot ID before acting on a message.
// The window closes itself when the bot is switched off or deleted, or when the student
// starts an exam.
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

    // Runs when the window loads and subscribes to the EventBus. The bot itself arrives
    // later, through setBot.
    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
    }

    // Called by the opener (StudentBotSelectionGUI) to tell the chat which bot it talks to.
    // Sends a chat history request to the server, receives it in the onServerMessage method.
    public void setBot(Bot bot) {
        this.bot = bot;
        if (bot != null) {
            headerLabel.setText("Chat with " + bot.getBotName());
            // Load any saved conversation with this bot so it survives close/reopen and logout.
            StudentControl.getInstance().requestChatHistory(bot.getBotID());
        }
    }

    // Called when the user presses the button to send a message to the chat
    @FXML
    void handleSend(ActionEvent event) {
        String text = inputField.getText();
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        if (bot == null || SimpleClient.getClient() == null) {
            return;
        }
        // No study bot while the student is taking an exam (activeExam is set on start, cleared on
        // submit). EXAM_STARTED already closes this window; this covers the gap between the two.
        Student student = StudentControl.getInstance().getLoggedInStudent();
        if (student != null && student.getActiveExam() != null) {
            closeWindow();
            return;   // don't echo, don't send
        }
        // Adds a blue chat bubble for the user's text
        addMessage(text.trim(), true);
        inputField.clear();

        ChatRequest request = new ChatRequest(bot.getBotID(), bot.getBotCourse(), text.trim());
        StudentControl.getInstance().sendChatMessage(request);
    }


    // Receives the response from Gemini
    @Subscribe
    public void onServerMessage(Message message) {
        // The bot was disabled or deleted by a teacher (pushed), or we tried to send to one
        // (replied). Either way this window can never work again, so close it.
        if ("BOT_UNAVAILABLE".equals(message.getCommand())) {
            int unavailableBotID = (int) message.getData();
            // The EventBus broadcasts to every open chat window; only the affected one closes.
            if (bot != null && unavailableBotID == bot.getBotID()) {
                Platform.runLater(this::closeWindow);
            }
            return;
        }
        // The student just started an exam - no bot may stay open, whichever bot it is.
        if ("EXAM_STARTED".equals(message.getCommand())) {
            Platform.runLater(this::closeWindow);
            return;
        }
        // The saved conversation, sent when the window opens. Render it before any new replies.
        if ("CHAT_HISTORY".equals(message.getCommand())) {
            @SuppressWarnings("unchecked")
            List<ChatMessage> history = (List<ChatMessage>) message.getData();
            Platform.runLater(() -> {
                for (ChatMessage m : history) {
                    // The EventBus broadcasts to every open chat window, so we need to keep only this bot's turns.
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
        // If we got "CHAT_REPLY" command, casts the data to ChatResponse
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

    // Shuts this window down by itself (bot disabled/deleted, or an exam started). Stage.close()
    // does NOT fire setOnCloseRequest, so the cleanup() the opener wired there never runs on this
    // path - unregister here or this controller keeps handling messages for a dead window.
    private void closeWindow() {
        cleanup();
        Stage stage = (Stage) inputField.getScene().getWindow();
        stage.close();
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
        bubble.getStyleClass().addAll("chat-bubble", fromUser ? "chat-bubble-user" : "chat-bubble-bot");

        HBox row = new HBox(bubble);
        row.setAlignment(fromUser ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        messageContainer.getChildren().add(row);

        // Keep the latest message in view.
        chatScroll.layout();
        chatScroll.setVvalue(1.0);
    }
}
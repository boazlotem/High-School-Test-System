package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Bot;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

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

    // Called by the opener (BotCreationScreenGUI) to tell the chat which bot it talks to.
    public void setBot(Bot bot) {
        this.bot = bot;
        if (bot != null) {
            headerLabel.setText("Chat with " + bot.getBotName());
        }
    }

    @FXML
    void handleSend(ActionEvent event) {
        String text = inputField.getText();
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        addMessage(text.trim(), true);
        inputField.clear();
        // TODO: send the message to the server and display the bot's reply.
    }

    // Adds a chat bubble. fromUser = true → right-aligned blue; false → left-aligned grey.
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
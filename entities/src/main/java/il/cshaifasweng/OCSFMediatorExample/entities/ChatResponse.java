package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;

// Payload sent from the server back to the client carrying the bot's reply.
// botID lets each open chat window decide whether the reply is meant for it.
public class ChatResponse implements Serializable
{
    private static final long serialVersionUID = 1L;

    private int botID;
    private String replyText;

    // Empty constructor needed for deserialization.
    public ChatResponse() {}

    // Bundles the bot's reply with the ID of the bot that produced it.
    public ChatResponse(int _botID, String _replyText)
    {
        this.botID = _botID;
        this.replyText = _replyText;
    }

    // Returns which bot replied, so an open chat window can tell if this is for it.
    public int getBotID() {
        return botID;
    }

    // Returns the bot's answer. On failure the server puts a friendly error message here
    // rather than leaving it empty, so there is always something to show.
    public String getReplyText() {
        return replyText;
    }

    // Sets which bot produced this reply.
    public void setBotID(int botID) {
        this.botID = botID;
    }

    // Sets the reply text.
    public void setReplyText(String replyText) {
        this.replyText = replyText;
    }
}
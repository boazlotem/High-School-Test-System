package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;

// Payload sent from the server back to the client carrying the bot's reply.
// botID lets each open chat window decide whether the reply is meant for it.
public class ChatResponse implements Serializable
{
    private static final long serialVersionUID = 1L;

    private int botID;
    private String replyText;

    public ChatResponse() {}

    public ChatResponse(int _botID, String _replyText)
    {
        this.botID = _botID;
        this.replyText = _replyText;
    }

    public int getBotID() {
        return botID;
    }

    public String getReplyText() {
        return replyText;
    }

    public void setBotID(int botID) {
        this.botID = botID;
    }

    public void setReplyText(String replyText) {
        this.replyText = replyText;
    }
}
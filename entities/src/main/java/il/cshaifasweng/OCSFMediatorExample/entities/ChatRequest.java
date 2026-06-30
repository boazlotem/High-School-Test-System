package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;

// Payload sent from the client to the server when a user sends a chat message to a bot.
public class ChatRequest implements Serializable
{
    private static final long serialVersionUID = 1L;

    private int botID; // So we will know which bot is being chatted with
    private String courseID;
    private String userText;

    public ChatRequest() {}

    public ChatRequest(int _botID, String _courseID, String _userText)
    {
        this.botID = _botID;
        this.courseID = _courseID;
        this.userText = _userText;
    }

    public int getBotID() {
        return botID;
    }

    public String getCourseID() {
        return courseID;
    }

    public String getUserText() {
        return userText;
    }

    public void setBotID(int botID) {
        this.botID = botID;
    }

    public void setCourseID(String courseID) {
        this.courseID = courseID;
    }

    public void setUserText(String userText) {
        this.userText = userText;
    }
}
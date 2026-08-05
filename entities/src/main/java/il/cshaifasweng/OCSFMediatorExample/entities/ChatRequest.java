package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;

// Payload sent from the client to the server when a user sends a chat message to a bot.
public class ChatRequest implements Serializable
{
    private static final long serialVersionUID = 1L;

    private int botID; // So we will know which bot is being chatted with
    private String courseID;
    private String userText;

    // Empty constructor needed for deserialization.
    public ChatRequest() {}

    // Bundles one outgoing chat message with the bot and course it is aimed at.
    public ChatRequest(int _botID, String _courseID, String _userText)
    {
        this.botID = _botID;
        this.courseID = _courseID;
        this.userText = _userText;
    }

    // Returns the bot being chatted with.
    public int getBotID() {
        return botID;
    }

    // Returns the course, which the server turns into a name to frame the bot's prompt.
    public String getCourseID() {
        return courseID;
    }

    // Returns what the user typed.
    public String getUserText() {
        return userText;
    }

    // Sets the bot being chatted with.
    public void setBotID(int botID) {
        this.botID = botID;
    }

    // Sets the course this question is about.
    public void setCourseID(String courseID) {
        this.courseID = courseID;
    }

    // Sets the message text being sent to the bot.
    public void setUserText(String userText) {
        this.userText = userText;
    }
}
package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;

// One persisted chat turn. A conversation is all rows that share the same
// botID + studentID, ordered by id. Crosses the wire in CHAT_HISTORY, so it is Serializable.
@Entity
@Table(name = "chat_messages")
public class ChatMessage implements Serializable
{
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private int botID;      // which bot this turn belongs to
    private int studentID;  // the chatter's User.getUserID()
    private String role;    // Gemini's role names, verbatim: "user" or "model"

    @Column(columnDefinition = "TEXT")
    private String content; // the message text (replies can be long)

    private long timestamp; // creation time; ordering/display aid

    // Empty constructor required by Hibernate; not meant for application code.
    public ChatMessage() {}

    // Records one chat turn and stamps it with the current time.
    public ChatMessage(int _botID, int _studentID, String _role, String _content)
    {
        this.botID = _botID;
        this.studentID = _studentID;
        this.role = _role;
        this.content = _content;
        this.timestamp = System.currentTimeMillis();
    }

    // Returns the database ID, which also gives the turns their order.
    public int getId() {
        return id;
    }

    // Returns the bot this turn was addressed to.
    public int getBotID() {
        return botID;
    }

    // Returns the student who is having this conversation.
    public int getStudentID() {
        return studentID;
    }

    // Returns who spoke: "user" for the student, "model" for the bot. These are Gemini's
    // own role names, so they can be passed straight through when replaying history.
    public String getRole() {
        return role;
    }

    // Returns the text of this turn.
    public String getContent() {
        return content;
    }

    // Returns when this turn was created, in milliseconds since the epoch.
    public long getTimestamp() {
        return timestamp;
    }

    // Sets the database ID directly.
    public void setId(int id) {
        this.id = id;
    }

    // Sets the bot this turn was addressed to.
    public void setBotID(int botID) {
        this.botID = botID;
    }

    // Sets the student having this conversation.
    public void setStudentID(int studentID) {
        this.studentID = studentID;
    }

    // Sets who spoke. Use only "user" or "model", the names Gemini expects.
    public void setRole(String role) {
        this.role = role;
    }

    // Sets the text of this turn.
    public void setContent(String content) {
        this.content = content;
    }

    // Sets when this turn was created, in milliseconds since the epoch.
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
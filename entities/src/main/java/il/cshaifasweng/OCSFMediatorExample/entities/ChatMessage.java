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

    public ChatMessage() {}

    public ChatMessage(int _botID, int _studentID, String _role, String _content)
    {
        this.botID = _botID;
        this.studentID = _studentID;
        this.role = _role;
        this.content = _content;
        this.timestamp = System.currentTimeMillis();
    }

    public int getId() {
        return id;
    }

    public int getBotID() {
        return botID;
    }

    public int getStudentID() {
        return studentID;
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setBotID(int botID) {
        this.botID = botID;
    }

    public void setStudentID(int studentID) {
        this.studentID = studentID;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "bots")
// A study bot a teacher sets up for one of their courses. Students pick a bot and chat
// with it, and its answers are grounded in the Material files uploaded against its botID.
public class Bot implements Serializable
{
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int botID;
    // Display name students see when choosing a bot.
    private String botName;
    // The course this bot answers questions about.
    private String botCourse;
    // True when the bot is switched on and students may chat with it.
    private boolean botStatus;
    // The teacher who created and owns this bot.
    private int teacherID;

    // Empty constructor required by Hibernate; not meant for application code.
    public Bot() {}

    // Creates a bot for one course. The ID is left to the database to generate on save.
    public Bot(String _botName, String _botCourse, boolean _botStatus, int _teacherID)
    {
        this.botName = _botName;
        this.botCourse = _botCourse;
        this.botStatus = _botStatus;
        this.teacherID = _teacherID;
    }

    // Returns the database-generated ID, used to tie chat messages and materials to
    // this bot.
    public int getBotID() {
        return botID;
    }

    // Returns the name students see when choosing a bot.
    public String getBotName(){
        return botName;
    }

    // Returns the course this bot answers questions about.
    public String getBotCourse() {
        return botCourse;
    }

    // True when the bot is switched on and students may chat with it.
    public boolean getBotStatus() {
        return botStatus;
    }

    // Returns the ID of the teacher who owns this bot.
    public int getTeacherID() {
        return teacherID;
    }


    // Sets the bot's ID directly.
    public void setBotID(int botID) {
        this.botID = botID;
    }

    // Sets the name students see when choosing a bot.
    public void setBotName(String botName) {
        this.botName = botName;
    }

    // Sets the course this bot answers questions about.
    public void setBotCourse(String botCourse) {
        this.botCourse = botCourse;
    }

    // Switches the bot on or off for students.
    public void setBotStatus(boolean botStatus) {
        this.botStatus = botStatus;
    }

    // Sets the ID of the teacher who owns this bot.
    public void setTeacherID(int teacherID) {
        this.teacherID = teacherID;
    }
}
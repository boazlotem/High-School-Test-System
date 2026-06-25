package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "bots")
public class Bot implements Serializable
{
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int botID;
    private String botName;
    private String botCourse;
    private boolean botStatus;
    private int teacherID;

    public Bot() {}

    public Bot(String _botName, String _botCourse, boolean _botStatus, int _teacherID)
    {
        this.botName = _botName;
        this.botCourse = _botCourse;
        this.botStatus = _botStatus;
        this.teacherID = _teacherID;
    }

    public int getBotID() {
        return botID;
    }

    public String getBotName(){
        return botName;
    }

    public String getBotCourse() {
        return botCourse;
    }

    public boolean getBotStatus() {
        return botStatus;
    }

    public int getTeacherID() {
        return teacherID;
    }


    public void setBotID(int botID) {
        this.botID = botID;
    }

    public void setBotName(String botName) {
        this.botName = botName;
    }

    public void setBotCourse(String botCourse) {
        this.botCourse = botCourse;
    }

    public void setBotStatus(boolean botStatus) {
        this.botStatus = botStatus;
    }

    public void setTeacherID(int teacherID) {
        this.teacherID = teacherID;
    }
}
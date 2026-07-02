package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;

// One uploaded course-material file attached to a bot. All the materials for a bot share the
// same botID (no FKs, like ChatMessage). Crosses the wire in MATERIALS_LIST, so it is
// Serializable. When listed to the client the heavy `content` text is stripped out.
@Entity
@Table(name = "materials")
public class Material implements Serializable
{
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private int botID;        // which bot this material belongs to
    private String fileName;  // original file name (shown to the teacher)

    @Column(columnDefinition = "LONGTEXT")
    private String content;   // text extracted from the PDF (can be large)

    private long timestamp;   // creation time; ordering/display aid

    public Material() {}

    public Material(int _botID, String _fileName, String _content)
    {
        this.botID = _botID;
        this.fileName = _fileName;
        this.content = _content;
        this.timestamp = System.currentTimeMillis();
    }

    public int getId() {
        return id;
    }

    public int getBotID() {
        return botID;
    }

    public String getFileName() {
        return fileName;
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

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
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

    // Empty constructor required by Hibernate; not meant for application code.
    public Material() {}

    // Stores one uploaded file's extracted text and stamps it with the current time.
    public Material(int _botID, String _fileName, String _content)
    {
        this.botID = _botID;
        this.fileName = _fileName;
        this.content = _content;
        this.timestamp = System.currentTimeMillis();
    }

    // Returns the database-generated ID of this material.
    public int getId() {
        return id;
    }

    // Returns the bot this material belongs to.
    public int getBotID() {
        return botID;
    }

    // Returns the file's original name, shown to the teacher.
    public String getFileName() {
        return fileName;
    }

    // Returns the text pulled out of the uploaded file. This is what gets fed to the bot,
    // and it is deliberately left out when materials are listed to the client.
    public String getContent() {
        return content;
    }

    // Returns when the file was uploaded, in milliseconds since the epoch.
    public long getTimestamp() {
        return timestamp;
    }

    // Sets the database ID directly.
    public void setId(int id) {
        this.id = id;
    }

    // Sets the bot this material belongs to.
    public void setBotID(int botID) {
        this.botID = botID;
    }

    // Sets the file's original name.
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    // Sets the extracted text. Set it to null to send a lightweight copy to the client.
    public void setContent(String content) {
        this.content = content;
    }

    // Sets when the file was uploaded, in milliseconds since the epoch.
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
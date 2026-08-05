package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;

// The envelope for everything sent between client and server. The command names the
// action ("LOGIN_REQUEST", "QUESTIONS_LIST", ...) and data carries whatever that command
// needs. Because data is a plain Object, anything put inside must also be serializable.
public class Message implements Serializable
{
    private static final long serialVersionUID = 1L;
    private String command;
    private Object data;
    // Empty constructor needed for deserialization.
    public Message() {
    }
    // Creates a message that is only a command, with nothing attached.
    public Message(String command)
    {
        this.command = command;
        this.data = null;
    }

    // Creates a command together with the data it carries.
    public Message(String command, Object data)
    {
        this.command = command;
        this.data = data;
    }

    // Returns the command name, which the receiver switches on to decide what to do.
    public String getCommand() {
        return command;
    }

    // Sets the command name.
    public void setCommand(String command) {
        this.command = command;
    }

    // Returns the attached data. The caller must cast it to the type that matches the
    // command, and it may be null.
    public Object getData() {
        return data;
    }

    // Sets the attached data.
    public void setData(Object data) {
        this.data = data;
    }

    // Readable description for logging. Prints only the data's type, not its contents,
    // to keep the log short.
    @Override
    public String toString()
    {
        return "Message{" +
                "command='" + command + '\'' +
                ", data=" + (data != null ? data.getClass().getSimpleName() : "null") +
                '}';
    }
}
package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.*;
import java.io.Serializable;
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "role", discriminatorType = DiscriminatorType.STRING)

// Base class for everyone who can log in. Stored in a single "users" table, where the
// "role" column tells Hibernate which subclass to build (Teacher, Student, CourseHead,
// Principal). Sent to the client on login, so it must stay serializable.
public class User implements Serializable
{
    private static final long serialVersionUID = 1L;
    @Id
    private int userID;
    private String userName;
    private String password;
    private String personalName;
    private Boolean isLoggedIn;

    // Empty constructor required by Hibernate; not meant for application code.
    public User() {
    }

    // Creates a new user. New users always start logged out.
    public User(int userID, String userName, String password, String personalName) {
        this.userID = userID;
        this.userName = userName;
        this.password = password;
        this.personalName = personalName;
        this.isLoggedIn = false;
    }
    // Returns the user's database ID.
    public int getUserID()
    {
        return userID;
    }
    // Returns the name typed at the login screen.
    public String getUserName()
    {
        return userName;
    }
    // Returns the user's password.
    public String getPassword()
    {
        return password;
    }
    // Returns the user's real name, shown in the interface.
    public String getPersonalName()
    {
        return personalName;
    }
    // True while this user has an open session. The server uses it to block a second
    // login with the same account (the ALREADY_LOGGED_IN response).
    public Boolean getIsLoggedIn()
    {
        return isLoggedIn;
    }
    // Marks the user as logged in or logged out.
    public void setIsLoggedIn(Boolean isLoggedIn)
    {
        this.isLoggedIn = isLoggedIn;
    }
}

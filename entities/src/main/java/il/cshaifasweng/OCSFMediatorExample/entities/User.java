package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.*;
import java.io.Serializable;
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "role", discriminatorType = DiscriminatorType.STRING)

public class User implements Serializable
{
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int userID;
    private String userName;
    private String password;
    private String personalName;
    private Boolean isLoggedIn;

    public User() {
    }

    public User(int userID, String userName, String password, String personalName) {
        this.userID = userID;
        this.userName = userName;
        this.password = password;
        this.personalName = personalName;
        this.isLoggedIn = false;
    }
    public int getUserID()
    {
        return userID;
    }
    public String getUserName()
    {
        return userName;
    }
    public String getPassword()
    {
        return password;
    }
    public String getPersonalName()
    {
        return personalName;
    }
    public Boolean getIsLoggedIn()
    {
        return isLoggedIn;
    }
    public void setIsLoggedIn(Boolean isLoggedIn)
    {
        this.isLoggedIn = isLoggedIn;
    }
}

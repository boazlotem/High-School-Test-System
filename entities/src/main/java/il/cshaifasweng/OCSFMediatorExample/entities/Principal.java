package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;
import java.io.Serializable;


@Entity
@DiscriminatorValue("Principal")
// The school principal. Has read-only access across all courses: browsing questions and
// exams, and viewing grade statistics. Holds no extra fields beyond a plain user.
public class Principal extends User implements Serializable {

    private static final long serialVersionUID = 1L;

    // Empty constructor required by Hibernate; not meant for application code.
    public Principal() {}

    // Creates a principal account.
    public Principal(int userID, String userName, String password, String personalName)
    {
        super(userID, userName, password, personalName);
    }

    // Readable description used when printing or debugging.
    @Override
    public String toString()
    {
        return "Principal: " + getPersonalName() + " (Username: " + getUserName() + ")";
    }
}

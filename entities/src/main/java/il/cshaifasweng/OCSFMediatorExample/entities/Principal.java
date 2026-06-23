package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;
import java.io.Serializable;


@Entity
@DiscriminatorValue("Principal")
public class Principal extends User implements Serializable {

    private static final long serialVersionUID = 1L;

    public Principal() {}

    public Principal(int userID, String userName, String password, String personalName)
    {
        super(userID, userName, password, personalName);
    }

    @Override
    public String toString()
    {
        return "Principal: " + getPersonalName() + " (Username: " + getUserName() + ")";
    }
}

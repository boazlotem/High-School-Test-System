package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;

@Entity
@DiscriminatorValue("Teacher")
public class Teacher extends User
{
    public Teacher() {
    }

    public Teacher(int userID, String userName, String password, String personalName) {
        super(userID, userName, password, personalName);
    }
}


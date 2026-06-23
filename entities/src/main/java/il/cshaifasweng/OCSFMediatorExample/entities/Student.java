package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;
import java.io.Serializable;

@Entity
@DiscriminatorValue("Student")
public class Student extends User implements Serializable {

    private static final long serialVersionUID = 1L;

    public Student() {
    }

    public Student(int userID, String userName, String password, String personalName) {
        super(userID, userName, password, personalName);
    }
}
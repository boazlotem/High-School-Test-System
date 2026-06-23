package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
@DiscriminatorValue("CourseHead")
public class CourseHead extends User
{
    @Id
    private static final long serialVersionUID = 1L;
    private int CourseHeadId;

    public CourseHead(int userID, String userName, String password, String personalName)
    {
        super(userID, userName, password, personalName);
    }

    public CourseHead() {

    }
}

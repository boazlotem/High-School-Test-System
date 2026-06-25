package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;
import java.io.Serializable;

@Entity
@DiscriminatorValue("CourseHead")
public class CourseHead extends User implements Serializable
{
    private static final long serialVersionUID = 1L;
    private String subject;

    public CourseHead(int userID, String userName, String password, String personalName, String subject)
    {
        super(userID, userName, password, personalName);
        this.subject = subject;
    }

    public CourseHead() {
    }

    //@Override
    //public User createCleanCopy() {

        //return new CourseHead(
               // this.getUserID(),
                //this.getUserName(),
                //this.getPassword(),
                //this.getPersonalName(),
                //this.getSubject()
        //);
    //}

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }
}

package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.DiscriminatorValue;
import javax.persistence.Entity;
import java.io.Serializable;

@Entity
@DiscriminatorValue("CourseHead")
// Head of a subject. Reviews exams that teachers submit and either approves or rejects
// them. Everything a course head may do is limited to their one subject.
public class CourseHead extends User implements Serializable
{
    private static final long serialVersionUID = 1L;
    // The single subject this head is responsible for. The server compares it against an
    // exam's subjectID before allowing an approve or reject.
    private String subject;

    // Creates a course head responsible for one subject.
    public CourseHead(int userID, String userName, String password, String personalName, String subject)
    {
        super(userID, userName, password, personalName);
        this.subject = subject;
    }

    // Empty constructor required by Hibernate; not meant for application code.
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

    // Returns the subject this head is responsible for.
    public String getSubject() {
        return subject;
    }

    // Sets the subject this head is responsible for.
    public void setSubject(String subject) {
        this.subject = subject;
    }
}

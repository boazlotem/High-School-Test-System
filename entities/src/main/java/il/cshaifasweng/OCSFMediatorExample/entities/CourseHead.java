package il.cshaifasweng.OCSFMediatorExample.entities;

public class CourseHead extends User
{
    private static final long serialVersionUID = 1L;
    private int CourseHeadId;

    public CourseHead(int userID, String userName, String password, String personalName)
    {
        super(userID, userName, password, personalName);
    }
}

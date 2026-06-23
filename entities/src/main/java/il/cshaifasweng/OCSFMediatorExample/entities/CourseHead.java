package il.cshaifasweng.OCSFMediatorExample.entities;

public class CourseHead extends User
{
    private int CourseHeadId;

    public CourseHead(int userID, String userName, String password, String personalName)
    {
        super(userID, userName, password, personalName);
    }
}

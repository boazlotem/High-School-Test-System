package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Principal;
import il.cshaifasweng.OCSFMediatorExample.entities.CourseHead;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import org.hibernate.Session;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class App 
{
	private static SimpleServer server;
    public static void generateTestData()
    {
        Session session = DataManager.getSessionFactory().openSession();
        session.beginTransaction();

        try {
            Course c1=new Course("10", "Math");
            Course c2=new Course("11", "Computer Science");
            Teacher testTeacher = new Teacher(123456789, "admin", "1234", "Test");
            Principal principal = new Principal(67676767, "principal", "1234", "Test2");

            testTeacher.addCourse(c1);
            testTeacher.addCourse(c2);

            CourseHead h1 = new CourseHead(111,"Amit","1111","amiti");
            session.save(h1);

            session.save(c1);
            session.save(c2);
            session.save(testTeacher);
            session.save(principal);
            Student testStudent = new Student(987654321, "student", "1234", "Student Test");
            session.save(testStudent);

            String[] options1 = {"90 degrees", "180 degrees", "270 degrees", "360 degrees"};
            Question q1 = new Question("10", "Triangles", "Easy",
                    "What is the sum of the internal angles in a triangle?", options1, 1,"000");
            session.save(q1);

            session.getTransaction().commit();

        }
        catch (Exception e)
        {
            session.getTransaction().rollback();
            e.printStackTrace();
        }
        finally
        {
            session.close();
        }
    }

    public static void main( String[] args ) throws IOException
    {
        generateTestData();
        server = new SimpleServer(3000);
        server.listen();
    }
}

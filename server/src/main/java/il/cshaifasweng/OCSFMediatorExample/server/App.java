package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import org.hibernate.Session;
import java.io.IOException;

public class App 
{
	private static SimpleServer server;
    public static void generateTestData()
    {
        Session session = DataManager.getSessionFactory().openSession();
        session.beginTransaction();

        try {
            Teacher testTeacher = new Teacher(123456789, "admin", "1234", "Test");
            session.save(testTeacher);

            String[] options1 = {"90 degrees", "180 degrees", "270 degrees", "360 degrees"};
            Question q1 = new Question("MATH101", "Triangles", "Easy",
                    "What is the sum of the internal angles in a triangle?", options1, 1,"1");
            q1.setId("Q001");
            session.save(q1);

            session.getTransaction().commit();
            System.out.println("Test data generated successfully!");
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

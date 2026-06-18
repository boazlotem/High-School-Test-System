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
                    "What is the sum of the internal angles in a triangle?", options1, 2,"1");

            session.save(q1);


            String[] options2 = {"5", "7", "8", "9"};
            Question q2 = new Question("MATH101", "Geometry", "Medium",
            "How many sides does an octagon have?", options2, 3, "2");

            session.save(q2);

            
            String[] options3 = {"O2", "H2O", "CO2", "HO"};
            Question q3 = new Question("CHEM101", "Basic Chemistry", "Easy",
            "What is the chemical formula for water?", options3, 2, "3");
            
            session.save(q3);

            
            String[] options4 = {"int", "boolean", "String", "double"};
            Question q4 = new Question("CS101", "Programming Basics", "Easy",
                    "Which of the following is not a primitive data type in Java?", options4, 3, "4");
            session.save(q4);

            
            String[] options5 = {"Joule", "Newton", "Watt", "Pascal"};
            Question q5 = new Question("PHYS101", "Mechanics", "Medium",
                    "What is the standard unit of force?", options5, 2, "5");
        
            session.save(q5);

            
            String[] options6 = {"1776", "1789", "1812", "1914"};
            Question q6 = new Question("HIST101", "World History", "Hard",
                    "In what year did the French Revolution begin?", options6, 1, "6");
            
            session.save(q6);

            String[] options7 = {"Stack", "Queue", "Linked List", "Tree"};
            Question q7 = new Question("CS101", "Data Structures", "Medium",
                    "Which data structure follows the LIFO (Last In, First Out) principle?", options7, 1, "10");
            session.save(q7);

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

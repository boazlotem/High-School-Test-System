package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.Student;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.Configuration;
import org.hibernate.service.ServiceRegistry;

import java.util.ArrayList;
import java.util.List;

public class DataManager {
    private static SessionFactory sessionFactory;

    // This method updates the login status of a user in the database.
    // It takes the user's ID and the new login status as parameters.
    public static synchronized void updateUserLoginStatus(int userId, boolean isLoggedIn) {
        Session session = null;
        try {
            session = sessionFactory.openSession();
            session.beginTransaction();

            // get the User entity from the database using the provided userId
            User user = session.get(User.class, userId);

            if (user != null) {
                // update the user's login status
                user.setIsLoggedIn(isLoggedIn);

                session.update(user);
                session.getTransaction().commit();
            }
        } catch (Exception e) {
            if (session != null && session.getTransaction().isActive()) {
                session.getTransaction().rollback();
            }
            e.printStackTrace();
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    static SessionFactory getSessionFactory() throws HibernateException {
        if (sessionFactory == null) {
            Configuration configuration = new Configuration();
            configuration.addAnnotatedClass(User.class);
            configuration.addAnnotatedClass(Question.class);
            configuration.addAnnotatedClass(Teacher.class);
            configuration.addAnnotatedClass(Course.class);
            configuration.addAnnotatedClass(Student.class);

            ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                    .applySettings(configuration.getProperties())
                    .build();

            sessionFactory = configuration.buildSessionFactory(serviceRegistry);
        }
        return sessionFactory;
    }

    public static User verifyLogin(String username, String password) {
        User foundUser = null;

        try (Session session = getSessionFactory().openSession()) {
            foundUser = session.createQuery(
                            "FROM User WHERE userName = :userName AND password = :password", User.class)
                    .setParameter("userName", username)
                    .setParameter("password", password)
                    .uniqueResult();

        } catch (Exception e) {
            System.err.println("Error verifying login: " + e.getMessage());
        }
        return foundUser;
    }

    public static boolean saveNewQuestion(Question question) {
        boolean isSaved = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            String questionNumber=(String) session.createQuery("SELECT MAX(q.questionNumber) FROM Question q WHERE q.courseID=:courseID").setParameter("courseID", question.getCourseID()).uniqueResult();
            int num=questionNumber==null ? -1 : Integer.parseInt(questionNumber);
            num++;
            question.setQuestionNumber(String.format("%03d", num));
            question.setId(question.getCourseID()+question.getQuestionNumber());
            session.save(question);
            session.getTransaction().commit();
            isSaved = true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally {
            if (session != null) session.close();

            return isSaved;
        }
    }

    public static boolean updateQuestion(Question question) {
        boolean isUpdated = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.update(question);
            session.getTransaction().commit();
            isUpdated = true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally {
            if (session != null) session.close();

            return isUpdated;
        }
    }

    public static List<Question> getAllQuestions(List<Course> courseList) {
        List<Question> data = null;

        try (Session session = getSessionFactory().openSession())
        {List<String> courseIds = new java.util.ArrayList<>();
            for (Course c : courseList) {
                if(c!=null && c.getId()!=null)
                    courseIds.add(c.getId());
            }
            data = session.createQuery(
                    "FROM Question q WHERE q.courseID IN (:courses)", Question.class).setParameter("courses", courseIds).getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching all questions: " + e.getMessage());
        }
        return data;
    }
}

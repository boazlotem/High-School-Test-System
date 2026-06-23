package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Student;

public class StudentControl {

    private static StudentControl instance = null;
    private Student loggedInStudent;

    private StudentControl() {
    }

    public static StudentControl getInstance() {
        if (instance == null) {
            instance = new StudentControl();
        }

        return instance;
    }

    public Student getLoggedInStudent() {
        return loggedInStudent;
    }

    public void setLoggedInStudent(Student loggedInStudent) {
        this.loggedInStudent = loggedInStudent;
    }
}
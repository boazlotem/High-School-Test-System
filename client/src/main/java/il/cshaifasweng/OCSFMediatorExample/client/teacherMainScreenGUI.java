package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Teacher;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import org.greenrobot.eventbus.EventBus;

import java.io.IOException;

public class teacherMainScreenGUI
{

    @FXML
    private Button logoutBtn;

    @FXML
    private Button questionBankBtn;

    @FXML
    private Button examDashBoardBtn;

    @FXML
    private Button createBotBtn;

    @FXML
    private Button checkedExamsBtn;

    @FXML
    void logout(ActionEvent event) throws IOException {
        Teacher currentTeacher = TeacherControl.getInstance().getLoggedInTeacher();
        if (currentTeacher != null) {
            UserControl.getInstance().logout(currentTeacher.getUserID());
            TeacherControl.getInstance().setLoggedInTeacher(null);
        }

        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("login");
    }

    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        App.setRoot("questionDashBoard");

    }

    @FXML
    void handleExamDashBoard(ActionEvent event) throws IOException {
        App.setRoot("examDashBoard");
    }

    @FXML
    void handleCreateBot(ActionEvent event) throws IOException {
        App.setRoot("botCreationScreen");
    }
    @FXML
    void handleCheckedExams(ActionEvent event) throws IOException {
        App.setRoot("checkedExamsDashBoard");

    }

}

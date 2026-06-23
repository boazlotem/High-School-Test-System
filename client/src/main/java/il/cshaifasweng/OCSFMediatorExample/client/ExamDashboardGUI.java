package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Course;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import org.greenrobot.eventbus.EventBus;

public class ExamDashboardGUI {

    @FXML
    private Button logoutBtn;

    @FXML
    private Button viewSpecificBtn;

    @FXML
    private Button clearFilterBtn;

    @FXML
    private TextField gradeChangeField;

    @FXML
    private Button changeGradeBtn;

    @FXML
    private Button publishBtn;


    @FXML
    private ComboBox<Course> courseFilterCombo;

    @FXML
    private ComboBox<String> statusFilterCombo;

    @FXML
    private ComboBox<String> viewModeCombo;
    @FXML
    private HBox solvedExamsActions;

    @FXML
    private TableView<Object> examsTable;

    @FXML
    private TableColumn<Object, String> examIdCol;

    @FXML
    private TableColumn<Object, String> courseCol;

    @FXML
    private TableColumn<Object, String> titleCol;

    @FXML
    private TableColumn<Object, String> durationCol;

    @FXML
    private TableColumn<Object, String> statusCol;

    @FXML
    private TableColumn<Object, String> gradeCol;
    private static ExamDashboardGUI instance;

    @FXML
    public void initialize()
    {
        instance=this;
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

    }

    public static ExamDashboardGUI getInstance()
    {
        return instance;
    }

    @FXML
    void logout(ActionEvent event) {

    }

    @FXML
    void handleManualCreate(ActionEvent event) {

    }

    @FXML
    void handleAutoCreate(ActionEvent event) {

    }

    @FXML
    void handleViewExam(ActionEvent event) {

    }

    @FXML
    void handleFilterChange(ActionEvent event) {

    }

    @FXML
    void handleViewModeChange(ActionEvent event) {

    }

    @FXML
    void clearFilters(ActionEvent event) {

    }

    @FXML
    void handleUpdateAndPublish(ActionEvent event) {

    }

    @FXML
    void handlePublish(ActionEvent event) {

    }
}

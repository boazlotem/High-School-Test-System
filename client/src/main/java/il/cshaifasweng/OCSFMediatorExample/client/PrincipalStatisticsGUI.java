package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

// Statistics Info screen. Generically drives any ReportType: it shows the filters that report
// requires, sends a ReportRequest, and renders the returned ReportResult (mean/median/percentile
// distribution) into a chart + table. New report types appear here automatically and reuse this
// same rendering with no extra UI code.
// The screen is shared by the principal and teachers: a principal picks any report and
// filter, while a teacher is shown their own report straight away with the filters hidden.
public class PrincipalStatisticsGUI
{
    // The kinds of report available. Each one decides which single filter row is shown.
    public enum ReportType{teacherReport, courseReport, studentReport};
    @FXML private ComboBox<ReportType> reportTypeCombo;
    @FXML private ComboBox<Teacher> teacherCombo;
    @FXML private ComboBox<Course> courseCombo;
    @FXML private ComboBox<Student> studentCombo;
    @FXML private HBox teacherRow;
    @FXML private HBox courseRow;
    @FXML private HBox studentRow;
    @FXML private Button generateBtn;
    @FXML private Button backBtn;
    @FXML private Label statusLabel;
    @FXML private Label resultTitleLabel;

    @FXML private BarChart<String, Number> statsChart;
    @FXML private TableView<Map<String, Object>> statsTable;
    @FXML private TableColumn<Map<String, Object>, String> groupCol;
    @FXML private TableColumn<Map<String, Object>, Number> meanCol;
    @FXML private TableColumn<Map<String, Object>, Number> medianCol;
    @FXML private TableColumn<Map<String, Object>, Number> countCol;
    @FXML private VBox filtersVBox;

    // Distribution columns are rebuilt per result (the bands are data-driven); track them to clear.
    private final List<TableColumn<Map<String, Object>, ?>> distributionColumns = new ArrayList<>();

    // Full option lists backing the type-ahead combos; each combo shows a live-filtered view of these.
    private final ObservableList<Teacher> allTeachers = FXCollections.observableArrayList();
    private final ObservableList<Course> allCourses = FXCollections.observableArrayList();
    private final ObservableList<Student> allStudents = FXCollections.observableArrayList();
    // Who is viewing. A Teacher here means the screen runs in its cut-down mode; anyone
    // else gets the full filters. Set by the caller before navigating here.
    private static User loggedInUser;



    // Runs when the screen loads: subscribes to the EventBus and sets up the results table.
    // It then takes one of two paths - a teacher gets their own report at once with the
    // filters hidden, while a principal gets the filters and the list of options to fill
    // them with.
    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this))
        {
            EventBus.getDefault().register(this);
        }

        // Each row is a map holding a "label" and its "stats", so the columns pull their
        // values out by key rather than from a dedicated row class.
        groupCol.setCellValueFactory(cd -> new SimpleStringProperty((String) cd.getValue().get("label")));

        meanCol.setCellValueFactory(cd -> {
            GradeStatistics stats = (GradeStatistics) cd.getValue().get("stats");
            return new SimpleDoubleProperty(stats.getMean());
        });

        medianCol.setCellValueFactory(cd -> {
            GradeStatistics stats = (GradeStatistics) cd.getValue().get("stats");
            return new SimpleDoubleProperty(stats.getMedian());
        });

        countCol.setCellValueFactory(cd -> {
            GradeStatistics stats = (GradeStatistics) cd.getValue().get("stats");
            return new SimpleIntegerProperty(stats.getCount());
        });


        // A teacher may only see their own figures, so the filters are hidden entirely and
        // their report is requested immediately.
        if (loggedInUser instanceof Teacher)
        {

            if (filtersVBox != null)
            {
                filtersVBox.setVisible(false);
                filtersVBox.setManaged(false);
            }
            PrincipalControl.getInstance().requestReport(ReportType.teacherReport.toString(), (Teacher) loggedInUser);

        }

        else
        {
            reportTypeCombo.setItems(FXCollections.observableArrayList(ReportType.values()));

            // Each converter decides how an option reads in its box, and turns typed text
            // back into the matching option - which is what makes the type-ahead work.
            // The ID is included so two people or courses sharing a name stay distinct.
            courseCombo.setConverter(new StringConverter<Course>() {
                // Returns the text shown for this entry in the box.
                @Override
                public String toString(Course course) {
                    return course == null ? "" : course.getCourseName() + " (" + course.getId() + ")";
                }
                // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
                @Override
                public Course fromString(String s) {
                    if (s == null || s.isEmpty()) return null;
                    for (Course c : allCourses) {
                        if (toString(c).equals(s)) return c;
                    }
                    return null;
                }
            });

            teacherCombo.setConverter(new StringConverter<Teacher>() {
                // Returns the text shown for this entry in the box.
                @Override
                public String toString(Teacher teacher) {
                    if (teacher == null) return "";
                    String name = teacher.getPersonalName();
                    return (name == null || name.isEmpty() ? "Teacher" : name) + " (" + teacher.getUserID() + ")";
                }
                // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
                @Override
                public Teacher fromString(String s) {
                    if (s == null || s.isEmpty()) return null;
                    for (Teacher t : allTeachers) {
                        if (toString(t).equals(s)) return t;
                    }
                    return null;
                }
            });

            studentCombo.setConverter(new StringConverter<Student>() {
                // Returns the text shown for this entry in the box.
                @Override
                public String toString(Student student) {
                    if (student == null) return "";
                    String name = student.getPersonalName();
                    return (name == null || name.isEmpty() ? "Student" : name) + " (" + student.getUserID() + ")";
                }
                // Not needed: entries are only ever chosen from the list, never typed, so text is not converted back.
                @Override
                public Student fromString(String s) {
                    if (s == null || s.isEmpty()) return null;
                    for (Student st : allStudents) {
                        if (toString(st).equals(s)) return st;
                    }
                    return null;
                }
            });


            setupTypeAhead(teacherCombo, allTeachers, teacher -> teacherCombo.getConverter().toString(teacher));
            setupTypeAhead(courseCombo, allCourses, course -> courseCombo.getConverter().toString(course));
            setupTypeAhead(studentCombo, allStudents, student -> studentCombo.getConverter().toString(student));


            reportTypeCombo.valueProperty().addListener((obs, oldType, newType) -> updateVisibleFilters(newType));


            setRowVisible(teacherRow, false);
            setRowVisible(courseRow, false);
            setRowVisible(studentRow, false);

            if (SimpleClient.getClient() == null) {
                System.err.println("Client is NOT connected to server!");
            } else {
                PrincipalControl.getInstance().requestReportFilterOptions();
            }
        }
    }

    // Says who is viewing, which decides whether the filters appear. Call this before
    // navigating to this screen.
    public static void setLoggedInUser(User user)
    {
        loggedInUser = user;
    }

    // Reveals the filter rows required by the selected report type and hides the rest.
    private void updateVisibleFilters(ReportType type)
    {
        boolean needTeacher = false, needCourse = false, needStudent = false;
        if (type != null)
        {
            if (type == ReportType.teacherReport) needTeacher = true;
            else if (type == ReportType.courseReport) needCourse = true;
            else if (type == ReportType.studentReport) needStudent = true;

        }
        setRowVisible(teacherRow, needTeacher);
        setRowVisible(courseRow, needCourse);
        setRowVisible(studentRow, needStudent);
    }

    // Shows or hides one filter row. Setting "managed" as well as "visible" makes the
    // layout close the gap instead of leaving a blank space where the row was.
    private void setRowVisible(HBox row, boolean visible)
    {
        row.setVisible(visible);
        row.setManaged(visible);
    }


    // Turns a combo into a type-ahead box: as the principal types, the dropdown narrows live to the
    // items whose display text starts with what's been typed (case-insensitive). Works for any combo;
    // {@code textOf} maps an item to the text the user sees and searches against.
    private <T> void setupTypeAhead(ComboBox<T> combo, ObservableList<T> source, Function<T, String> textOf)
    {
        combo.setEditable(true);

        // The combo shows a filtered view of the full option list; the predicate follows the editor text.
        FilteredList<T> filtered = new FilteredList<>(source, item -> true);
        combo.setItems(filtered);

        combo.getEditor().textProperty().addListener((obs, oldText, newText) -> {
            T selected = combo.getValue();
            // When an item is picked, the editor text equals its display text - that's a selection, not a search.
            if (selected != null && textOf.apply(selected).equals(newText)) {
                return;
            }
            // Defer so we don't mutate the list while the editor is still processing this keystroke.
            Platform.runLater(() -> {
                String typed = combo.getEditor().getText();
                String prefix = (typed == null) ? "" : typed.trim().toLowerCase();
                filtered.setPredicate(item ->
                        prefix.isEmpty() || textOf.apply(item).toLowerCase().startsWith(prefix));
                if (!combo.isShowing()) {
                    combo.show();
                }
            });
        });
    }

// Builds the report the principal asked for. It reads the filter matching the chosen
// report type, and refuses to send anything until both a type and a filter are set,
// explaining what is missing on the status line.
@FXML
void handleGenerate(ActionEvent event)
{
    Object filterValue = null;
    statusLabel.setText("");
    ReportType type = reportTypeCombo.getValue();

    if (type == null) {
        statusLabel.setText("Please choose a report type.");
        return;
    }

    if (type == ReportType.teacherReport) {
        filterValue = teacherCombo.getValue();
    } else if (type == ReportType.courseReport) {
        filterValue = courseCombo.getValue();
    } else if (type == ReportType.studentReport) {
        filterValue = studentCombo.getValue();
    }

    if (filterValue == null) {
        statusLabel.setText("Please fill in all filters before generating.");
        return;
    }

    PrincipalControl.getInstance().requestReport(type.toString(), filterValue);
}

    // Handles the server's replies for this screen.
    // REPORT_FILTER_OPTIONS - the teachers, courses and students to offer in the filters,
    //   arriving as a three-item list in that order.
    // REPORT_RESULT - the finished report, ready to draw. Note this is posted by
    //   PrincipalControl after it works the figures out, not sent by the server directly.
    // SERVER_ERROR - reports that there is nothing to show.
    @Subscribe
    public void onServerMessage(Message message)
    {
        String command = message.getCommand();

        if (command.equals("REPORT_FILTER_OPTIONS")) {
            List<Object> options = (List<Object>) message.getData();
            Platform.runLater(() -> {
                // All three combos are type-ahead: feed the master lists so their filtered views update.
                allTeachers.setAll((List<Teacher>)options.get(0));
                allCourses.setAll((List<Course>)options.get(1));
                allStudents.setAll((List<Student>)options.get(2));
            });
        }
        else if (command.equals("REPORT_RESULT")) {
            ReportResult result = (ReportResult) message.getData();
            Platform.runLater(() -> renderResult(result));
        }
        else if (command.equals("SERVER_ERROR")) {
            Platform.runLater(() -> statusLabel.setText("No data available for this report, or a server error occurred."));
        }
    }

    // Renders any ReportResult into the title, chart (mean + median per group) and stats table.
    private void renderResult(ReportResult result)
    {
        resultTitleLabel.setText(result.getTitle());

        // Chart: a Mean series and a Median series across the groups.
        statsChart.getData().clear();
        XYChart.Series<String, Number> meanSeries = new XYChart.Series<>();
        meanSeries.setName("Mean");
        XYChart.Series<String, Number> medianSeries = new XYChart.Series<>();
        medianSeries.setName("Median");
        for (int i=0; i<result.getStatsList().size(); i++) {
            meanSeries.getData().add(new XYChart.Data<>(result.getLabel(i), result.getStats(i).getMean()));
            medianSeries.getData().add(new XYChart.Data<>(result.getLabel(i), result.getStats(i).getMedian()));
        }
        statsChart.getData().add(meanSeries);
        statsChart.getData().add(medianSeries);

        // Rebuild the percentile-distribution columns from this result's bands.
        statsTable.getColumns().removeAll(distributionColumns);
        distributionColumns.clear();

        // The bands come from the data rather than being fixed here, so the first group is
        // used as the pattern and every group is assumed to share the same bands.
        if (!result.getStatsList().isEmpty()) {
            GradeStatistics sample = result.getStats(0);
            for (String band : sample.getDistribution().keySet()) {
                TableColumn<Map<String, Object>, Number> bandCol = new TableColumn<>(band);
                bandCol.setPrefWidth(85.0);
                bandCol.setCellValueFactory(cd -> {
                    GradeStatistics st = (GradeStatistics) cd.getValue().get("stats");
                    Integer c = st.getDistribution().get(band);
                    return new SimpleIntegerProperty(c == null ? 0 : c);
                });
                distributionColumns.add(bandCol);
            }
            statsTable.getColumns().addAll(distributionColumns);
        }
        List<Map<String, Object>> tableData = new ArrayList<>();
        for (int i = 0; i < result.getStatsList().size(); i++) {
            Map<String, Object> row = new HashMap<>();
            row.put("label", result.getLabel(i));
            row.put("stats", result.getStats(i));
            tableData.add(row);
        }

        statsTable.setItems(FXCollections.observableArrayList(tableData));
        if (tableData.isEmpty()) {
            statusLabel.setText("No data available for this report.");
        }
    }

    // Returns the viewer to wherever they came from, which differs by role: a principal to
    // their home screen, a teacher to their results list.
    // The remembered viewer is cleared on the way out so the next visit starts fresh.
    // Note that if the viewer is neither, nothing happens and the screen stays put.
    @FXML
    void back(ActionEvent event) throws IOException
    {
        if (EventBus.getDefault().isRegistered(this))
        {
            EventBus.getDefault().unregister(this);
        }
        if(loggedInUser instanceof Principal) {
            loggedInUser = null;
            App.setRoot("principalMainScreen");
        }
        else if(loggedInUser instanceof Teacher)
        {
            loggedInUser=null;
            App.setRoot("teacherCheckedExamsResults");
        }
    }
}
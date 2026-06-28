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
import javafx.util.StringConverter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Statistics Info screen. Generically drives any ReportType: it shows the filters that report
 * requires, sends a ReportRequest, and renders the returned ReportResult (mean/median/percentile
 * distribution) into a chart + table. New report types appear here automatically and reuse this
 * same rendering with no extra UI code.
 */
public class PrincipalStatisticsGUI
{
    @FXML private ComboBox<ReportType> reportTypeCombo;
    @FXML private ComboBox<String> teacherCombo;
    @FXML private ComboBox<Course> courseCombo;
    @FXML private ComboBox<String> studentCombo;
    @FXML private HBox teacherRow;
    @FXML private HBox courseRow;
    @FXML private HBox studentRow;
    @FXML private Button generateBtn;
    @FXML private Button backBtn;
    @FXML private Label statusLabel;
    @FXML private Label resultTitleLabel;

    @FXML private BarChart<String, Number> statsChart;
    @FXML private TableView<ReportGroup> statsTable;
    @FXML private TableColumn<ReportGroup, String> groupCol;
    @FXML private TableColumn<ReportGroup, Number> meanCol;
    @FXML private TableColumn<ReportGroup, Number> medianCol;
    @FXML private TableColumn<ReportGroup, Number> countCol;

    // Distribution columns are rebuilt per result (the bands are data-driven); track them to clear.
    private final List<TableColumn<ReportGroup, ?>> distributionColumns = new ArrayList<>();

    // Full option lists backing the type-ahead combos; each combo shows a live-filtered view of these.
    private final ObservableList<String> allTeachers = FXCollections.observableArrayList();
    private final ObservableList<Course> allCourses = FXCollections.observableArrayList();
    private final ObservableList<String> allStudents = FXCollections.observableArrayList();

    @FXML
    public void initialize()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }

        reportTypeCombo.setItems(FXCollections.observableArrayList(ReportType.values()));

        courseCombo.setConverter(new StringConverter<Course>() {
            @Override
            public String toString(Course course) {
                return course == null ? "" : courseText(course);
            }
            @Override
            public Course fromString(String s) {
                return null;
            }
        });

        // Type-ahead on all three filter combos: typing narrows the dropdown live (prefix match).
        setupTypeAhead(teacherCombo, allTeachers, teacher -> teacher);
        setupTypeAhead(courseCombo, allCourses, this::courseText);
        setupTypeAhead(studentCombo, allStudents, student -> student);

        groupCol.setCellValueFactory(new PropertyValueFactory<>("label"));
        meanCol.setCellValueFactory(cd -> new SimpleDoubleProperty(cd.getValue().getStats().getMean()));
        medianCol.setCellValueFactory(cd -> new SimpleDoubleProperty(cd.getValue().getStats().getMedian()));
        countCol.setCellValueFactory(cd -> new SimpleIntegerProperty(cd.getValue().getStats().getCount()));

        // Show only the filters the chosen report needs.
        reportTypeCombo.valueProperty().addListener((obs, oldType, newType) -> updateVisibleFilters(newType));

        // Hide every filter until a report type is picked.
        setRowVisible(teacherRow, false);
        setRowVisible(courseRow, false);
        setRowVisible(studentRow, false);

        if (SimpleClient.getClient() == null) {
            System.err.println("Client is NOT connected to server!");
        } else {
            PrincipalControl.getInstance().requestReportFilterOptions();
        }
    }

    // Reveals the filter rows required by the selected report type and hides the rest.
    private void updateVisibleFilters(ReportType type)
    {
        boolean needTeacher = false, needCourse = false, needStudent = false;
        if (type != null) {
            for (ReportType.ReportFilter filter : type.getRequiredFilters()) {
                if (filter == ReportType.ReportFilter.TEACHER) needTeacher = true;
                else if (filter == ReportType.ReportFilter.COURSE) needCourse = true;
                else if (filter == ReportType.ReportFilter.STUDENT) needStudent = true;
            }
        }
        setRowVisible(teacherRow, needTeacher);
        setRowVisible(courseRow, needCourse);
        setRowVisible(studentRow, needStudent);
    }

    private void setRowVisible(HBox row, boolean visible)
    {
        row.setVisible(visible);
        row.setManaged(visible);
    }

    // The text shown for a course in the combo and used as its type-ahead search target.
    private String courseText(Course course)
    {
        return course.getCourseName() + " (" + course.getId() + ")";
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

    @FXML
    void handleGenerate(ActionEvent event)
    {
        statusLabel.setText("");
        ReportType type = reportTypeCombo.getValue();
        if (type == null) {
            statusLabel.setText("Please choose a report type.");
            return;
        }

        Map<String, String> filters = new HashMap<>();
        for (ReportType.ReportFilter filter : type.getRequiredFilters()) {
            String value = null;
            if (filter == ReportType.ReportFilter.TEACHER) {
                value = teacherCombo.getValue();
            } else if (filter == ReportType.ReportFilter.COURSE) {
                Course c = courseCombo.getValue();
                value = (c == null) ? null : c.getId();
            } else if (filter == ReportType.ReportFilter.STUDENT) {
                value = studentCombo.getValue();
            }
            if (value == null || value.isEmpty()) {
                statusLabel.setText("Please fill in all filters before generating.");
                return;
            }
            filters.put(filter.getKey(), value);
        }

        statusLabel.setText("");
        PrincipalControl.getInstance().requestReport(new ReportRequest(type, filters));
    }

    @Subscribe
    public void onServerMessage(Message message)
    {
        String command = message.getCommand();

        if (command.equals("REPORT_FILTER_OPTIONS")) {
            ReportFilterOptions options = (ReportFilterOptions) message.getData();
            Platform.runLater(() -> {
                // All three combos are type-ahead: feed the master lists so their filtered views update.
                allTeachers.setAll(options.getTeachers());
                allCourses.setAll(options.getCourses());
                allStudents.setAll(options.getStudents());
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
        for (ReportGroup group : result.getGroups()) {
            GradeStatistics stats = group.getStats();
            meanSeries.getData().add(new XYChart.Data<>(group.getLabel(), stats.getMean()));
            medianSeries.getData().add(new XYChart.Data<>(group.getLabel(), stats.getMedian()));
        }
        statsChart.getData().add(meanSeries);
        statsChart.getData().add(medianSeries);

        // Rebuild the percentile-distribution columns from this result's bands.
        statsTable.getColumns().removeAll(distributionColumns);
        distributionColumns.clear();
        if (!result.getGroups().isEmpty()) {
            GradeStatistics sample = result.getGroups().get(0).getStats();
            for (String band : sample.getDistribution().keySet()) {
                TableColumn<ReportGroup, Number> bandCol = new TableColumn<>(band);
                bandCol.setPrefWidth(70.0);
                bandCol.setCellValueFactory(cd -> {
                    Integer c = cd.getValue().getStats().getDistribution().get(band);
                    return new SimpleIntegerProperty(c == null ? 0 : c);
                });
                distributionColumns.add(bandCol);
            }
            statsTable.getColumns().addAll(distributionColumns);
        }

        statsTable.setItems(FXCollections.observableArrayList(result.getGroups()));

        if (result.getGroups().isEmpty()) {
            statusLabel.setText("No data available for this report.");
        }
    }

    @FXML
    void back(ActionEvent event) throws IOException
    {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
        App.setRoot("principalMainScreen");
    }
}
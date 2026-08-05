package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import il.cshaifasweng.OCSFMediatorExample.entities.GradeStatistics;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.*;

// Holds the signed-in principal, sends their read-only data requests, and works out the
// grade statistics on the client side. Unlike the other control classes it also listens on
// the EventBus itself: the server sends back raw grades, and this class turns them into a
// finished report before passing it on to the screen.
public class PrincipalControl
{
    // Singleton pattern - a single principal controller for the whole client runtime.
    private static PrincipalControl instance;
    private Principal loggedInPrincipal;
    // The grade bands used by every report. The two arrays line up by position, so
    // BAND_LOWER_BOUNDS[i] is the lowest grade that falls in BAND_LABELS[i]. The top band
    // runs to 100 rather than 99, so a perfect score still has somewhere to go.
    private static final int[] BAND_LOWER_BOUNDS = {0, 10, 20, 30, 40, 50, 60, 70, 80, 90};
    private static final String[] BAND_LABELS = {"0-9", "10-19", "20-29", "30-39", "40-49", "50-59", "60-69", "70-79", "80-89", "90-100"};
    private List<Course> coursesList = new ArrayList<>();

    // Returns the cached list of all courses, used to fill the report filters.
    public List<Course> getCoursesList() {
        return coursesList;
    }
    // Caches the list of all courses once the server has sent it.
    public void setCoursesList(List<Course> coursesList) {
        this.coursesList = coursesList;
    }
    // Private so the only way to reach this class is through getInstance(). It subscribes
    // to the EventBus here, because it handles the DATA reply itself rather than leaving
    // it to a screen. The guard keeps a second registration from throwing.
    private PrincipalControl()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        // Private constructor
    }

    // Returns the one shared instance, creating it on first use.
    public static PrincipalControl getInstance()
    {
        if (instance == null) {
            instance = new PrincipalControl();
        }
        return instance;
    }

    // Records the principal who just signed in.
    public void setLoggedInPrincipal(Principal principal)
    {
        this.loggedInPrincipal = principal;
    }

    // Returns the signed-in principal, or null if nobody is signed in.
    public Principal getLoggedInPrincipal()
    {
        return this.loggedInPrincipal;
    }

    // The principal has read-only access to all data, so these requests carry no filter.
    // Asks for every question in the bank, across all courses.
    public void requestAllQuestions()

    {
        sendRequest(new Message("GET_ALL_QUESTIONS", null));
    }

    // Asks for every graded exam, across all courses.
    public void requestAllCheckedExams()
    {
        sendRequest(new Message("GET_ALL_CHECKED_EXAMS", null));
    }

    // Asks for every exam, whatever its status.
    public void requestAllExams()

    {
        sendRequest(new Message("GET_ALL_EXAMS", null));
    }

    // Asks for every course, used to fill the report filters.
    public void requestAllCourses()

    {
        sendRequest(new Message("GET_ALL_COURSES", null));
    }

    // Statistics Info: ask the server for the choices that populate the report filter dropdowns.
    public void requestReportFilterOptions()

    {
        sendRequest(new Message("GET_REPORT_FILTER_OPTIONS", null));
    }

    // Statistics Info: ask the server to generate a statistical report from the given request.
    // type says what is being reported on, and filterObj is the Course, Teacher or Student
    // it applies to. The two travel together as a two-item array, in that order.
    // The answer comes back as DATA and is handled by onServerDataRespond below.
    public void requestReport(String type, Object filterObj)
    {
        Object[] arr = {type, filterObj};
        sendRequest(new Message("GET_REPORT_DATA", arr));
    }

    // Receives the raw grades the server sends back for a report request, turns them into
    // a finished ReportResult, and puts that back on the EventBus for the screen to draw.
    // The screen therefore waits for REPORT_RESULT, not for DATA.
    // Posts SERVER_ERROR instead when the report could not be built.
    @Subscribe
    public void onServerDataRespond(Message message)
    {
        if(message.getCommand().equals("DATA"))
        {
            Object[] arr = (Object[]) message.getData();
            Map<String, List<Integer>> gradesByExam = (Map<String, List<Integer>>) arr[0];
            Object filterObj = arr[1];

            ReportResult report = generate(gradesByExam, filterObj);

            if (report != null) {
                EventBus.getDefault().post(new Message("REPORT_RESULT", report));
            } else {
                EventBus.getDefault().post(new Message("SERVER_ERROR", null));
            }
        }
    }

    // Turns grades grouped by exam into a finished report: one statistics block per exam,
    // plus a final "Overall" block covering every grade together. The obj argument is the
    // Course, Teacher or Student the report is about, and only decides the title.
    // Returns null when there are no grades to work from.
    public ReportResult generate(Map<String, List<Integer>> gradesByExam, Object obj)
    {
        if (gradesByExam == null)
        {
            return null;
        }
        ReportResult result = new ReportResult();
        if(obj instanceof Course)
        {
            result.setTitle("Grades of course: " + ((Course) obj).getCourseName());
        }
        else if (obj instanceof Teacher)
        {
            String teacher=(String) ((Teacher)obj).getPersonalName();
            result.setTitle("Grades of teacher: " + teacher);
        }
        else
        {
            String student=(String) ((Student)obj).getPersonalName();
            result.setTitle("Grades of teacher: " + student);
        }

        // One entry per exam, collecting every grade along the way so the combined figures
        // can be worked out afterwards. addStats and addLabel are always called together,
        // which is what keeps the two lists lined up.
        List<Integer> allGrades = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> entry : gradesByExam.entrySet())
        {
            result.addStats(compute(entry.getValue()));
            result.addLabel("Exam "+entry.getKey());
            allGrades.addAll(entry.getValue());
        }
        // A final block covering all the exams together, always placed last.
        result.addStats(compute(allGrades));
        result.addLabel("Overall");
        return result;
    }

    // Sends one message to the server. Shared by every request method above so the
    // null-client check and error logging live in one place. Failures are only logged.
    private void sendRequest(Message message)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        try {
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending principal request '" + message.getCommand() + "': " + e.getMessage());
        }
    }


    // Works out the mean, median and band counts for one set of grades.
    // An empty or null list gives back zeros with all bands at zero rather than null, so
    // callers can always draw a chart without checking first.
    public static GradeStatistics compute(List<Integer> grades)
    {
        GradeStatistics stats = new GradeStatistics();
        Map<String, Integer> distribution = emptyDistribution();
        stats.setDistribution(distribution);

        if (grades == null || grades.isEmpty()) {
            stats.setMean(0.0);
            stats.setMedian(0.0);
            stats.setCount(0);
            return stats;
        }

        // Sort a copy, not the caller's list: the median needs sorted values, but the
        // caller's list must not be reordered underneath them.
        List<Integer> sorted = new ArrayList<>(grades);
        Collections.sort(sorted);

        int count = sorted.size();
        stats.setCount(count);
        stats.setMean(round2(mean(sorted)));
        stats.setMedian(round2(median(sorted)));

        for (int grade : sorted) {
            String band = bandFor(grade);
            distribution.put(band, distribution.get(band) + 1);
        }

        return stats;
    }

    // Returns the average of the grades. The running total is a long so a very large set
    // of grades cannot overflow while adding up.
    private static double mean(List<Integer> grades)
    {
        long sum = 0;
        for (int g : grades) {
            sum += g;
        }
        return (double) sum / grades.size();
    }

    // Returns the middle grade: the single middle value when there is an odd number of
    // grades, or the average of the two middle values when there is an even number.
    // grades must already be sorted ascending.
    private static double median(List<Integer> sorted)
    {
        int n = sorted.size();
        int mid = n / 2;
        if (n % 2 == 1) {
            return sorted.get(mid);
        }
        return (sorted.get(mid - 1) + sorted.get(mid)) / 2.0;
    }

    // Returns the label of the band a grade falls into, e.g. 73 gives "70-79".
    // It keeps scanning to the end rather than stopping at the first match, so the highest
    // band the grade clears is the one that wins.
    private static String bandFor(int grade)
    {
        int index = 0;
        for (int i = 0; i < BAND_LOWER_BOUNDS.length; i++) {
            if (grade >= BAND_LOWER_BOUNDS[i]) {
                index = i;
            }
        }
        return BAND_LABELS[index];
    }

    // Builds a fresh band-count map with every band present and set to zero, so bands
    // nobody scored in still appear on the chart. A LinkedHashMap keeps them in order.
    private static Map<String, Integer> emptyDistribution()
    {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        for (String label : BAND_LABELS) {
            distribution.put(label, 0);
        }
        return distribution;
    }

    // Rounds to two decimal places, so averages display as 84.67 rather than 84.66666...
    private static double round2(double value)
    {
        return Math.round(value * 100.0) / 100.0;
    }
}
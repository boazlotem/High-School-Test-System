# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

```bash
# 1. Build everything (run from repo CHANGE_ME)
mvn install

# 2. Start the server (requires MySQL running on localhost:3306)
cd server && mvn exec:java

# 3. Start the client (separate terminal)
cd client && mvn javafx:run
```

The server auto-creates the `HSTS` MySQL schema on startup (`hbm2ddl.auto=create`). Default DB credentials are in `server/src/main/resources/hibernate.properties` — change the `password` to match your local MySQL CHANGE_ME password before running.

Seeded test account: username `admin`, password `1234`.

## Architecture

Three Maven modules share a parent `pom.xml`:

- **`entities`** — serializable JPA entities (`Message`, `User`, `Teacher`, `Question`, `Warning`). Both client and server depend on this module. All objects sent over the wire must be serializable and defined here.
- **`server`** — OCSF server + Hibernate ORM layer.
- **`client`** — JavaFX GUI + OCSF client.

### Client–Server Communication

All messages use the `Message(String command, Object data)` envelope class. The client sends a command string; the server dispatches on it in `SimpleServer.handleMessageFromClient()` and sends a response `Message` back.

Key command pairs:

| Client sends | Server responds |
|---|---|
| `LOGIN_REQUEST` | `LOGIN_SUCCESS` / `LOGIN_FAILED` / `ALREADY_LOGGED_IN` |
| `GET_QUESTIONS` | `QUESTIONS_LIST` / `SERVER_ERROR` |
| `UPDATE_QUESTION` | `UPDATE_SUCCESS_WITH_LIST` / `UPDATE_FAILED` |
| `LOGOUT_REQUEST` / `CLIENT_DISCONNECTING` | (no response) |
| `SAVE_NEW_EXAM` | `EXAM_SAVE_SUCCESS` / `EXAM_SAVE_FAILED` |
| `GET_EXAMS` | `EXAM_LIST` / `SERVER_ERROR` |
| `APPROVE_EXAM` | `EXAM_APPROVE_SUCCESS` / `EXAM_APPROVE_FAILED` |
| `DISAPPROVE_EXAM` | `EXAM_DISAPPROVE_SUCCESS` / `EXAM_DISAPPROVE_FAILED` |
| `GET_EXAMS_TO_APPROVE` | `EXAMS_PENDING_LIST` / `SERVER_ERROR` |
| `GET_APPROVED_EXAMS` | `APPROVED_EXAMS_LIST` / `SERVER_ERROR` |

### Client-Side Event Flow

`SimpleClient` (extends OCSF `AbstractClient`) receives all server responses and posts them onto the **GreenRobot EventBus**. GUI controllers subscribe with `@Subscribe` methods — they never hold a reference to `SimpleClient` directly. Controllers register/unregister in `initialize()` / navigation teardown.

```
Server response → SimpleClient.handleMessageFromServer() → EventBus.post(message) → @Subscribe in active controller
```

UI mutations from EventBus callbacks must be wrapped in `Platform.runLater()`.

### Server-Side Persistence

`DataManager` owns the Hibernate `SessionFactory`. Every operation opens a session, does work, and closes it. **Important**: Hibernate lazy-loaded collections can't be serialized directly — `getCleanQuestionsList()` copies each `Question` into a plain object with an `ArrayList` copy of its options before sending to the client.

### Session & State Singletons

- `SimpleClient.getClient()` — single TCP connection to server
- `UserControl.getInstance()` — tracks logged-in user on the client
- `TeacherControl.getInstance()` — tracks teacher state and initiates server requests
- `CourseHeadControl.getInstance()` — tracks CourseHead state and initiates server requests

### Screen Navigation

`App.setRoot(fxmlName)` swaps the single JavaFX scene CHANGE_ME. FXML files live in `client/src/main/resources/il/cshaifasweng/OCSFMediatorExample/client/`. Screens: `connect` → `login` → `teacherScreen` → `viewQuestionScreen` / `editQuestionScreen`.

The server address is **not** hardcoded — `connect` is the first screen and asks for the server's IP (port is fixed at 3000). `ConnectGUI` calls `SimpleClient.configure(host, port)` before the first `SimpleClient.getClient()` call, then opens the connection on a background thread and only advances to `login` on success. The last successful address is remembered via `java.util.prefs.Preferences`. All other controllers keep using `SimpleClient.getClient()` unchanged.

## User Roles

- **Teacher** — creates exams (manually or auto-generated), views their exam bank filtered by course/status, publishes approved exams as `ActiveExam` with a time window and access code.
- **CourseHead** — reviews pending exams for their subject, approves (`APPROVED`) or rejects (`REJECTED`) with a reason. Each CourseHead has a single `subject` field that scopes all their operations.
- **Principal** — exists in the codebase; exact responsibilities not yet fully implemented.
- **Student** — exists in the codebase; minimal implementation.

## Exam Lifecycle

1. Teacher creates exam → status `PENDING`, `subjectID` set to the course's subject
2. CourseHead with matching subject sees it in their pending table (`ExamsPendingGUI`)
3. CourseHead approves or rejects → teacher's exam dashboard auto-refreshes
4. Approved exams can be published as `ActiveExam`

## Real-Time Push Notifications (Server → Client)

The server pushes updates to relevant connected clients without polling. Both methods live in `SimpleServer` and iterate `getClientConnections()`:

- `ExamStatusChanged(courseID)` — after approve/disapprove, notifies all connected Teachers who teach that course → client receives `EXAM_STATUS_UPDATED` → `ExamDashboardGUI` re-fetches exam list
- `newExamCreated(subjectID)` — after a new exam is saved, notifies all connected CourseHeads whose subject matches → client receives `NEW_EXAM_PENDING` → `ExamsPendingGUI` re-fetches pending list

## Key Implementation Notes

- `Teacher.courseList` is `FetchType.EAGER` — safe to access after the Hibernate session closes, including from `client.getInfo("user")` server-side.
- Role validation for sensitive operations always uses `client.getInfo("user")` (server-side truth), never data from the client payload.
- `DataManager.approveExam` and `DataManager.disapproveExam` return the `courseID` / `subjectID` directly on success (or `null` on failure) so no second DB call is needed after the update.
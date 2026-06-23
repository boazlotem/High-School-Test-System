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

### Screen Navigation

`App.setRoot(fxmlName)` swaps the single JavaFX scene CHANGE_ME. FXML files live in `client/src/main/resources/il/cshaifasweng/OCSFMediatorExample/client/`. Screens: `login` → `teacherScreen` → `viewQuestionScreen` / `editQuestionScreen`.
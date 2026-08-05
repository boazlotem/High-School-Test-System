package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Bot;
import il.cshaifasweng.OCSFMediatorExample.entities.Material;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

// Pop-up window that manages one bot's uploaded materials: lists the files, lets the teacher
// add a PDF, TXT or DOCX file (uploaded as raw bytes; the server parses it to text) or delete one.
public class BotMaterialsGUI {

    // Reject files larger than this so an oversized upload can't clog the socket / DB.
    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024; // 10 MB

    @FXML
    private Label headerLabel;

    @FXML
    private TableView<Material> materialsTable;

    @FXML
    private TableColumn<Material, String> fileNameCol;

    @FXML
    private Button addFileBtn;

    @FXML
    private Button deleteMaterialBtn;

    private Bot bot;

    // Runs when the window loads: subscribes to the EventBus and sets up the file name
    // column. The bot itself arrives later, through setBot.
    @FXML
    public void initialize() {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        fileNameCol.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getFileName()));
    }

    // Tells the window which bot it manages, then loads that bot's materials.
    public void setBot(Bot bot) {
        this.bot = bot;
        headerLabel.setText("Materials - " + bot.getBotName());
        TeacherControl.getInstance().requestMaterials(bot.getBotID());
    }

    // Uploads a course material file for this bot. The file is sent as raw bytes and the
    // server turns it into text, so the file name matters - it picks the parser.
    // Files over 10 MB are refused, and cancelling does nothing.
    @FXML
    void handleAddFile(ActionEvent event) {
        if (bot == null) {
            return;
        }
        // Creating a fileChooser object restricted to the formats the server can parse
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select a material file");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Course materials", "*.pdf", "*.txt", "*.docx"),
                new FileChooser.ExtensionFilter("PDF files", "*.pdf"),
                new FileChooser.ExtensionFilter("Text files", "*.txt"),
                new FileChooser.ExtensionFilter("Word documents", "*.docx"));

        Stage owner = (Stage) addFileBtn.getScene().getWindow();
        File file = fileChooser.showOpenDialog(owner);
        if (file == null) {
            return; // cancelled
        }

        try {
            // Rejects anything over MAX_FILE_BYTES (10 MB) with a warning alert
            if (file.length() > MAX_FILE_BYTES) {
                showAlert("That file is too large. Please choose a file under 10 MB.");
                return;
            }
            //  Reads the whole file into a byte[] and
            //  calling TeacherControl.addMaterial, which ships the raw bytes to the server.
            byte[] data = Files.readAllBytes(file.toPath());
            TeacherControl.getInstance().addMaterial(bot.getBotID(), file.getName(), data);
        } catch (Exception e) {
            showAlert("Could not read the selected file.");
        }
    }

    // Deletes the selected material, so the bot stops answering from it. Shows a message
    // when no row is selected.
    @FXML
    void handleDeleteMaterial(ActionEvent event) {
        Material selected = materialsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Please select a material to delete.");
            return;
        }
        TeacherControl.getInstance().deleteMaterial(selected.getId());
    }

    // Handles the server's replies for this window.
    // MATERIALS_LIST - this bot's files; replaces the table's contents.
    // MATERIAL_ADDED - confirms the upload and reloads the list.
    // MATERIAL_DELETED - removes the row without needing a full reload.
    // SERVER_ERROR - explains which file types work and that the file needs readable text.
    @Subscribe
    public void onServerMessage(Message message) {
        String command = message.getCommand();
        switch (command) {
            case "MATERIALS_LIST":
                List<Material> materials = (List<Material>) message.getData();
                // EventBus broadcasts to every open window; only take a non-empty list that
                // belongs to this window's bot (an empty list carries no bot to match on).
                if (bot != null && !materials.isEmpty()
                        && materials.get(0).getBotID() != bot.getBotID()) {
                    break;
                }
                Platform.runLater(() -> materialsTable.getItems().setAll(materials));
                break;
            case "MATERIAL_ADDED":
                String addedName = (String) message.getData();
                Platform.runLater(() -> {
                    showInfo("Added \"" + addedName + "\".");
                    if (bot != null) {
                        TeacherControl.getInstance().requestMaterials(bot.getBotID());
                    }
                });
                break;
            case "MATERIAL_DELETED":
                int deletedId = (int) message.getData();
                Platform.runLater(() ->
                        materialsTable.getItems().removeIf(m -> m.getId() == deletedId));
                break;
            case "SERVER_ERROR":
                Platform.runLater(() -> showAlert(
                        "Couldn't add that file. Supported types are PDF, TXT and DOCX, and the "
                        + "file must contain readable text - a scanned PDF (images only) has none."));
                break;
        }
    }

    // Unregisters from the EventBus; called when the window is closed.
    public void cleanup() {
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
    }

    // Shows a warning pop-up, used for problems and refusals.
    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Bot Materials");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Shows an information pop-up, used to confirm a successful upload.
    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Bot Materials");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
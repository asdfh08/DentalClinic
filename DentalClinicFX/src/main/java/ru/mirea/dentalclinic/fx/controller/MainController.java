package ru.mirea.dentalclinic.fx.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import ru.mirea.dentalclinic.fx.AppContext;
import ru.mirea.dentalclinic.fx.Dialogs;
import ru.mirea.dentalclinic.util.DatabaseManager;

/**
 * Контроллер главного окна (main.fxml): шапка, переключение вкладок и переход к статистике.
 *
 * Вкладки подключены через fx:include. Для fx:id="patients" FXMLLoader сам кладёт
 * контроллер вложенного файла в поле patientsController (правило: fx:id + "Controller").
 */
public class MainController {

    private final AppContext context;

    @FXML
    private Label connectionLabel;
    @FXML
    private Button statisticsButton;
    @FXML
    private TabPane tabPane;
    @FXML
    private Tab appointmentsTab;
    @FXML
    private Tab patientsTab;
    @FXML
    private Tab dentistsTab;
    @FXML private Tab branchesTab;
    @FXML private BranchesController branchesController;

    @FXML
    private AppointmentsController appointmentsController;
    @FXML
    private PatientsController patientsController;
    @FXML
    private DentistsController dentistsController;

    public MainController(AppContext context) {
        this.context = context;
    }

    @FXML
    private void initialize() {
        connectionLabel.setText(DatabaseManager.connectionInfo());

        // При переходе на вкладку данные перечитываются из базы — так видны изменения записей
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == appointmentsTab) {
                appointmentsController.refresh();
            } else if (newTab == patientsTab) {
                patientsController.refresh();
            } else if (newTab == dentistsTab) {
                dentistsController.refresh();
            } else if (newTab == branchesTab) {
                branchesController.refresh();
            }
        });
    }

    /** Отдельное окно статистики (statistics.fxml). */
    @FXML
    private void onOpenStatistics() {
        Dialogs.run(statisticsButton.getScene().getWindow(), "Не удалось открыть статистику", () -> {
            FXMLLoader loader = context.loader("statistics.fxml");
            Parent root = context.load(loader);

            Stage stage = new Stage();
            stage.initOwner(statisticsButton.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setTitle("Статистика клиники");
            Scene scene = new Scene(root, 640, 600);
            scene.getStylesheets().add(context.stylesheet());
            stage.setScene(scene);
            stage.setMinWidth(520);
            stage.setMinHeight(420);
            stage.showAndWait();
        });
    }
}

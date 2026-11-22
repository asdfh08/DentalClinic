package ru.mirea.dentalclinic.fx.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import ru.mirea.dentalclinic.fx.Dialogs;
import ru.mirea.dentalclinic.fx.TableColumns;
import ru.mirea.dentalclinic.service.StatisticsService;
import ru.mirea.dentalclinic.util.Formats;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Контроллер окна статистики (statistics.fxml).
 * Расчёт показателей выполняет StatisticsService (Stream API: группировка, подсчёт,
 * суммирование, среднее, максимум), контроллер только выводит результат в таблицу.
 */
public class StatisticsController {

    private final StatisticsService statisticsService;

    @FXML
    private Label updatedLabel;
    @FXML
    private TableView<Map.Entry<String, String>> statisticsTable;
    @FXML
    private TableColumn<Map.Entry<String, String>, String> nameColumn;
    @FXML
    private TableColumn<Map.Entry<String, String>, String> valueColumn;
    @FXML
    private Button closeButton;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @FXML
    private void initialize() {
        TableColumns.value(nameColumn, entry -> entry.getKey().trim());
        TableColumns.value(valueColumn, Map.Entry::getValue);
        statisticsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        refresh();
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    @FXML
    private void onClose() {
        ((Stage) closeButton.getScene().getWindow()).close();
    }

    private void refresh() {
        Dialogs.run(closeButton.getScene() == null ? null : closeButton.getScene().getWindow(),
                "Не удалось рассчитать статистику", () -> {
                    statisticsTable.getItems().setAll(statisticsService.collect().entrySet());
                    updatedLabel.setText("Показателей: " + statisticsTable.getItems().size()
                            + ". Рассчитано по данным базы на " + Formats.dateTime(LocalDateTime.now()) + ".");
                });
    }
}

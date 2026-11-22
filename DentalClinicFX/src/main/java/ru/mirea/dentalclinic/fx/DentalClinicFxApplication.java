package ru.mirea.dentalclinic.fx;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.mirea.dentalclinic.exception.AppException;
import ru.mirea.dentalclinic.util.DatabaseManager;

/**
 * Точка входа JavaFX-приложения "Запись пациента на стоматологический приём" (КР №2).
 *
 * Stage — окно приложения, Scene — содержимое окна, Node — любой элемент интерфейса
 * (кнопка, таблица, контейнер). Корневой Node главного окна загружается из main.fxml.
 */
public class DentalClinicFxApplication extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(DentalClinicFxApplication.class);

    @Override
    public void start(Stage stage) {
        // 1. Отдельное JDBC-подключение к базе PostgreSQL из КР №1 (database.properties)
        try {
            DatabaseManager.init();
        } catch (AppException e) {
            LOG.error("Нет подключения к базе данных", e);
            Dialogs.error(null, "Нет подключения к базе данных",
                    Dialogs.sentence(e.getMessage())
                            + "\n\nПроверьте, что PostgreSQL запущен, база создана скриптом db/schema_postgresql.sql,"
                            + " а адрес, пользователь и пароль в src/main/resources/database.properties верны.");
            Platform.exit();
            return;
        }

        // 2. Сборка слоёв и загрузка главного окна из FXML
        AppContext context = new AppContext();
        Parent root = context.load(context.loader("main.fxml"));

        Scene scene = new Scene(root, 1280, 780);
        scene.getStylesheets().add(context.stylesheet());

        stage.setTitle("Стоматологическая клиника — запись пациентов на приём");
        stage.setMinWidth(1050);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
        LOG.info("Приложение запущено, база данных: {}", DatabaseManager.connectionInfo());
    }

    public static void main(String[] args) {
        launch(args);
    }
}

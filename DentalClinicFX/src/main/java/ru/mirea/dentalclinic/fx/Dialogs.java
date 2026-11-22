package ru.mirea.dentalclinic.fx;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.mirea.dentalclinic.exception.AppException;

import java.util.Optional;

/**
 * Диалоговые окна JavaFX и единая обработка ошибок для всех контроллеров.
 *
 * Пользователь видит понятное сообщение, а не stack trace. Ожидаемые ошибки
 * (валидация, бизнес-правила, база данных) — это AppException из КР №1,
 * непредвиденные ошибки записываются в журнал через SLF4J.
 */
public final class Dialogs {

    private static final Logger LOG = LoggerFactory.getLogger(Dialogs.class);

    private Dialogs() {
    }

    /** Действие пользователя, которое может завершиться ошибкой. */
    @FunctionalInterface
    public interface Action {
        void run();
    }

    /**
     * Выполняет действие и показывает ошибку в диалоговом окне.
     * Используется во всех контроллерах, чтобы не дублировать try/catch.
     */
    public static void run(Window owner, String actionTitle, Action action) {
        try {
            action.run();
        } catch (AppException e) {
            LOG.warn("{}: {}", actionTitle, e.getMessage());
            error(owner, actionTitle, sentence(e.getMessage()));
        } catch (RuntimeException e) {
            LOG.error("Непредвиденная ошибка: {}", actionTitle, e);
            error(owner, actionTitle, "Непредвиденная ошибка: " + e.getClass().getSimpleName()
                    + ". Подробности записаны в журнал приложения.");
        }
    }

    public static void error(Window owner, String header, String message) {
        Alert alert = create(Alert.AlertType.ERROR, owner, "Ошибка", header, message);
        alert.showAndWait();
    }

    public static void info(Window owner, String header, String message) {
        Alert alert = create(Alert.AlertType.INFORMATION, owner, "Готово", header, message);
        alert.showAndWait();
    }

    /** Подтверждение удаления. true — пользователь нажал "Да, удалить". */
    public static boolean confirmDelete(Window owner, String header, String message) {
        ButtonType yes = new ButtonType("Да, удалить", ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = create(Alert.AlertType.CONFIRMATION, owner, "Подтверждение", header, message);
        alert.getButtonTypes().setAll(yes, no);
        alert.getDialogPane().lookupButton(yes).getStyleClass().add("button-danger");
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == yes;
    }

    /** Сообщения исключений КР №1 начинаются с маленькой буквы — делаем из них предложение. */
    public static String sentence(String message) {
        if (message == null || message.isBlank()) {
            return "Операция не выполнена.";
        }
        String text = message.trim();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static Alert create(Alert.AlertType type, Window owner, String title, String header, String message) {
        Alert alert = new Alert(type);
        if (owner != null) {
            alert.initOwner(owner);
            alert.getDialogPane().getStylesheets().addAll(owner.getScene().getStylesheets());
        }
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.getDialogPane().setMinWidth(460);
        // без этого длинный текст обрезается многоточием
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alert;
    }
}

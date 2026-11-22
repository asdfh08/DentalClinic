package ru.mirea.dentalclinic.fx;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import ru.mirea.dentalclinic.model.AppointmentStatus;
import ru.mirea.dentalclinic.util.Formats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.function.Function;

/**
 * Настройка столбцов TableView, общая для всех контроллеров.
 *
 * Столбцы и их заголовки объявлены в FXML, а здесь указывается, какое поле объекта
 * показывать (cellValueFactory) и как его отформатировать (cellFactory).
 * В ячейке хранится исходное значение (дата, число, enum), поэтому встроенная
 * сортировка TableView по щелчку на заголовке работает правильно: даты — по времени,
 * суммы — по величине, а не как строки.
 */
public final class TableColumns {

    private TableColumns() {
    }

    /** Значение без форматирования (строки и числа). */
    public static <S, T> void value(TableColumn<S, T> column, Function<S, T> getter) {
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
    }

    public static <S> void dateTime(TableColumn<S, LocalDateTime> column, Function<S, LocalDateTime> getter) {
        formatted(column, getter, Formats::dateTime);
    }

    public static <S> void date(TableColumn<S, LocalDate> column, Function<S, LocalDate> getter) {
        formatted(column, getter, Formats::date);
    }

    public static <S> void money(TableColumn<S, BigDecimal> column, Function<S, BigDecimal> getter) {
        formatted(column, getter, Formats::money);
        column.getStyleClass().add("column-number");
    }

    /** Перечисления показываются русским названием, а сортируются в порядке объявления констант. */
    public static <S, E extends Enum<E>> void titled(TableColumn<S, E> column, Function<S, E> getter,
                                                     Function<E, String> title) {
        formatted(column, getter, title);
    }

    /** Статус записи: русское название и CSS-класс для цвета (status-created, status-completed и т.д.). */
    public static <S> void status(TableColumn<S, AppointmentStatus> column, Function<S, AppointmentStatus> getter) {
        value(column, getter);
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(AppointmentStatus status, boolean empty) {
                super.updateItem(status, empty);
                getStyleClass().removeIf(style -> style.startsWith("status-"));
                if (empty || status == null) {
                    setText(null);
                } else {
                    setText(status.getTitle());
                    getStyleClass().add("status-" + status.name().toLowerCase(Locale.ROOT).replace('_', '-'));
                }
            }
        });
    }

    private static <S, T> void formatted(TableColumn<S, T> column, Function<S, T> getter,
                                         Function<T, String> format) {
        value(column, getter);
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : format.apply(item));
            }
        });
    }
}

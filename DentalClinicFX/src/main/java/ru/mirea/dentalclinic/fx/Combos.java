package ru.mirea.dentalclinic.fx;

import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.util.StringConverter;
import ru.mirea.dentalclinic.model.Dentist;
import ru.mirea.dentalclinic.model.Patient;
import ru.mirea.dentalclinic.model.ProcedureType;
import ru.mirea.dentalclinic.util.Formats;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * Настройка выпадающих списков ComboBox: как показывать объект пользователю.
 * Связанные сущности (пациент, врач) выбираются из списка, а не вводятся по ID.
 */
public final class Combos {

    private Combos() {
    }

    /** Список объектов, которые показываются текстом text(объект). */
    public static <T> void display(ComboBox<T> box, Function<T, String> text) {
        box.setConverter(new StringConverter<>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : text.apply(item);
            }

            @Override
            public T fromString(String string) {
                return null;
            }
        });
    }

    /**
     * Список для фильтра: первый пункт "Все ..." (значение null — фильтр не применяется),
     * дальше — все значения.
     */
    public static <T> void withAll(ComboBox<T> box, Collection<T> values, Function<T, String> text, String allText) {
        List<T> items = new ArrayList<>();
        items.add(null);
        items.addAll(values);
        box.getItems().setAll(items);
        box.setCellFactory(list -> cell(text, allText));
        box.setButtonCell(cell(text, allText));
        box.setValue(null);
    }

    public static String patient(Patient patient) {
        return patient.getFullName() + ", " + patient.getPhone();
    }

    public static String dentist(Dentist dentist) {
        return dentist.getFullName() + " — " + dentist.getSpecialization().getTitle()
                + ", каб. " + dentist.getCabinet() + ", " + dentist.getBranchName();
    }

    public static String procedure(ProcedureType type) {
        return type.getTitle() + " (" + type.getDurationMinutes() + " мин, "
                + Formats.money(type.getBasePrice()) + ")";
    }

    private static <T> ListCell<T> cell(Function<T, String> text, String allText) {
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(item == null ? allText : text.apply(item));
            }
        };
    }
}

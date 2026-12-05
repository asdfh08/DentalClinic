package ru.mirea.dentalclinic.fx;

import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;
import javafx.geometry.Insets;
import ru.mirea.dentalclinic.model.*;
import ru.mirea.dentalclinic.service.*;
import ru.mirea.dentalclinic.exception.ValidationException;

public final class CreationDialogs {
    private CreationDialogs() {}

    public static void patient(Window owner, PatientService service) {
        TextField name = new TextField(), phone = new TextField(), email = new TextField();
        DatePicker birth = new DatePicker();
        DatePickers.useDayMonthYear(birth);
        show(owner, "Добавить пациента", new String[]{"ФИО", "Телефон", "E-mail (необязательно)", "Дата рождения"},
                new Control[]{name, phone, email, birth}, () -> {
                    String dateText = birth.getEditor().getText();
                    java.time.LocalDate date = DatePickers.parseOrNull(dateText);
                    if (date == null) throw new ValidationException("укажите существующую дату рождения в формате ДД.ММ.ГГГГ");
                    service.create(name.getText(), phone.getText(), email.getText(), date);
                });
    }

    public static void dentist(Window owner, DentistService service, BranchService branches) {
        TextField name = new TextField(), phone = new TextField(), cabinet = new TextField();
        ComboBox<Specialization> specialization = new ComboBox<>();
        specialization.getItems().setAll(Specialization.values());
        Combos.display(specialization, Specialization::getTitle);
        ComboBox<Branch> branch = new ComboBox<>();
        branch.getItems().setAll(branches.findAll());
        if (branch.getItems().isEmpty())
            throw new ValidationException("сначала добавьте филиал на вкладке «Филиалы»");
        Combos.display(branch, Branch::toString);
        show(owner, "Добавить врача",
                new String[]{"ФИО", "Телефон", "Специализация", "Кабинет", "Филиал"},
                new Control[]{name, phone, specialization, cabinet, branch}, () -> {
                    if (branch.getValue() == null) throw new ValidationException("выберите филиал");
                    int room;
                    try { room = Integer.parseInt(cabinet.getText().trim()); }
                    catch (NumberFormatException e) { throw new ValidationException("кабинет должен быть целым числом"); }
                    service.create(name.getText(), phone.getText(), specialization.getValue(), room, branch.getValue().id());
                });
    }

    public static void branch(Window owner, BranchService service) {
        TextField name = new TextField(), address = new TextField(), phone = new TextField();
        show(owner, "Добавить филиал", new String[]{"Название", "Адрес", "Телефон"},
                new Control[]{name, address, phone},
                () -> service.create(name.getText(), address.getText(), phone.getText()));
    }

    private static void show(Window owner, String title, String[] labels, Control[] fields, Runnable save) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(title);
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));
        for (int i = 0; i < fields.length; i++) {
            grid.add(new Label(labels[i]), 0, i);
            fields[i].setPrefWidth(330);
            grid.add(fields[i], 1, i);
        }
        Label error = new Label();
        error.setWrapText(true);
        error.setMaxWidth(450);
        error.setStyle("-fx-text-fill: #b42318;");
        grid.add(error, 0, fields.length, 2, 1);
        dialog.getDialogPane().setContent(grid);
        ButtonType create = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(create).addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            try { save.run(); }
            catch (ru.mirea.dentalclinic.exception.AppException e) {
                event.consume();
                error.setText(Dialogs.sentence(e.getMessage()));
            }
        });
        dialog.showAndWait();
    }
}

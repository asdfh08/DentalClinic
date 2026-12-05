package ru.mirea.dentalclinic.fx.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import ru.mirea.dentalclinic.fx.Combos;
import ru.mirea.dentalclinic.fx.CreationDialogs;
import java.util.List;
import java.util.Locale;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Window;
import ru.mirea.dentalclinic.fx.Dialogs;
import ru.mirea.dentalclinic.fx.TableColumns;
import ru.mirea.dentalclinic.model.AgeCategory;
import ru.mirea.dentalclinic.model.Appointment;
import ru.mirea.dentalclinic.model.AppointmentStatus;
import ru.mirea.dentalclinic.model.Patient;
import ru.mirea.dentalclinic.model.ProcedureType;
import ru.mirea.dentalclinic.service.AppointmentService;
import ru.mirea.dentalclinic.service.PatientService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Контроллер вкладки "Пациенты" (patients.fxml): просмотр связанной сущности
 * и всех записей на приём выбранного пациента (связь appointments.patient_id -> patients.id).
 */
public class PatientsController {

    private final PatientService patientService;
    private final AppointmentService appointmentService;

    private final ObservableList<Patient> patients = FXCollections.observableArrayList();
    private final ObservableList<Appointment> patientAppointments = FXCollections.observableArrayList();

    private final FilteredList<Patient> filtered = new FilteredList<>(patients, value -> true);
    @FXML private TextField searchField;
    @FXML private ComboBox<AgeCategory> categoryFilter;
    @FXML
    private Label patientsCountLabel;
    @FXML
    private Label patientAppointmentsTitle;
    @FXML
    private Label patientAppointmentsPlaceholder;
    @FXML
    private TableView<Patient> patientsTable;
    @FXML
    private TableColumn<Patient, String> nameColumn;
    @FXML
    private TableColumn<Patient, String> phoneColumn;
    @FXML
    private TableColumn<Patient, String> emailColumn;
    @FXML
    private TableColumn<Patient, LocalDate> birthDateColumn;
    @FXML
    private TableColumn<Patient, Integer> ageColumn;
    @FXML
    private TableColumn<Patient, AgeCategory> categoryColumn;
    @FXML
    private TableView<Appointment> patientAppointmentsTable;
    @FXML
    private TableColumn<Appointment, LocalDateTime> timeColumn;
    @FXML
    private TableColumn<Appointment, String> dentistColumn;
    @FXML
    private TableColumn<Appointment, ProcedureType> procedureColumn;
    @FXML
    private TableColumn<Appointment, AppointmentStatus> statusColumn;
    @FXML
    private TableColumn<Appointment, BigDecimal> priceColumn;

    public PatientsController(PatientService patientService, AppointmentService appointmentService) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
    }

    @FXML
    private void initialize() {
        deleteButton.disableProperty().bind(patientsTable.getSelectionModel().selectedItemProperty().isNull());
        TableColumns.value(nameColumn, Patient::getFullName);
        TableColumns.value(phoneColumn, Patient::getPhone);
        TableColumns.value(emailColumn, patient -> patient.getEmail() == null ? "" : patient.getEmail());
        TableColumns.date(birthDateColumn, Patient::getBirthDate);
        TableColumns.value(ageColumn, Patient::getAge);
        TableColumns.titled(categoryColumn, Patient::getAgeCategory, AgeCategory::getTitle);
        SortedList<Patient> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(patientsTable.comparatorProperty());
        patientsTable.setItems(sorted);
        Combos.withAll(categoryFilter, List.of(AgeCategory.values()), AgeCategory::getTitle, "Все возрасты");
        searchField.textProperty().addListener((o, a, b) -> applyFilter());
        categoryFilter.valueProperty().addListener((o, a, b) -> applyFilter());
        patientsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumns.dateTime(timeColumn, Appointment::getAppointmentTime);
        TableColumns.value(dentistColumn, Appointment::getDentistName);
        TableColumns.titled(procedureColumn, Appointment::getProcedureType, ProcedureType::getTitle);
        TableColumns.status(statusColumn, Appointment::getStatus);
        TableColumns.money(priceColumn, Appointment::getPrice);
        patientAppointmentsTable.setItems(patientAppointments);
        patientAppointmentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        patientsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, patient) -> showAppointments(patient));

        refresh();
    }

    public void refresh() {
        Dialogs.run(window(), "Не удалось загрузить пациентов", () -> {
            Patient selected = patientsTable.getSelectionModel().getSelectedItem();
            patients.setAll(patientService.findAll());
            applyFilter();
            if (selected != null) {
                patients.stream()
                        .filter(patient -> patient.getId() == selected.getId())
                        .findFirst()
                        .ifPresent(patient -> patientsTable.getSelectionModel().select(patient));
            }
            showAppointments(patientsTable.getSelectionModel().getSelectedItem());
        });
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    private void showAppointments(Patient patient) {
        if (patient == null) {
            patientAppointmentsTitle.setText("Записи пациента на приём");
            patientAppointmentsPlaceholder.setText("Выберите пациента в таблице выше");
            patientAppointments.clear();
            return;
        }
        Dialogs.run(window(), "Не удалось загрузить записи пациента", () -> {
            patientAppointments.setAll(appointmentService.findByPatient(patient.getId()));
            patientAppointmentsPlaceholder.setText("У пациента нет записей на приём");
            patientAppointmentsTitle.setText("Записи пациента: " + patient.getFullName()
                    + " (" + patientAppointments.size() + ")");
        });
    }

    private Window window() {
        return patientsTable.getScene() == null ? null : patientsTable.getScene().getWindow();
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        filtered.setPredicate(value -> (value.getFullName() + " " + value.getPhone() + " " + value.getEmail()).toLowerCase(Locale.ROOT).contains(query)
                && (categoryFilter.getValue() == null || value.getAgeCategory() == categoryFilter.getValue()));
        patientsCountLabel.setText("Показано " + filtered.size() + " из " + patients.size());
        if (!filtered.contains(patientsTable.getSelectionModel().getSelectedItem())) {
            patientsTable.getSelectionModel().clearSelection();
            showAppointments(null);
        }
    }

    @FXML private void onReset() {
        searchField.clear();
        categoryFilter.setValue(null);

    }

    @FXML private Button deleteButton;

    @FXML private void onDelete() {
        Patient selected = patientsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(window(), "Удаление", "Сначала выберите строку в таблице");
            return;
        }
        Dialogs.run(window(), "Не удалось удалить", () -> {
            String message = selected.getFullName();
            message += "\nВместе с пациентом будет удалена история приёмов (" + patientService.countAppointments(selected.getId()) + "). При активных записях удаление запрещено.";
            if (Dialogs.confirmDelete(window(), "Удалить выбранную запись?", message)) {
                patientService.delete(selected.getId());
                refresh();
            }
        });
    }

    @FXML private void onAdd() {
        Dialogs.run(window(), "Не удалось открыть форму", () -> {
            CreationDialogs.patient(window(), patientService);
            refresh();
        });
    }
}

package ru.mirea.dentalclinic.fx;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import ru.mirea.dentalclinic.exception.DataAccessException;
import ru.mirea.dentalclinic.fx.controller.AppointmentFormController;
import ru.mirea.dentalclinic.fx.controller.AppointmentsController;
import ru.mirea.dentalclinic.fx.controller.DentistsController;
import ru.mirea.dentalclinic.fx.controller.MainController;
import ru.mirea.dentalclinic.fx.controller.PatientsController;
import ru.mirea.dentalclinic.fx.controller.StatisticsController;
import ru.mirea.dentalclinic.repository.AppointmentRepository;
import ru.mirea.dentalclinic.repository.DentistRepository;
import ru.mirea.dentalclinic.repository.PatientRepository;
import ru.mirea.dentalclinic.service.AppointmentService;
import ru.mirea.dentalclinic.service.CsvExportService;
import ru.mirea.dentalclinic.service.DentistService;
import ru.mirea.dentalclinic.service.PatientService;
import ru.mirea.dentalclinic.service.StatisticsService;

import java.io.IOException;
import ru.mirea.dentalclinic.fx.controller.BranchesController;
import ru.mirea.dentalclinic.service.BranchService;
import ru.mirea.dentalclinic.repository.BranchRepository;
import java.net.URL;

/**
 * Сборка слоёв приложения: Repository (DAO) -> Service -> Controller.
 *
 * Объекты сервисов создаются один раз. FXMLLoader создаёт контроллеры через
 * {@link #createController(Class)}, поэтому каждый контроллер получает нужные ему
 * сервисы через конструктор, а не создаёт их сам.
 */
public class AppContext {

    private static final String VIEW_PATH = "/ru/mirea/dentalclinic/fx/view/";
    private static final String CSS_PATH = "/ru/mirea/dentalclinic/fx/css/app.css";

    private final PatientService patientService;
    private final DentistService dentistService;
    private final AppointmentService appointmentService;
    private final StatisticsService statisticsService;
    private final CsvExportService csvExportService;

    public AppContext() {
        // Слой доступа к данным (JDBC, DAO)
        PatientRepository patientRepository = new PatientRepository();
        DentistRepository dentistRepository = new DentistRepository();
        AppointmentRepository appointmentRepository = new AppointmentRepository();

        // Слой бизнес-логики
        patientService = new PatientService(patientRepository, appointmentRepository);
        dentistService = new DentistService(dentistRepository, appointmentRepository);
        appointmentService = new AppointmentService(appointmentRepository, patientService, dentistService);
        statisticsService = new StatisticsService(patientService, dentistService, appointmentService);
        csvExportService = new CsvExportService();
    }

    /** Загрузка FXML-файла из папки view; контроллеры создаются фабрикой этого класса. */
    public FXMLLoader loader(String fxmlFile) {
        URL location = AppContext.class.getResource(VIEW_PATH + fxmlFile);
        if (location == null) {
            throw new DataAccessException("не найден файл интерфейса " + fxmlFile);
        }
        FXMLLoader loader = new FXMLLoader(location);
        loader.setControllerFactory(this::createController);
        return loader;
    }

    public Parent load(FXMLLoader loader) {
        try {
            return loader.load();
        } catch (IOException e) {
            throw new DataAccessException("не удалось загрузить интерфейс " + loader.getLocation()
                    + ": " + e.getMessage(), e);
        }
    }

    public String stylesheet() {
        return AppContext.class.getResource(CSS_PATH).toExternalForm();
    }

    /** Фабрика контроллеров для FXMLLoader (в том числе для вложенных fx:include). */
    private Object createController(Class<?> type) {
        if (type == BranchesController.class) return new BranchesController(new BranchService(new BranchRepository()));
        if (type == MainController.class) {
            return new MainController(this);
        }
        if (type == AppointmentsController.class) {
            return new AppointmentsController(this, appointmentService, patientService,
                    dentistService, csvExportService);
        }
        if (type == AppointmentFormController.class) {
            return new AppointmentFormController(appointmentService, patientService, dentistService);
        }
        if (type == PatientsController.class) {
            return new PatientsController(patientService, appointmentService);
        }
        if (type == DentistsController.class) {
            return new DentistsController(dentistService, appointmentService);
        }
        if (type == StatisticsController.class) {
            return new StatisticsController(statisticsService);
        }
        throw new IllegalArgumentException("неизвестный контроллер: " + type.getName());
    }
}

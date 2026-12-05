package ru.mirea.dentalclinic.service;

import ru.mirea.dentalclinic.exception.BusinessException;
import ru.mirea.dentalclinic.exception.EntityNotFoundException;
import ru.mirea.dentalclinic.exception.ValidationException;
import ru.mirea.dentalclinic.model.AgeCategory;
import ru.mirea.dentalclinic.model.Patient;
import ru.mirea.dentalclinic.repository.AppointmentRepository;
import ru.mirea.dentalclinic.repository.PatientRepository;

import java.time.LocalDate;
import java.util.List;

/**
 * Слой Service для пациентов: проверка данных и бизнес-правила.
 * SQL-запросов здесь нет — только вызовы репозиториев.
 */
public class PatientService {

    private static final int MAX_AGE = 120;

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;

    public PatientService(PatientRepository patientRepository, AppointmentRepository appointmentRepository) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
    }

    /** Создание пациента. БП-9: данные проходят проверку до обращения к базе данных. */
    public Patient create(String fullName, String phone, String email, LocalDate birthDate) {
        String normalizedName = normalizeName(fullName);
        String normalizedPhone = normalizePhone(phone);
        String normalizedEmail = normalizeEmail(email);
        validateBirthDate(birthDate);

        Patient patient = new Patient(normalizedName, normalizedPhone, normalizedEmail, birthDate);
        patientRepository.save(patient);
        return patient;
    }

    public List<Patient> findAll() {
        return patientRepository.findAll();
    }

    /** БП-1: обращение к несуществующему пациенту приводит к понятной ошибке. */
    public Patient getById(int id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Пациент", id));
    }

    public Patient update(int id, String fullName, String phone, String email, LocalDate birthDate) {
        Patient patient = getById(id);

        patient.setFullName(normalizeName(fullName));
        patient.setPhone(normalizePhone(phone));
        patient.setEmail(normalizeEmail(email));
        validateBirthDate(birthDate);
        patient.setBirthDate(birthDate);

        patientRepository.update(patient);
        return patient;
    }

    /**
     * БП-8: нельзя удалить пациента, у которого есть активные записи на приём.
     * Завершённая история приёмов удаляется вместе с пациентом (ON DELETE CASCADE).
     */
    public void delete(int id) {
        Patient patient = getById(id);
        long activeAppointments = appointmentRepository.countActiveByPatientId(id);

        if (activeAppointments > 0) {
            throw new BusinessException("нельзя удалить пациента " + patient.getFullName()
                    + ": у него есть активные записи на приём (" + activeAppointments + " шт.)."
                    + " Сначала отмените или завершите их");
        }
        if (!patientRepository.deleteById(id))
            throw new BusinessException("пациент уже удалён или у него появились активные записи. Обновите список");
    }

    /** Сколько записей всего числится за пациентом (для предупреждения перед удалением). */
    public int countAppointments(int patientId) {
        return appointmentRepository.findByPatientId(patientId).size();
    }

    /** Поиск пациентов по части ФИО. */
    public List<Patient> searchByName(String part) {
        requireSearchQuery(part);
        return patientRepository.findByNameLike(part.trim());
    }

    /** Поиск пациентов по части номера телефона. */
    public List<Patient> searchByPhone(String part) {
        requireSearchQuery(part);
        return patientRepository.findByPhoneLike(part.trim());
    }

    // ------------------------------------------------------------------
    // Сортировка (прямая и обратная — см. enum PatientSort)
    // ------------------------------------------------------------------

    /** Сортировка коллекции пациентов (Java Collections Framework + Stream API). */
    public List<Patient> findAllSorted(PatientSort sort) {
        if (sort == null) {
            throw new ValidationException("способ сортировки не указан");
        }
        return patientRepository.findAll().stream()
                .sorted(sort.getComparator())
                .toList();
    }

    // ------------------------------------------------------------------
    // Фильтрация
    // ------------------------------------------------------------------

    /** Фильтр по возрастной категории (enum AgeCategory). */
    public List<Patient> filterByAgeCategory(AgeCategory category) {
        if (category == null) {
            throw new ValidationException("возрастная категория не указана");
        }
        return patientRepository.findAll().stream()
                .filter(patient -> patient.getAgeCategory() == category)
                .sorted(PatientSort.AGE_ASC.getComparator())
                .toList();
    }

    /** Фильтр по диапазону возраста в полных годах (границы включаются). */
    public List<Patient> filterByAgeRange(int minAge, int maxAge) {
        if (minAge < 0 || maxAge > MAX_AGE) {
            throw new ValidationException("возраст должен быть в диапазоне от 0 до " + MAX_AGE);
        }
        if (maxAge < minAge) {
            throw new ValidationException("максимальный возраст (" + maxAge
                    + ") меньше минимального (" + minAge + ")");
        }
        return patientRepository.findAll().stream()
                .filter(patient -> patient.getAge() >= minAge && patient.getAge() <= maxAge)
                .sorted(PatientSort.AGE_ASC.getComparator())
                .toList();
    }

    /** Фильтр по наличию e-mail: true — указан, false — не указан. */
    public List<Patient> filterByEmailPresence(boolean hasEmail) {
        return patientRepository.findAll().stream()
                .filter(patient -> (patient.getEmail() != null && !patient.getEmail().isBlank()) == hasEmail)
                .sorted(PatientSort.NAME_ASC.getComparator())
                .toList();
    }

    /** Фильтр: только пациенты, у которых есть активные (предстоящие) записи на приём. */
    public List<Patient> filterWithActiveAppointments() {
        return patientRepository.findAll().stream()
                .filter(patient -> appointmentRepository.countActiveByPatientId(patient.getId()) > 0)
                .sorted(PatientSort.NAME_ASC.getComparator())
                .toList();
    }

    public long count() {
        return patientRepository.count();
    }

    // ------------------------------------------------------------------
    // Проверки данных
    // ------------------------------------------------------------------

    private String normalizeName(String value) {
        return PersonValidation.fullName(value);
    }

    private String normalizePhone(String value) {
        return PersonValidation.phone(value);
    }

    private String normalizeEmail(String value) {
        return PersonValidation.email(value);
    }

    private void validateBirthDate(LocalDate birthDate) {
        if (birthDate == null) {
            throw new ValidationException("дата рождения обязательна для заполнения");
        }
        if (birthDate.isAfter(LocalDate.now())) {
            throw new ValidationException("дата рождения не может быть в будущем");
        }
        if (birthDate.isBefore(LocalDate.now().minusYears(MAX_AGE))) {
            throw new ValidationException("дата рождения слишком давняя (возраст больше " + MAX_AGE + " лет)");
        }
    }

    private void requireSearchQuery(String part) {
        if (part == null || part.isBlank()) {
            throw new ValidationException("поисковый запрос не может быть пустым");
        }
    }
}

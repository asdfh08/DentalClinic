package ru.mirea.dentalclinic.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.dentalclinic.domain.Appointment;
import ru.mirea.dentalclinic.domain.AppointmentStatus;
import ru.mirea.dentalclinic.domain.Dentist;
import ru.mirea.dentalclinic.domain.ProcedureType;
import ru.mirea.dentalclinic.domain.Specialization;
import ru.mirea.dentalclinic.domain.UrgencyLevel;
import ru.mirea.dentalclinic.error.BadRequestException;
import ru.mirea.dentalclinic.repository.AppointmentRepository;
import ru.mirea.dentalclinic.repository.DentistRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Тест поиска и безопасной фильтрации (Criteria API, без конкатенации SQL). */
@SpringBootTest
@Transactional
class AppointmentFilterTest {

    @Autowired
    private AppointmentRepository appointments;
    @Autowired
    private DentistRepository dentists;

    private Dentist dentist;

    @BeforeEach
    void setUp() {
        dentist = new Dentist();
        dentist.setCode("T-001");
        dentist.setFullName("Тестов Врач Сергеевич");
        dentist.setPhone("+79990000001");
        dentist.setSpecialization(Specialization.THERAPIST);
        dentist.setCabinet(1);
        dentist.setBranch("Тестовый");
        dentists.saveAndFlush(dentist);

        save("T-1", "Иванов Алексей", "+79001110001", AppointmentStatus.CREATED, "1500.00", true, Set.of("срочно"), false, UrgencyLevel.LOW);
        save("T-2", "Петрова Мария", "+79001110002", AppointmentStatus.CONFIRMED, "7500.00", false, Set.of("vip", "срочно"), false, UrgencyLevel.HIGH);
        save("T-3", "Сидоров 100% Игорь", "+79001110003", AppointmentStatus.COMPLETED, "14000.00", false, Set.of(), true, UrgencyLevel.CRITICAL);
    }

    private void save(String code, String patient, String phone, AppointmentStatus status, String price,
                      boolean firstVisit, Set<String> tags, boolean archived, UrgencyLevel urgency) {
        Appointment a = new Appointment();
        a.setCode(code);
        a.setPatientFullName(patient);
        a.setPatientPhone(phone);
        a.setDentist(dentist);
        a.setAppointmentTime(LocalDateTime.of(2026, 12, 7, 9, 0).plusHours(appointments.count()));
        a.setProcedureType(ProcedureType.CONSULTATION);
        a.setStatus(status);
        a.setPrice(new BigDecimal(price));
        a.setFirstVisit(firstVisit);
        a.setUrgencyLevel(urgency);
        a.getTags().addAll(tags);
        if (archived) {
            a.archive();
        }
        appointments.saveAndFlush(a);
    }

    private List<String> codes(AppointmentFilter f) {
        Page<Appointment> page = appointments.findAll(AppointmentSpecifications.from(f),
                PageRequest.of(0, 50, Sort.by("code")));
        return page.getContent().stream().map(Appointment::getCode).toList();
    }

    private AppointmentFilter filter(String q, AppointmentStatus status, Boolean firstVisit, String tag,
                                     ArchiveMode archive, CompareOp op, BigDecimal price, UrgencyLevel urgency) {
        return new AppointmentFilter(q, null, status, firstVisit, urgency, tag, archive, op, price, null, null);
    }

    @Test
    void defaultShowsOnlyActiveRecords() {
        assertEquals(List.of("T-1", "T-2"), codes(AppointmentFilter.empty()));
    }

    @Test
    void archiveModesWork() {
        assertEquals(List.of("T-3"), codes(filter(null, null, null, null, ArchiveMode.ARCHIVED, null, null, null)));
        assertEquals(List.of("T-1", "T-2", "T-3"), codes(filter(null, null, null, null, ArchiveMode.ALL, null, null, null)));
    }

    @Test
    void freeTextSearchIsCaseInsensitiveAndMatchesSeveralFields() {
        assertEquals(List.of("T-1"), codes(filter("иванов", null, null, null, null, null, null, null)));
        assertEquals(List.of("T-2"), codes(filter("110002", null, null, null, null, null, null, null)));
        assertEquals(List.of("T-1", "T-2"), codes(filter("тестов", null, null, null, null, null, null, null)));
    }

    @Test
    void likeWildcardsInUserInputAreEscaped() {
        assertEquals(List.of(), codes(filter("%", null, null, null, ArchiveMode.ACTIVE, null, null, null)));
        assertEquals(List.of("T-3"), codes(filter("100%", null, null, null, ArchiveMode.ALL, null, null, null)));
        assertEquals(List.of(), codes(filter("' OR '1'='1", null, null, null, ArchiveMode.ALL, null, null, null)));
    }

    @Test
    void filtersByStatusFlagTagAndUrgency() {
        assertEquals(List.of("T-2"), codes(filter(null, AppointmentStatus.CONFIRMED, null, null, null, null, null, null)));
        assertEquals(List.of("T-1"), codes(filter(null, null, true, null, null, null, null, null)));
        assertEquals(List.of("T-1", "T-2"), codes(filter(null, null, null, "СРОЧНО", null, null, null, null)));
        assertEquals(List.of("T-2"), codes(filter(null, null, null, "vip", null, null, null, null)));
        assertEquals(List.of("T-2"), codes(filter(null, null, null, null, null, null, null, UrgencyLevel.HIGH)));
    }

    @Test
    void filtersByNumericIndicatorWithComparisonOperators() {
        BigDecimal v = new BigDecimal("7500.00");
        assertEquals(List.of("T-2"), codes(filter(null, null, null, null, null, CompareOp.GTE, v, null)));
        assertEquals(List.of("T-1"), codes(filter(null, null, null, null, null, CompareOp.LT, v, null)));
        assertEquals(List.of("T-2"), codes(filter(null, null, null, null, null, CompareOp.EQ, v, null)));
        assertEquals(List.of("T-1"), codes(filter(null, null, null, null, null, CompareOp.NE, v, null)));
    }

    @Test
    void invalidFilterCombinationIsRejected() {
        AppointmentFilter f = filter(null, null, null, null, null, CompareOp.GT, null, null);
        assertThrows(BadRequestException.class, f::validate);
    }

    @Test
    void sortingUsesWhitelistOnly() {
        Map<String, String> allowed = Map.of("price", "price", "status", "status", "code", "code");
        Pageable p = PageParams.of(0, 1000, List.of("price,desc", "status"), allowed, Sort.by("code"), 100);
        assertEquals(100, p.getPageSize());
        assertEquals(Sort.Direction.DESC, p.getSort().getOrderFor("price").getDirection());
        assertEquals(Sort.Direction.ASC, p.getSort().getOrderFor("status").getDirection());
        assertThrows(BadRequestException.class,
                () -> PageParams.of(0, 10, List.of("password,desc"), allowed, Sort.by("code"), 100));
        assertThrows(BadRequestException.class,
                () -> PageParams.of(0, 10, List.of("price; drop table users"), allowed, Sort.by("code"), 100));
    }
}

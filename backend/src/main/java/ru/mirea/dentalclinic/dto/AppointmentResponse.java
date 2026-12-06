package ru.mirea.dentalclinic.dto;

import ru.mirea.dentalclinic.domain.Appointment;
import ru.mirea.dentalclinic.domain.AppointmentStatus;
import ru.mirea.dentalclinic.domain.ProcedureType;
import ru.mirea.dentalclinic.domain.UrgencyLevel;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Ответ API по записи. JPA-сущность наружу не отдаётся. */
public record AppointmentResponse(
        UUID id, String code, String patientFullName, String patientPhone, String patientEmail,
        DentistSummary dentist, LocalDateTime appointmentTime, LocalDateTime endTime,
        ProcedureType procedureType, String procedureTitle, AppointmentStatus status, String statusTitle,
        BigDecimal price, boolean firstVisit, UrgencyLevel urgencyLevel, String urgencyTitle, int urgencyScore,
        String complaint, Set<String> tags, boolean archived, Instant archivedAt,
        Instant createdAt, Instant updatedAt, Long version) {

    public static AppointmentResponse from(Appointment a) {
        return new AppointmentResponse(a.getId(), a.getCode(), a.getPatientFullName(), a.getPatientPhone(),
                a.getPatientEmail(), DentistSummary.from(a.getDentist()), a.getAppointmentTime(), a.getEndTime(),
                a.getProcedureType(), a.getProcedureType().getTitle(), a.getStatus(), a.getStatus().getTitle(),
                a.getPrice(), a.isFirstVisit(), a.getUrgencyLevel(), a.getUrgencyLevel().getTitle(), a.getUrgencyScore(),
                a.getComplaint(), new TreeSet<>(a.getTags()), a.isArchived(), a.getArchivedAt(),
                a.getCreatedAt(), a.getUpdatedAt(), a.getVersion());
    }
}

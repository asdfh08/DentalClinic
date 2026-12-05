package ru.mirea.dentalclinic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.dentalclinic.domain.AppointmentStatus;
import ru.mirea.dentalclinic.domain.ProcedureType;
import ru.mirea.dentalclinic.domain.Role;
import ru.mirea.dentalclinic.domain.Specialization;
import ru.mirea.dentalclinic.domain.UrgencyLevel;
import ru.mirea.dentalclinic.security.Access;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Перечисления для клиентов (веб-интерфейс, Android): коды и русские названия. */
@RestController
@RequestMapping("/api/meta")
@Tag(name = "Справочные перечисления")
@PreAuthorize(Access.READ)
public class MetaController {

    public record Option(String code, String title) {
    }

    public record StatusOption(String code, String title, List<AppointmentStatus> allowedTransitions) {
    }

    public record ProcedureOption(String code, String title, int durationMinutes, BigDecimal basePrice) {
    }

    @Operation(summary = "Статусы, процедуры, специализации, уровни срочности, роли")
    @GetMapping
    public Map<String, Object> meta() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("statuses", Arrays.stream(AppointmentStatus.values())
                .map(s -> new StatusOption(s.name(), s.getTitle(), s.allowedTransitions())).toList());
        result.put("procedures", Arrays.stream(ProcedureType.values())
                .map(p -> new ProcedureOption(p.name(), p.getTitle(), p.getDurationMinutes(), p.getBasePrice())).toList());
        result.put("specializations", Arrays.stream(Specialization.values())
                .map(s -> new Option(s.name(), s.getTitle())).toList());
        result.put("urgencyLevels", Arrays.stream(UrgencyLevel.values())
                .map(u -> new Option(u.name(), u.getTitle())).toList());
        result.put("roles", Arrays.stream(Role.values()).map(r -> new Option(r.name(), r.getTitle())).toList());
        return result;
    }
}

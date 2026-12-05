package ru.mirea.dentalclinic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.dentalclinic.config.AppProperties;
import ru.mirea.dentalclinic.domain.Specialization;
import ru.mirea.dentalclinic.dto.DentistRequest;
import ru.mirea.dentalclinic.dto.DentistResponse;
import ru.mirea.dentalclinic.dto.PageResponse;
import ru.mirea.dentalclinic.filter.PageParams;
import ru.mirea.dentalclinic.security.Access;
import ru.mirea.dentalclinic.service.DentistService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Справочник врачей (в задании «references»). */
@RestController
@RequestMapping("/api/dentists")
@Tag(name = "Справочник врачей")
@PreAuthorize(Access.READ)
public class DentistController {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "fullName", "fullName", "code", "code", "branch", "branch",
            "specialization", "specialization", "cabinet", "cabinet", "createdAt", "createdAt");

    private final DentistService service;
    private final AppProperties props;

    public DentistController(DentistService service, AppProperties props) {
        this.service = service;
        this.props = props;
    }

    @Operation(summary = "Список врачей (поиск, фильтры, сортировка, пагинация)")
    @GetMapping
    public PageResponse<DentistResponse> list(@RequestParam(required = false) String q,
                                              @RequestParam(required = false) Specialization specialization,
                                              @RequestParam(required = false) Boolean active,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "50") int size,
                                              @RequestParam(required = false) List<String> sort) {
        Pageable pageable = PageParams.of(page, size, sort, SORT_FIELDS,
                Sort.by(Sort.Order.asc("fullName")), props.maxPageSize());
        return service.search(q, specialization, active, pageable);
    }

    @Operation(summary = "Карточка врача")
    @GetMapping("/{id}")
    public DentistResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @Operation(summary = "Создание врача (администратор)")
    @PostMapping
    @PreAuthorize(Access.ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public DentistResponse create(@Valid @RequestBody DentistRequest request) {
        return service.create(request);
    }

    @Operation(summary = "Изменение врача (администратор, обязателен version)")
    @PutMapping("/{id}")
    @PreAuthorize(Access.ADMIN)
    public DentistResponse update(@PathVariable UUID id, @Valid @RequestBody DentistRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Включение врача (администратор)")
    @PostMapping("/{id}/enable")
    @PreAuthorize(Access.ADMIN)
    public DentistResponse enable(@PathVariable UUID id) {
        return service.setActive(id, true);
    }

    @Operation(summary = "Отключение врача без удаления (администратор)")
    @PostMapping("/{id}/disable")
    @PreAuthorize(Access.ADMIN)
    public DentistResponse disable(@PathVariable UUID id) {
        return service.setActive(id, false);
    }
}

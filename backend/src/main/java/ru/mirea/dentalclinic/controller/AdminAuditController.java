package ru.mirea.dentalclinic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.dentalclinic.config.AppProperties;
import ru.mirea.dentalclinic.dto.AuditEventResponse;
import ru.mirea.dentalclinic.dto.PageResponse;
import ru.mirea.dentalclinic.filter.AuditFilter;
import ru.mirea.dentalclinic.filter.PageParams;
import ru.mirea.dentalclinic.security.Access;
import ru.mirea.dentalclinic.service.AuditService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/audit")
@Tag(name = "Журнал аудита")
@PreAuthorize(Access.ADMIN)
public class AdminAuditController {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "createdAt", "createdAt", "eventType", "eventType", "username", "username", "entityType", "entityType");

    private final AuditService service;
    private final AppProperties props;

    public AdminAuditController(AuditService service, AppProperties props) {
        this.service = service;
        this.props = props;
    }

    @Operation(summary = "Журнал аудита: поиск, фильтры, сортировка, пагинация (только администратор)")
    @GetMapping
    public PageResponse<AuditEventResponse> list(@ParameterObject AuditFilter filter,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size,
                                                 @RequestParam(required = false) List<String> sort) {
        Pageable pageable = PageParams.of(page, size, sort, SORT_FIELDS,
                Sort.by(Sort.Order.desc("createdAt")), props.maxPageSize());
        return service.search(filter, pageable);
    }
}

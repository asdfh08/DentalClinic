package ru.mirea.dentalclinic.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
import ru.mirea.dentalclinic.dto.BranchRequest;
import ru.mirea.dentalclinic.dto.BranchResponse;
import ru.mirea.dentalclinic.dto.PageResponse;
import ru.mirea.dentalclinic.filter.ActiveMode;
import ru.mirea.dentalclinic.security.Access;
import ru.mirea.dentalclinic.service.BranchService;

import java.util.UUID;

@RestController
@RequestMapping("/api/branches")
@Tag(name = "Филиалы")
@PreAuthorize(Access.READ)
public class BranchController {

    private final BranchService service;

    public BranchController(BranchService service) {
        this.service = service;
    }

    @Operation(summary = "Список филиалов: поиск, фильтр по статусу, пагинация")
    @GetMapping
    public PageResponse<BranchResponse> list(@RequestParam(required = false) String q,
                                             @RequestParam(defaultValue = "ACTIVE") ActiveMode mode,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return service.list(q, mode, page, size);
    }

    @Operation(summary = "Карточка филиала")
    @GetMapping("/{id}")
    public BranchResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @Operation(summary = "Создание филиала")
    @PostMapping
    @PreAuthorize(Access.EDIT)
    @ResponseStatus(HttpStatus.CREATED)
    public BranchResponse create(@Valid @RequestBody BranchRequest request) {
        return service.create(request);
    }

    @Operation(summary = "Изменение филиала")
    @PutMapping("/{id}")
    @PreAuthorize(Access.EDIT)
    public BranchResponse update(@PathVariable UUID id, @Valid @RequestBody BranchRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Отключение филиала (нельзя, если в нём есть действующие врачи)")
    @PostMapping("/{id}/disable")
    @PreAuthorize(Access.ADMIN)
    public BranchResponse disable(@PathVariable UUID id) {
        return service.disable(id);
    }

    @Operation(summary = "Включение филиала")
    @PostMapping("/{id}/enable")
    @PreAuthorize(Access.ADMIN)
    public BranchResponse enable(@PathVariable UUID id) {
        return service.enable(id);
    }
}

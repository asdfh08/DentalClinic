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
import ru.mirea.dentalclinic.dto.PageResponse;
import ru.mirea.dentalclinic.dto.UserCreateRequest;
import ru.mirea.dentalclinic.dto.UserResponse;
import ru.mirea.dentalclinic.dto.UserUpdateRequest;
import ru.mirea.dentalclinic.dto.UserWithPasswordResponse;
import ru.mirea.dentalclinic.filter.PageParams;
import ru.mirea.dentalclinic.security.Access;
import ru.mirea.dentalclinic.service.UserAdminService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Администрирование пользователей")
@PreAuthorize(Access.ADMIN)
public class AdminUserController {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "email", "email", "fullName", "fullName", "createdAt", "createdAt", "lastLoginAt", "lastLoginAt");

    private final UserAdminService service;
    private final AppProperties props;

    public AdminUserController(UserAdminService service, AppProperties props) {
        this.service = service;
        this.props = props;
    }

    @Operation(summary = "Пользователи с пагинацией")
    @GetMapping
    public PageResponse<UserResponse> list(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) Boolean active,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(required = false) List<String> sort) {
        Pageable pageable = PageParams.of(page, size, sort, SORT_FIELDS,
                Sort.by(Sort.Order.asc("email")), props.maxPageSize());
        return service.list(q, active, pageable);
    }

    @Operation(summary = "Карточка пользователя")
    @GetMapping("/{id}")
    public UserResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @Operation(summary = "Создание пользователя; временный пароль возвращается один раз")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserWithPasswordResponse create(@Valid @RequestBody UserCreateRequest request) {
        return service.create(request);
    }

    @Operation(summary = "Изменение имени, логина, ролей и признака активности")
    @PutMapping("/{id}")
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UserUpdateRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Сброс пароля: создаётся новый временный пароль")
    @PostMapping("/{id}/reset-password")
    public UserWithPasswordResponse resetPassword(@PathVariable UUID id) {
        return service.resetPassword(id);
    }
}

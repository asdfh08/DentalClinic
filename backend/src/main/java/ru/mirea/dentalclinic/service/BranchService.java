package ru.mirea.dentalclinic.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.dentalclinic.domain.AuditType;
import ru.mirea.dentalclinic.domain.Branch;
import ru.mirea.dentalclinic.dto.BranchRequest;
import ru.mirea.dentalclinic.dto.BranchResponse;
import ru.mirea.dentalclinic.dto.PageResponse;
import ru.mirea.dentalclinic.error.BranchConflictException;
import ru.mirea.dentalclinic.error.NotFoundException;
import ru.mirea.dentalclinic.filter.ActiveMode;
import ru.mirea.dentalclinic.repository.BranchRepository;

import java.util.UUID;

/**
 * Справочник филиалов. Правила: код и название уникальны, филиал не удаляется, а отключается,
 * отключить филиал с действующими врачами нельзя, изменение защищено версией (оптимистичная блокировка).
 */
@Service
public class BranchService {

    private static final String ENTITY = "Branch";
    private static final int MAX_PAGE_SIZE = 100;

    private final BranchRepository branches;
    private final AuditService audit;

    public BranchService(BranchRepository branches, AuditService audit) {
        this.branches = branches;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<BranchResponse> list(String query, ActiveMode mode, int page, int size) {
        String text = query == null ? "" : query.trim().toLowerCase();
        String pattern = "%" + text + "%";
        boolean showActive = mode != ActiveMode.DISABLED;
        boolean showDisabled = mode != ActiveMode.ACTIVE;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("name").ascending());
        Page<Branch> result = branches.search(pattern, showActive, showDisabled, pageable);
        return PageResponse.of(result.map(BranchResponse::from));
    }

    @Transactional(readOnly = true)
    public BranchResponse get(UUID id) {
        return BranchResponse.from(load(id));
    }

    @Transactional
    public BranchResponse create(BranchRequest r) {
        String name = r.name().trim();
        if (branches.existsByNameIgnoreCase(name)) {
            throw new BranchConflictException("Филиал с названием «" + name + "» уже существует");
        }
        Branch branch = new Branch();
        branch.setCode(resolveNewCode(r.code()));
        apply(branch, r);
        Branch saved = branches.saveAndFlush(branch);
        audit.record(AuditType.BRANCH_CREATED, ENTITY, saved.getId(), "Создан филиал " + saved.getName());
        return BranchResponse.from(saved);
    }

    @Transactional
    public BranchResponse update(UUID id, BranchRequest r) {
        Branch branch = load(id);
        if (r.version() != null && !r.version().equals(branch.getVersion())) {
            throw new BranchConflictException("Данные филиала уже изменили. Обновите страницу и повторите");
        }
        String name = r.name().trim();
        if (branches.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BranchConflictException("Филиал с названием «" + name + "» уже существует");
        }
        String code = r.code() == null ? "" : r.code().trim();
        if (!code.isEmpty() && !code.equalsIgnoreCase(branch.getCode())) {
            if (branches.existsByCodeIgnoreCaseAndIdNot(code, id)) {
                throw new BranchConflictException("Код «" + code + "» уже занят");
            }
            branch.setCode(code);
        }
        boolean renamed = !name.equals(branch.getName());
        apply(branch, r);
        Branch saved = branches.saveAndFlush(branch);
        if (renamed) {
            branches.renameInDentists(saved.getId(), saved.getName());
        }
        audit.record(AuditType.BRANCH_UPDATED, ENTITY, id, "Изменён филиал " + saved.getName());
        return BranchResponse.from(saved);
    }

    @Transactional
    public BranchResponse disable(UUID id) {
        Branch branch = load(id);
        if (!branch.isActive()) {
            throw new BranchConflictException("Филиал уже отключён");
        }
        long dentists = branches.countActiveDentists(id, branch.getName());
        if (dentists > 0) {
            throw new BranchConflictException("Нельзя отключить филиал: в нём работают действующие врачи (" + dentists + ")");
        }
        branch.setActive(false);
        Branch saved = branches.saveAndFlush(branch);
        audit.record(AuditType.BRANCH_DISABLED, ENTITY, id, "Отключён филиал " + saved.getName());
        return BranchResponse.from(saved);
    }

    @Transactional
    public BranchResponse enable(UUID id) {
        Branch branch = load(id);
        if (branch.isActive()) {
            throw new BranchConflictException("Филиал уже действует");
        }
        branch.setActive(true);
        Branch saved = branches.saveAndFlush(branch);
        audit.record(AuditType.BRANCH_ENABLED, ENTITY, id, "Включён филиал " + saved.getName());
        return BranchResponse.from(saved);
    }

    private Branch load(UUID id) {
        return branches.findById(id).orElseThrow(() -> new NotFoundException("Филиал не найден"));
    }

    private void apply(Branch branch, BranchRequest r) {
        branch.setName(r.name().trim());
        branch.setCity(r.city().trim());
        branch.setAddress(r.address().trim());
        String phone = r.phone() == null ? "" : r.phone().trim();
        branch.setPhone(phone.isEmpty() ? null : phone);
    }

    /** Свой код, если указан, иначе следующий свободный BR-001, BR-002 и т.д. */
    private String resolveNewCode(String requested) {
        String code = requested == null ? "" : requested.trim();
        if (!code.isEmpty()) {
            if (branches.existsByCodeIgnoreCase(code)) {
                throw new BranchConflictException("Код «" + code + "» уже занят");
            }
            return code;
        }
        long number = branches.count() + 1;
        String generated = String.format("BR-%03d", number);
        while (branches.existsByCodeIgnoreCase(generated)) {
            generated = String.format("BR-%03d", ++number);
        }
        return generated;
    }
}

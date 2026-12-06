package ru.mirea.dentalclinic.dto;

import ru.mirea.dentalclinic.domain.Branch;

import java.util.UUID;

/** Краткие данные филиала внутри карточки врача. */
public record BranchSummary(UUID id, String code, String name, String city, boolean active) {

    public static BranchSummary from(Branch b) {
        return new BranchSummary(b.getId(), b.getCode(), b.getName(), b.getCity(), b.isActive());
    }
}

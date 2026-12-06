package ru.mirea.dentalclinic.dto;

import ru.mirea.dentalclinic.domain.Branch;

import java.time.Instant;
import java.util.UUID;

public record BranchResponse(UUID id, String code, String name, String city, String address, String phone,
                             boolean active, Instant createdAt, Instant updatedAt, Long version) {

    public static BranchResponse from(Branch b) {
        return new BranchResponse(b.getId(), b.getCode(), b.getName(), b.getCity(), b.getAddress(), b.getPhone(),
                b.isActive(), b.getCreatedAt(), b.getUpdatedAt(), b.getVersion());
    }
}

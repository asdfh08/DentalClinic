package ru.mirea.dentalclinic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.mirea.dentalclinic.domain.Dentist;

import java.util.Optional;
import java.util.UUID;

public interface DentistRepository extends JpaRepository<Dentist, UUID>, JpaSpecificationExecutor<Dentist> {

    boolean existsByCode(String code);

    boolean existsByPhone(String phone);

    Optional<Dentist> findByCodeIgnoreCase(String code);
}

package ru.mirea.dentalclinic.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.dentalclinic.domain.Branch;

import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    /** Поиск по коду, названию, городу и адресу. pattern уже в нижнем регистре и вида %текст%. */
    @Query("""
            select b from Branch b
            where ((:showActive = true and b.active = true) or (:showDisabled = true and b.active = false))
              and (lower(b.code) like :pattern or lower(b.name) like :pattern
                   or lower(b.city) like :pattern or lower(b.address) like :pattern)
            """)
    Page<Branch> search(@Param("pattern") String pattern, @Param("showActive") boolean showActive,
                        @Param("showDisabled") boolean showDisabled, Pageable pageable);

    /**
     * Действующие врачи филиала. Пока у врача есть и строка branch, и ссылка branch_id,
     * считаем по обоим признакам.
     */
    @Query(value = """
            select count(*) from dentists d
            where d.active = true and (d.branch_id = :id or lower(d.branch) = lower(:name))
            """, nativeQuery = true)
    long countActiveDentists(@Param("id") UUID id, @Param("name") String name);

    /** При переименовании филиала обновляет строку branch у его врачей (пока она ещё используется). */
    @Modifying(clearAutomatically = true)
    @Query(value = "update dentists set branch = :name where branch_id = :id", nativeQuery = true)
    int renameInDentists(@Param("id") UUID id, @Param("name") String name);
}

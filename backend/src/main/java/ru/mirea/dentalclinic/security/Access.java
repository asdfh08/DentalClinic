package ru.mirea.dentalclinic.security;

/** SpEL-выражения для @PreAuthorize: три уровня доступа. */
public final class Access {

    /** Просмотр: любая из трёх ролей. */
    public static final String READ = "hasAnyRole('ASSISTANT','REGISTRAR','ADMIN')";
    /** Редактирование: регистратор или администратор. */
    public static final String EDIT = "hasAnyRole('REGISTRAR','ADMIN')";
    /** Администрирование. */
    public static final String ADMIN = "hasRole('ADMIN')";

    private Access() {
    }
}

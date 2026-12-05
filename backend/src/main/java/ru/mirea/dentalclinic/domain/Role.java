package ru.mirea.dentalclinic.domain;

/** Три уровня доступа: просмотр, редактирование, администрирование. */
public enum Role {
    ASSISTANT("Ассистент (просмотр)"),
    REGISTRAR("Регистратор (редактирование)"),
    ADMIN("Администратор");

    private final String title;

    Role(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}

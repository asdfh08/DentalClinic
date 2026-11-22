package ru.mirea.dentalclinic.fx;

/**
 * Запуск из IntelliJ IDEA кнопкой Run без Maven.
 * Класс не наследует Application, поэтому JDK не требует JavaFX в module path
 * (иначе IDE выдаёт "JavaFX runtime components are missing").
 * Через Maven приложение запускается командой mvn javafx:run.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        DentalClinicFxApplication.main(args);
    }
}

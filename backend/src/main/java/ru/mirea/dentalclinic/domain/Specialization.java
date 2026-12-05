package ru.mirea.dentalclinic.domain;

public enum Specialization {
    THERAPIST("Стоматолог-терапевт"),
    SURGEON("Стоматолог-хирург"),
    ORTHODONTIST("Ортодонт"),
    ORTHOPEDIST("Стоматолог-ортопед"),
    IMPLANTOLOGIST("Имплантолог"),
    PERIODONTIST("Пародонтолог"),
    PEDIATRIC("Детский стоматолог"),
    HYGIENIST("Гигиенист"),
    GENERAL("Стоматолог общей практики");

    private final String title;

    Specialization(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}

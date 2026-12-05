package ru.mirea.dentalclinic.model;

/** Четвёртая сущность предметной области. */
public record Branch(int id, String name, String address, String phone) {
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getPhone() { return phone; }
    @Override public String toString() { return name + " — " + address; }
}

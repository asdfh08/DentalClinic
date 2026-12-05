package ru.mirea.dentalclinic.service;

import ru.mirea.dentalclinic.model.Branch;
import ru.mirea.dentalclinic.repository.BranchRepository;
import ru.mirea.dentalclinic.exception.ValidationException;
import java.util.List;

public class BranchService {
    private final BranchRepository repository;
    public BranchService(BranchRepository repository) { this.repository = repository; }
    public List<Branch> findAll() { return repository.findAll(); }
    public void delete(int id) {
        if (!repository.deleteById(id))
            throw new ru.mirea.dentalclinic.exception.EntityNotFoundException("Филиал", id);
    }
    public Branch create(String name, String address, String phone) {
        if (name == null || name.trim().length() < 3 || name.trim().length() > 120)
            throw new ValidationException("название филиала должно содержать от 3 до 120 символов");
        if (address == null || address.trim().length() < 5 || address.trim().length() > 255)
            throw new ValidationException("адрес должен содержать от 5 до 255 символов");
        if (!name.matches(".*[\\p{L}].*") || !address.matches(".*[\\p{L}].*"))
            throw new ValidationException("название и адрес филиала должны содержать буквы");
        String normalized = PersonValidation.phone(phone);
        return repository.save(name.trim(), address.trim(), normalized);
    }
}

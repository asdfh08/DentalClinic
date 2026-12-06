package ru.mirea.dentalclinic.error;

import org.springframework.http.HttpStatus;

/** Нарушено правило для филиала (дубликат кода или названия, в филиале есть врачи, устаревшая версия). */
public class BranchConflictException extends ApiException {

    public BranchConflictException(String message) {
        super(HttpStatus.CONFLICT, "CONFLICT", message);
    }
}

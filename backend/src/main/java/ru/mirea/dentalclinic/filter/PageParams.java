package ru.mirea.dentalclinic.filter;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import ru.mirea.dentalclinic.error.BadRequestException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Безопасная сборка Pageable: белый список полей сортировки и ограничение размера страницы. */
public final class PageParams {

    private PageParams() {
    }

    /**
     * @param sort    значения вида "price,desc" (Spring разбивает их по запятой, поэтому "desc"/"asc"
     *                обрабатываются как направление предыдущего поля)
     * @param allowed публичное имя поля -> имя свойства сущности
     */
    public static Pageable of(int page, int size, List<String> sort, Map<String, String> allowed,
                              Sort defaultSort, int maxSize) {
        if (page < 0) {
            throw new BadRequestException("Номер страницы не может быть отрицательным");
        }
        if (size < 1) {
            throw new BadRequestException("Размер страницы должен быть не меньше 1");
        }
        int safeSize = Math.min(size, maxSize);

        List<Sort.Order> orders = new ArrayList<>();
        if (sort != null) {
            for (String raw : sort) {
                for (String token : raw.split(",")) {
                    String t = token.trim();
                    if (t.isEmpty()) {
                        continue;
                    }
                    if (t.equalsIgnoreCase("asc") || t.equalsIgnoreCase("desc")) {
                        if (orders.isEmpty()) {
                            throw new BadRequestException("Направление сортировки указано без поля");
                        }
                        Sort.Direction dir = Sort.Direction.fromString(t);
                        int last = orders.size() - 1;
                        orders.set(last, orders.get(last).with(dir));
                    } else {
                        String property = allowed.get(t);
                        if (property == null) {
                            throw new BadRequestException("Недопустимое поле сортировки '" + t
                                    + "'. Допустимые: " + String.join(", ", allowed.keySet()));
                        }
                        orders.add(Sort.Order.asc(property));
                    }
                }
            }
        }
        Sort result = orders.isEmpty() ? defaultSort : Sort.by(orders);
        if (result.getOrderFor("id") == null) {
            result = result.and(Sort.by(Sort.Order.asc("id")));
        }
        return PageRequest.of(page, safeSize, result);
    }
}

package ru.mirea.dentalclinic.ui;
import ru.mirea.dentalclinic.service.BranchService;
import ru.mirea.dentalclinic.repository.BranchRepository;
import java.util.Locale;

public class BranchView extends BaseView {
    private final BranchService service = new BranchService(new BranchRepository());
    public BranchView(ConsoleReader reader) { super(reader); }
    @Override protected String screenTitle() { return "Филиалы"; }
    public void menu() {
        boolean running = true;
        while (running) {
            System.out.println("Филиалы: 1 — список, 2 — добавить, 3 — фильтр, 4 — удалить, 0 — назад");
            switch (reader.readInt("Действие: ")) {
                case 1 -> safe(() -> service.findAll().forEach(System.out::println));
                case 2 -> safe(() -> service.create(reader.readRequired("Название: "),
                        reader.readRequired("Адрес: "), reader.readRequired("Телефон: ")));
                case 3 -> safe(() -> {
                    String name = reader.readOptional("Часть названия: ").toLowerCase(Locale.ROOT);
                    String address = reader.readOptional("Часть адреса: ").toLowerCase(Locale.ROOT);
                    service.findAll().stream().filter(b -> b.name().toLowerCase(Locale.ROOT).contains(name)
                            && b.address().toLowerCase(Locale.ROOT).contains(address)).forEach(System.out::println);
                });
                case 4 -> safe(() -> {
                    int id = reader.readInt("ID филиала: ");
                    if (reader.confirm("Удалить филиал?")) service.delete(id);
                });
                case 0 -> running = false;
                default -> System.out.println("Выберите пункт меню");
            }
        }
    }
}

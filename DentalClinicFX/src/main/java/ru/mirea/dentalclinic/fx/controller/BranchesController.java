package ru.mirea.dentalclinic.fx.controller;
import javafx.fxml.FXML;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.*;
import ru.mirea.dentalclinic.model.Branch;
import ru.mirea.dentalclinic.service.BranchService;
import ru.mirea.dentalclinic.fx.*;
import java.util.Locale;

public class BranchesController {
    private final BranchService service;
    private final ObservableList<Branch> items = FXCollections.observableArrayList();
    private final FilteredList<Branch> filtered = new FilteredList<>(items);
    @FXML private TableView<Branch> branchesTable;
    @FXML private TableColumn<Branch,String> nameColumn, addressColumn, phoneColumn;
    @FXML private TextField nameFilter, addressFilter;
    @FXML private Label countLabel;
    public BranchesController(BranchService service) { this.service = service; }
    @FXML private void initialize() {
        deleteButton.disableProperty().bind(branchesTable.getSelectionModel().selectedItemProperty().isNull());
        TableColumns.value(nameColumn, Branch::name);
        TableColumns.value(addressColumn, Branch::address);
        TableColumns.value(phoneColumn, Branch::phone);
        SortedList<Branch> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(branchesTable.comparatorProperty());
        branchesTable.setItems(sorted);
        branchesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        nameFilter.textProperty().addListener((o,a,b) -> applyFilter());
        addressFilter.textProperty().addListener((o,a,b) -> applyFilter());
        refresh();
    }
    private void applyFilter() {
        String name = nameFilter.getText().trim().toLowerCase(Locale.ROOT);
        String address = addressFilter.getText().trim().toLowerCase(Locale.ROOT);
        filtered.setPredicate(b -> b.name().toLowerCase(Locale.ROOT).contains(name)
                && b.address().toLowerCase(Locale.ROOT).contains(address));
        countLabel.setText("Показано " + filtered.size() + " из " + items.size());
    }
    @FXML public void refresh() {
        Dialogs.run(null, "Не удалось загрузить филиалы", () -> {
            items.setAll(service.findAll());
            applyFilter();
        });
    }
    @FXML private void onReset() { nameFilter.clear(); addressFilter.clear(); }
    @FXML private Button deleteButton;

    @FXML private void onDelete() {
        Branch selected = branchesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info(branchesTable.getScene().getWindow(), "Удаление", "Сначала выберите строку в таблице");
            return;
        }
        Dialogs.run(branchesTable.getScene().getWindow(), "Не удалось удалить", () -> {
            String message = selected.name() + " — " + selected.address();

            if (Dialogs.confirmDelete(branchesTable.getScene().getWindow(), "Удалить выбранную запись?", message)) {
                service.delete(selected.id());
                refresh();
            }
        });
    }

    @FXML private void onAdd() {
        Dialogs.run(branchesTable.getScene().getWindow(), "Не удалось открыть форму", () -> {
            CreationDialogs.branch(branchesTable.getScene().getWindow(), service);
            refresh();
        });
    }
}

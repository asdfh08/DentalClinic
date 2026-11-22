# КР №2. JavaFX-приложение «Запись пациента на стоматологический приём»

Настольное приложение на JavaFX для предметной области КР №1. Работает с той же базой
PostgreSQL через отдельное JDBC-подключение (без REST API).

## Что нужно
- Java 21, Maven 3.9+;
- PostgreSQL с базой из КР №1 (скрипт с таблицами и тестовыми данными — `db/schema_postgresql.sql`).

## Запуск
1. Создать базу и загрузить таблицы с тестовыми данными (если ещё не сделано в КР №1):
   ```
   psql -U postgres -c "CREATE DATABASE dental_clinic ENCODING 'UTF8';"
   psql -U postgres -d dental_clinic -f db/schema_postgresql.sql
   ```
2. Указать параметры своей базы в `src/main/resources/database.properties`
   (`db.url`, `db.user`, `db.password`). Их можно не менять, а передать переменными окружения
   `DB_URL`, `DB_USER`, `DB_PASSWORD`.
3. Запустить:
   ```
   mvn clean compile
   mvn javafx:run
   ```
   В IntelliJ IDEA: панель Maven → Plugins → javafx → `javafx:run`
   или кнопка Run у класса `ru.mirea.dentalclinic.fx.Launcher`.

## Структура проекта
| Слой | Где находится |
|---|---|
| View / FXML | `src/main/resources/ru/mirea/dentalclinic/fx/view/*.fxml` |
| CSS | `src/main/resources/ru/mirea/dentalclinic/fx/css/app.css` |
| Controller | `ru.mirea.dentalclinic.fx.controller` |
| Service (бизнес-правила) | `ru.mirea.dentalclinic.service` |
| Repository / DAO (JDBC, SQL) | `ru.mirea.dentalclinic.repository` |
| Модели | `ru.mirea.dentalclinic.model` |
| Подключение к БД | `ru.mirea.dentalclinic.util.DatabaseManager` + `database.properties` |
| Сборка слоёв, фабрика контроллеров | `ru.mirea.dentalclinic.fx.AppContext` |

## Где что реализовано
| Требование | Реализация |
|---|---|
| Главное окно | `main.fxml` — вкладки «Записи на приём», «Пациенты», «Врачи», кнопка «Статистика» |
| TableView + ObservableList | `appointments.fxml`, `AppointmentsController`: ObservableList → FilteredList → SortedList → TableView |
| Добавление / редактирование | диалог `appointment-form.fxml`, `AppointmentFormController` → `AppointmentService.create/update` |
| Удаление с подтверждением | кнопка «Удалить» → `Dialogs.confirmDelete` → `AppointmentService.delete` |
| Связанные сущности | пациент и врач выбираются в ComboBox; карточка записи с данными пациента и врача; вкладки «Пациенты» и «Врачи» с их записями |
| Поиск | по № записи, ФИО пациента, ФИО врача, процедуре, жалобе (`AppointmentFilter`) |
| Фильтрация | статус, врач, процедура, период дат (`AppointmentFilter`) |
| Сортировка | щелчок по заголовку столбца или список «Сортировка» (дата, стоимость, пациент, статус) |
| Валидация | форма: обязательные поля, формат даты/времени/суммы, диапазон стоимости, длина жалобы; сервис: бизнес-правила КР №1 |
| Статистика | окно `statistics.fxml`, `StatisticsService` — 16 показателей |
| Экспорт | «Экспорт в CSV» → FileChooser → `CsvExportService` (выгружается текущий набор строк таблицы) |

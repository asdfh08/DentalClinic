# Четыре сущности DentalClinic
```mermaid
erDiagram
 BRANCHES ||--o{ DENTISTS : содержит
 PATIENTS ||--o{ APPOINTMENTS : записывается
 DENTISTS ||--o{ APPOINTMENTS : проводит
```
branches(id, name, address, phone).
dentists.branch_id → branches.id, ON DELETE RESTRICT, допускается NULL для прежних данных.
appointments.patient_id → patients.id, ON DELETE CASCADE.
appointments.dentist_id → dentists.id, ON DELETE RESTRICT.
Обновление заполненной базы выполняет db/migration_004_branches.sql.

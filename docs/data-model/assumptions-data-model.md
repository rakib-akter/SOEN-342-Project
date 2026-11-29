# System Data Model: Assumptions

1. One table per domain class, using the domain model's names. Invoice, Payment, Prescription, PrescriptionLineItem and Medication are removed. `Appointment.additionalNotes` and `Referral.type` are added.
2. Each many-to-many association is a link table named after it: `PracticesIn`, `PracticesAt`, `Requires`, `Allocates`.
3. Specialty and Resource use `name` as primary key. ActivityLogEntry and Insurance use an auto-numbered key.
4. HealthcareProfessional and AdministrativeStaff share the `ClinicStaff` table (`staffType` = `PROFESSIONAL` or `ADMINISTRATIVE`). RAMQ and private insurance share the `Insurance` table.
5. Column types and nullability are in the schema (`src/Database.java`). SQLite stores dates and times as ISO text, booleans as 0/1 and enums by name.

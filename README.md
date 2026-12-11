# SOEN-342-Project

Appointment Tracking System, SOEN 342 (Fall 2026)

Team: Rakib Akter 40317788, Monish Das 40312217, Ahmed Gara Ali 40310578

## DEMO VIDEO

Available to watch: https://drive.google.com/file/d/1qCZmNw_wu3mPx3mxLOMj_AM-N5hMdVla/view?usp=sharing

## How to run

Install Java 17+ and Maven, then run this from the project folder:

```
mvn compile exec:java
```

The first run creates the SQLite database `clinic.db` with sample data. Changes are saved between runs; delete `clinic.db` to reset.

## How to use

Start with option 1 and import `availability.csv` at location `L1`, which adds professionals and their slots. You can then book (4), cancel (7), export a calendar (8), register an arrival (9) and close an appointment with notes (10). Blank input skips a field.

## Code

`Main` is the menu, `AppointmentSystem` handles each operation, the Data Mappers save to `clinic.db`, and `ICal4jCalendarGateway` writes the `.ics` file. Diagrams and documents are in `docs/`.

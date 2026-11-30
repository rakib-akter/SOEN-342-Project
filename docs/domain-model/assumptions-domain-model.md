## Domain Model Assumptions (Iterations 2 and 3)

These complement the use-case assumptions (numbers like "UC 15" refer to that file for more context :).

1. A professional's availability (their schedule) is made of dated time slots at one of the clinic locations where they practise. The repeat pattern used in Make Availability is only used to generate the slots and isn't stored. Make Availability also takes a slot length (like 30 min) and splits the time range into equal slots. Imported slots keep the start and end from the file.
2. An appointment takes its date, time and location from the slot it occupies. A slot can only have one active (non-cancelled) appointment at a time, so cancelling an appointment frees its slot.
3. When a slot is freed, the eligible waitlisted patients are those whose entry matches it (same professional, specialty, or date range, as in UC 16), offered in order of priority.
4. The waitlist entry's status (waiting, offered, booked, removed) is enough to follow the phone offer. When the patient accepts, the entry is marked booked, which takes them off the waitlist (UC 17). Individual offers aren't recorded separately.
5. Each resource has a type (room, equipment or role). Since roles aren't specific people (UC 19), the system doesn't check which staff member fills a role.
6. Since the system starts empty (UC 15), importing availability creates any professional or specialty in the file that doesn't exist yet. This is the one exception to UC 6. Their other details are completed later through Manage Professional Information. The CSV has no location, so staff choose the clinic location when importing.
7. Every object the system looks up (professional, clinic location, slot, medical service, referral, appointment, waitlist entry) has an id that the system assigns when it creates it, including professionals created by an import. The SSDs and contracts call them professionalId, locationId, slotId, entryId, and so on. professionalId is the professional's employeeId. The ids are left out of the diagram to keep it readable, apart from patientId and employeeId.

### Added in Iteration 3

8. The Board of Directors took billing and prescriptions out of the project. So Invoice, Payment, Prescription, PrescriptionLineItem and Medication are gone. MedicalService no longer has a fee, since recording fees for uninsured services is out of scope. It still keeps isInsured as plain information about the service, but the system doesn't bill, invoice or record payments. Nothing goes to RAMQ, pharmacies or other outside systems.
9. Instead, users can write additionalNotes (free text) on the appointment when they close and finalize it. It's optional, so an appointment without notes is fine. arrivalTime is also optional since it's only filled when the patient's arrival is registered.
10. Referral.type is free text describing the kind of referral (like "Cardiology" or "Physiotherapy"). Staff use it to pick which appointments to export to a calendar, so the appointments exported are the ones resulting from referrals of that type.
11. The calendar export (iCal) isn't in the domain model. It only reads existing appointments and writes a file, so it adds no new concepts. The gateway and calendar event classes belong to the class diagram (design).

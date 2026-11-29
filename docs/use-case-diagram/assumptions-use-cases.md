## Assumptions

1. Users are identified by their role for now. Log In isn't modelled as a use case.
2. Patients can book, reschedule, and cancel their own appointments.
3. If patient requested appointments, then they are confirmed automatically. If staff requested appointments, it is booked but the patient must confirm.
4. The professional records the follow-up in Conduct Consultation, but staff books it.
5. External physicians don't use the system, but staff records their referrals for clinic's physicians.
6. HealthCare Professional records are created by an unmodeled Administration Staff Manager, outside the scope of this iteration. After that, professionals maintain their own information and schedule.
7. Professionals can view medical records only for their assigned patients, including outside a consultation.
8. ~~Administrative Staff handles billing, and the invoice and payment are done together.~~ Removed in iteration 3: the Board of Directors took billing out of the project (see #22).
9. Clinic locations already exist in the system.
10. All healthcare professionals (physicians, specialists, nurses) can do the same things in the system.
11. External systems (RAMQ, pharmacies, provincial systems) are out of scope and not shown as actors.
12. Authorized clinic staff depends in this context. Healthcare Professional for patient's medical actions and Administrative Staff for the rest.

### Added in Iteration 2

13. Make Availability replaces Manage Professional Schedule from iteration 1, since they were the same thing. Professionals make their own availability, and staff can make it for a professional (date range, repeat pattern, start and end time). Changing or removing availability isn't modelled yet because iteration 2 only talks about creating it.
14. Booking always goes through Search Availability, so it's an include. Staff can also search availability directly, without booking anything.
15. Staff are the ones who import and export availabilities with CSV. The system starts empty, so importing is how the first data gets in.
16. Join Waitlist extends Book Appointment when there's no slot that works for the patient (UC1 extension 5c). The patient asks the admin staff to put them on it, for a specific professional, specialty, or date range.
17. Waitlist offers only happen when an appointment gets cancelled. Staff call the patient to offer it, and if the patient accepts, staff book it for them and take them off the waitlist.
18. Manage Waitlist is staff changing a patient's priority or taking them off the waitlist, for example if they said no to an offer.
19. Allocate Resources extends Book Appointment only when the service needs resources (a room, equipment, or someone like a nurse). Resources come from a set list, and human resources are roles, not specific people. It has no actor since it only happens during booking.
20. A use case is critical if the system can't do its main job without it. Search Availability and Make Availability are critical because you can't book anything without slots or without finding them. Import and Export CSV are non-critical since they're just a faster way to load or save availabilities, and Make Availability already covers creating them. The waitlist and resource ones are non-critical too since booking still works without them.
21. The CSV only loads availability (professionals, specialties and slots). So clinic locations, patients, medical services, resources and the logged-in staff member are loaded when the system starts, otherwise there would be nothing to book.

### Added in Iteration 3

22. The Board of Directors dropped payments and prescriptions, so Process Billing and Issue Prescription are gone. Fees, invoices, and sending data to RAMQ or pharmacies aren't part of the system anymore. Anything extra is written as free text additional notes when the appointment is closed (part of Conduct Consultation).
23. Only Administrative Staff export appointments to a calendar. They pick a professional, a patient, or a referral type, and the system writes an .ics file. Patients and professionals then open it in their own calendar app (Google, Apple, Outlook), so those apps aren't actors since there's no direct link with them (like #11).
24. Export Appointments to Calendar is non-critical, same as the CSV exports. Booking and consultations still work without it.

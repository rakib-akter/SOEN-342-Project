# OCL Constraints

Iteration 3 — Appointment Tracking System

The six business rules below are written as OCL invariants on the Iteration 3 domain model / class diagram. Each one gives the rule in plain English, then the OCL.

## 1. Role Names Used

OCL navigates associations by role name, so the class diagram must show these role names at the association ends:

| From class | Role name | To class | Association | Multiplicity |
|---|---|---|---|---|
| Appointment | `slot` | AvailabilitySlot | Occupies | 1 |
| Appointment | `professional` | HealthcareProfessional | Conducts | 1 |
| HealthcareProfessional | `slots` | AvailabilitySlot | Offers | * |
| HealthcareProfessional | `appointments` | Appointment | Conducts | * |
| Resource | `appointments` | Appointment | Allocates | * |
| Referral | `referringProfessional` | HealthcareProfessional | Issues | 0..1 |
| Referral | `externalPhysician` | ExternalPhysician | Issues | 0..1 |
| Referral | `requestedSpecialty` | Specialty | Requests | 0..1 |
| Referral | `requestedProfessional` | HealthcareProfessional | Requests | 0..1 |

Attributes used: `AvailabilitySlot.date`, `startTime`, `endTime`; `Appointment.status : AppointmentStatus`; `Resource.type : ResourceType`.

## 2. Constraints

### C1: Start time is earlier than end time

An availability slot (and so every appointment, which takes its time from its slot) starts before it ends.

```ocl
context AvailabilitySlot
inv StartBeforeEnd:
    self.startTime < self.endTime
```

### C2: A referral has a referring professional

Every referral is issued by exactly one referring professional: either a HealthcareProfessional of the clinic or an ExternalPhysician, never both and never neither (domain model note on Referral).

```ocl
context Referral
inv HasReferringProfessional:
    self.referringProfessional->notEmpty() xor self.externalPhysician->notEmpty()
```

### C3: A referral requests a specialty or a professional

A referral targets either a specialty or a specific professional — one of the two, never both and never neither.

```ocl
context Referral
inv RequestsSpecialtyOrProfessional:
    self.requestedSpecialty->notEmpty() xor self.requestedProfessional->notEmpty()
```

### C4: A booked appointment lies within the professional's availability

An appointment that is not cancelled occupies one of the availability slots offered by the professional who conducts it.

```ocl
context Appointment
inv WithinAvailability:
    self.status <> AppointmentStatus::CANCELLED
        implies self.professional.slots->includes(self.slot)
```

### C5: No professional is double booked

Two different non-cancelled appointments of the same professional never overlap. Two intervals overlap only if each starts before the other ends, so 9:00–9:30 and 9:30–10:00 do **not** overlap.

```ocl
context HealthcareProfessional
inv NoDoubleBooking:
    self.appointments->select(a | a.status <> AppointmentStatus::CANCELLED)
        ->forAll(a1, a2 : Appointment |
            a1 <> a2 implies
                not (a1.slot.date = a2.slot.date
                     and a1.slot.startTime < a2.slot.endTime
                     and a2.slot.startTime < a1.slot.endTime))
```

### C6: No resource is double booked

A room or a piece of equipment is never allocated to two overlapping non-cancelled appointments.

```ocl
context Resource
inv NoResourceDoubleBooking:
    self.type <> ResourceType::ROLE implies
        self.appointments->select(a | a.status <> AppointmentStatus::CANCELLED)
            ->forAll(a1, a2 : Appointment |
                a1 <> a2 implies
                    not (a1.slot.date = a2.slot.date
                         and a1.slot.startTime < a2.slot.endTime
                         and a2.slot.startTime < a1.slot.endTime))
```

## 3. Assumptions

1. **Times come from the slot.** An Appointment has no date or time of its own; it takes them from the AvailabilitySlot it occupies (contract CO3). So C1 is stated on AvailabilitySlot, and C5/C6 compare the appointments' slots.
2. **Cancelled appointments are ignored.** A cancelled appointment frees its slot (CO18), so it is excluded from C4, C5 and C6.
3. **Roles are exempt (C6).** Human resources (ResourceType::ROLE, e.g. a nurse) are roles, not specific people, so the system does not check who fills them (contract assumption 4). Only ROOM and EQUIPMENT are checked.
4. **Overlap is strict.** Using `<` (not `<=`) means back-to-back appointments are allowed, as required.
5. **Where the rules are enforced in the code.** C1 is checked when slots are made or imported; C4 and C5 hold because an appointment can only be booked on an AVAILABLE slot of its professional; C6 is checked in `AvailabilitySlot.book` before resources are allocated.

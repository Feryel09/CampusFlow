package tn.esprit.reservation.reservation.service;

import tn.esprit.reservation.common.exception.InvalidSlotException;

import java.time.LocalDateTime;

record ReservationSlot(LocalDateTime startDateTime, LocalDateTime endDateTime) {

    ReservationSlot {
        if (!startDateTime.isBefore(endDateTime)) {
            throw new InvalidSlotException("endDateTime must be after startDateTime");
        }
        // MySQL stores fractional seconds to microsecond precision.
        if (startDateTime.getNano() % 1000 != 0 || endDateTime.getNano() % 1000 != 0) {
            throw new InvalidSlotException("Date-times support up to six fractional second digits");
        }
    }
}

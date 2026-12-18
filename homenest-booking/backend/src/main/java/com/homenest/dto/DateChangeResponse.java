package com.homenest.dto;

import com.homenest.model.BookingDateChange;
import java.time.LocalDate;

/** Flat history item: does not embed the Booking, so JSON has no back-reference loop. */
public record DateChangeResponse(
    Long id,
    Long bookingId,
    LocalDate oldCheckInDate,
    LocalDate newCheckInDate,
    int noticeDays,
    int fee,
    LocalDate changedDate) {

  public static DateChangeResponse from(BookingDateChange change) {
    return new DateChangeResponse(
        change.getId(),
        change.getBooking().getId(),
        change.getOldCheckInDate(),
        change.getNewCheckInDate(),
        change.getNoticeDays(),
        change.getFee(),
        change.getChangedDate());
  }
}

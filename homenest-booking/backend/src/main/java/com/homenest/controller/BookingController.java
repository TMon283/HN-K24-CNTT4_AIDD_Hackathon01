package com.homenest.controller;

import com.homenest.dto.ChangeDateRequest;
import com.homenest.dto.ChangeRoomRequest;
import com.homenest.dto.CreateBookingRequest;
import com.homenest.dto.DateChangeResponse;
import com.homenest.model.Booking;
import com.homenest.service.BookingService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
  private final BookingService bookingService;

  public BookingController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @GetMapping
  public Map<String, List<Booking>> listBookings(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String date,
      @RequestParam(required = false) String minNights) {
    return Map.of("bookings", bookingService.listBookings(status, date, minNights));
  }

  @PostMapping
  public ResponseEntity<Map<String, Booking>> createBooking(@RequestBody CreateBookingRequest request) {
    Booking created = bookingService.createBooking(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("booking", created));
  }

  @PostMapping("/{id}/check-in")
  public Map<String, Booking> checkIn(@PathVariable Long id) {
    return Map.of("booking", bookingService.checkIn(id));
  }

  @PostMapping("/{id}/change-date")
  public Map<String, Object> changeCheckInDate(
      @PathVariable Long id, @RequestBody(required = false) ChangeDateRequest request) {
    BookingService.DateChangeResult result = bookingService.changeCheckInDate(id, request);
    return Map.of("booking", result.booking(), "fee", result.fee(), "history", result.history());
  }

  @PostMapping("/{id}/cancel")
  public Map<String, Booking> cancel(@PathVariable Long id) {
    return Map.of("booking", bookingService.cancel(id));
  }

  @PostMapping("/{id}/change-room")
  public Map<String, Booking> changeRoom(
      @PathVariable Long id, @RequestBody(required = false) ChangeRoomRequest request) {
    return Map.of("booking", bookingService.changeRoom(id, request));
  }

  @GetMapping("/{id}/date-changes")
  public Map<String, List<DateChangeResponse>> getDateChanges(@PathVariable Long id) {
    return Map.of("history", bookingService.getDateChanges(id));
  }
}

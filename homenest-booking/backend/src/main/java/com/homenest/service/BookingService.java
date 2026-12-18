package com.homenest.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.homenest.dto.ChangeDateRequest;
import com.homenest.dto.ChangeRoomRequest;
import com.homenest.dto.CreateBookingRequest;
import com.homenest.dto.DateChangeResponse;
import com.homenest.exception.ApiException;
import com.homenest.model.Booking;
import com.homenest.model.BookingDateChange;
import com.homenest.model.BookingStatus;
import com.homenest.model.Room;
import com.homenest.repository.BookingDateChangeRepository;
import com.homenest.repository.BookingRepository;
import com.homenest.repository.RoomRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
  public static final int MAX_NIGHTS = 14;
  public static final int MAX_DATE_CHANGES = 2;
  private static final List<BookingStatus> ACTIVE_STATUSES = List.of(BookingStatus.BOOKED, BookingStatus.CHECKED_IN);

  private final BookingRepository bookingRepository;
  private final RoomRepository roomRepository;
  private final BookingDateChangeRepository dateChangeRepository;
  private final String configuredToday;

  public BookingService(
      BookingRepository bookingRepository,
      RoomRepository roomRepository,
      BookingDateChangeRepository dateChangeRepository,
      @Value("${homenest.today:2026-12-18}") String configuredToday) {
    this.bookingRepository = bookingRepository;
    this.roomRepository = roomRepository;
    this.dateChangeRepository = dateChangeRepository;
    this.configuredToday = configuredToday;
  }

  /** Result of one successful date change: updated booking, fee of this change, full history. */
  public record DateChangeResult(Booking booking, int fee, List<DateChangeResponse> history) {}

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  /** A stay covers the nights from check-in up to the night before check-out. Stays overlap when they share a night. */
  public static boolean staysOverlap(LocalDate checkInA, LocalDate checkOutA, LocalDate checkInB, LocalDate checkOutB) {
    return checkInA.isBefore(checkOutB) && checkInB.isBefore(checkOutA);
  }

  public List<Room> listRooms() {
    return roomRepository.findAllByOrderByIdAsc();
  }

  public List<Booking> listBookings(String statusFilter, String dateFilter, String minNightsFilter) {
    BookingStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = BookingStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }
    LocalDate date = null;
    if (dateFilter != null && !dateFilter.isEmpty()) {
      date = parseStrictDate(dateFilter, "date");
    }
    Integer minNights = parseMinNights(minNightsFilter);

    List<Booking> bookings = bookingRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final BookingStatus targetStatus = status;
      bookings = bookings.stream().filter(b -> b.getStatus() == targetStatus).toList();
    }
    if (date != null) {
      final LocalDate targetDate = date;
      bookings = bookings.stream()
          .filter(b -> !b.getCheckInDate().isAfter(targetDate) && b.getCheckOutDate().isAfter(targetDate))
          .toList();
    }
    if (minNights != null) {
      final int min = minNights;
      bookings = bookings.stream()
          .filter(b -> ChronoUnit.DAYS.between(b.getCheckInDate(), b.getCheckOutDate()) >= min)
          .toList();
    }
    return bookings;
  }

  /** Absent means no filter; when present it must be digits only with a value in [1, Integer.MAX_VALUE]. */
  private Integer parseMinNights(String raw) {
    if (raw == null) {
      return null;
    }
    if (!raw.matches("^[0-9]+$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "minNights must be an integer >= 1");
    }
    long value;
    try {
      value = Long.parseLong(raw);
    } catch (NumberFormatException ex) {
      // digits only, so this can only be a value beyond Long.MAX_VALUE
      throw new ApiException(HttpStatus.BAD_REQUEST, "minNights must be an integer >= 1");
    }
    if (value < 1 || value > Integer.MAX_VALUE) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "minNights must be an integer >= 1");
    }
    return (int) value;
  }

  public Booking findBookingOrThrow(Long id) {
    return bookingRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
  }

  @Transactional
  public Booking checkIn(Long id) {
    Booking booking = findBookingOrThrow(id);
    if (booking.getStatus() != BookingStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED bookings can be checked in");
    }
    LocalDate today = getToday();
    if (today.isBefore(booking.getCheckInDate())) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-in date has not arrived yet");
    }
    if (!today.isBefore(booking.getCheckOutDate())) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-out date has passed");
    }
    booking.setStatus(BookingStatus.CHECKED_IN);
    return bookingRepository.save(booking);
  }

  private boolean hasConflict(Long roomId, LocalDate checkIn, LocalDate checkOut) {
    return hasConflict(roomId, checkIn, checkOut, null);
  }

  /** Only BOOKED/CHECKED_IN bookings hold a room; ignoredBookingId skips the booking being changed. */
  private boolean hasConflict(Long roomId, LocalDate checkIn, LocalDate checkOut, Long ignoredBookingId) {
    return bookingRepository.findByRoomIdAndStatusIn(roomId, ACTIVE_STATUSES).stream()
        .filter(other -> ignoredBookingId == null || !ignoredBookingId.equals(other.getId()))
        .anyMatch(other -> staysOverlap(checkIn, checkOut, other.getCheckInDate(), other.getCheckOutDate()));
  }

  /** Notice >= 7 days: 0%; 3-6 days: 10%; 0-2 days: 25% of roomCharge, rounded half-up to the dong. */
  static int changeFee(int roomCharge, long noticeDays) {
    long percent = noticeDays >= 7 ? 0 : noticeDays >= 3 ? 10 : 25;
    return (int) ((roomCharge * percent + 50) / 100);
  }

  @Transactional
  public DateChangeResult changeCheckInDate(Long id, ChangeDateRequest request) {
    String raw = request == null ? null : request.getNewCheckInDate();
    LocalDate newCheckIn = parseStrictDate(raw, "newCheckInDate");
    LocalDate today = getToday();
    if (newCheckIn.isBefore(today)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newCheckInDate cannot be in the past");
    }
    Booking booking = findBookingOrThrow(id);
    if (booking.getStatus() != BookingStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED bookings can change date");
    }
    LocalDate oldCheckIn = booking.getCheckInDate();
    if (oldCheckIn.isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-in date has passed");
    }
    if (booking.getChangeCount() >= MAX_DATE_CHANGES) {
      throw new ApiException(HttpStatus.CONFLICT, "Booking date can be changed at most 2 times");
    }
    if (newCheckIn.equals(oldCheckIn)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newCheckInDate must be different from current check-in date");
    }
    long nights = ChronoUnit.DAYS.between(oldCheckIn, booking.getCheckOutDate());
    LocalDate newCheckOut = newCheckIn.plusDays(nights);
    if (hasConflict(booking.getRoom().getId(), newCheckIn, newCheckOut, booking.getId())) {
      throw new ApiException(HttpStatus.CONFLICT, "Room is already booked for the new nights");
    }

    // notice is measured on the check-in date before the change
    long noticeDays = ChronoUnit.DAYS.between(today, oldCheckIn);
    int fee = changeFee(booking.getRoomCharge(), noticeDays);
    booking.setCheckInDate(newCheckIn);
    booking.setCheckOutDate(newCheckOut);
    booking.setChangeCount(booking.getChangeCount() + 1);
    booking.setChangeFee(booking.getChangeFee() + fee);
    Booking saved = bookingRepository.save(booking);

    BookingDateChange change = new BookingDateChange();
    change.setBooking(saved);
    change.setOldCheckInDate(oldCheckIn);
    change.setNewCheckInDate(newCheckIn);
    change.setNoticeDays((int) noticeDays);
    change.setFee(fee);
    change.setChangedDate(today);
    dateChangeRepository.save(change);

    return new DateChangeResult(saved, fee, historyOf(saved.getId()));
  }

  /** Notice >= 7 days: 0 nights; 3-6 days: 1 night; 0-2 days: 2 nights; never more than the stay. */
  static long penaltyNights(long noticeDays, long nights) {
    long penalty = noticeDays >= 7 ? 0 : noticeDays >= 3 ? 1 : 2;
    return Math.min(penalty, nights);
  }

  @Transactional
  public Booking cancel(Long id) {
    Booking booking = findBookingOrThrow(id);
    if (booking.getStatus() != BookingStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED bookings can be cancelled");
    }
    LocalDate today = getToday();
    if (booking.getCheckInDate().isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-in date has passed");
    }
    long nights = ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate());
    long noticeDays = ChronoUnit.DAYS.between(today, booking.getCheckInDate());
    long cancelFee = penaltyNights(noticeDays, nights) * booking.getNightlyRate();
    // changeFee already collected is not refunded, so it is left untouched
    booking.setCancelFee((int) cancelFee);
    booking.setRefundAmount((int) (booking.getRoomCharge() - cancelFee));
    booking.setCancelledDate(today);
    booking.setStatus(BookingStatus.CANCELLED);
    return bookingRepository.save(booking);
  }

  /** Same-type room change (QD1-QD7): only room_id changes; price, dates, changeCount, changeFee stay; no history. */
  @Transactional
  public Booking changeRoom(Long id, ChangeRoomRequest request) {
    JsonNode raw = request == null ? null : request.getTargetRoomId();
    if (raw == null || raw.isNull()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "targetRoomId is required");
    }
    if (!raw.isIntegralNumber() || !raw.canConvertToLong()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "targetRoomId must be an integer");
    }
    Booking booking = findBookingOrThrow(id);
    if (booking.getStatus() != BookingStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED bookings can change room");
    }
    if (booking.getCheckInDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-in date has passed");
    }
    Room target = roomRepository.findById(raw.longValue())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Room not found"));
    Room current = booking.getRoom();
    if (target.getId().equals(current.getId())) {
      throw new ApiException(HttpStatus.CONFLICT, "Target room must be different from current room");
    }
    if (target.getRoomType() != current.getRoomType()) {
      throw new ApiException(HttpStatus.CONFLICT, "Target room must be the same room type");
    }
    if (hasConflict(target.getId(), booking.getCheckInDate(), booking.getCheckOutDate())) {
      throw new ApiException(HttpStatus.CONFLICT, "Target room is already booked for these nights");
    }
    booking.setRoom(target);
    return bookingRepository.save(booking);
  }

  /** Daily report for night D: occupancy over non-cancelled stays, revenue, cancellation fees booked on D. */
  @Transactional(readOnly = true)
  public Map<String, Object> dailyReport(String rawDate) {
    LocalDate date = parseStrictDate(rawDate, "date");
    List<Booking> all = bookingRepository.findAllByOrderByIdAsc();
    List<Booking> occupied = all.stream()
        .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
        .filter(b -> !b.getCheckInDate().isAfter(date) && b.getCheckOutDate().isAfter(date))
        .toList();
    long occupiedRooms = occupied.stream().map(b -> b.getRoom().getId()).distinct().count();
    long totalRooms = roomRepository.count();
    // percentage rounded half-up with integer arithmetic
    long occupancyRate = totalRooms == 0 ? 0 : (occupiedRooms * 200 + totalRooms) / (2 * totalRooms);
    long roomRevenue = occupied.stream().mapToLong(Booking::getNightlyRate).sum();
    long cancellationFees = all.stream()
        .filter(b -> b.getStatus() == BookingStatus.CANCELLED && date.equals(b.getCancelledDate()))
        .mapToLong(Booking::getCancelFee)
        .sum();

    Map<String, Object> report = new LinkedHashMap<>();
    report.put("date", date.toString());
    report.put("totalRooms", totalRooms);
    report.put("occupiedRooms", occupiedRooms);
    report.put("occupancyRate", occupancyRate);
    report.put("roomRevenue", roomRevenue);
    report.put("cancellationFees", cancellationFees);
    return report;
  }

  @Transactional(readOnly = true)
  public List<DateChangeResponse> getDateChanges(Long id) {
    findBookingOrThrow(id);
    return historyOf(id);
  }

  private List<DateChangeResponse> historyOf(Long bookingId) {
    return dateChangeRepository.findByBookingIdOrderByIdAsc(bookingId).stream()
        .map(DateChangeResponse::from)
        .toList();
  }

  public Booking createBooking(CreateBookingRequest request) {
    if (request == null || request.getGuestName() == null || request.getGuestName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "guestName is required");
    }
    if (request.getRoomId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "roomId is required");
    }
    Room room = roomRepository.findById(request.getRoomId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Room not found"));
    LocalDate checkInDate = parseStrictDate(request.getCheckInDate(), "checkInDate");
    LocalDate checkOutDate = parseStrictDate(request.getCheckOutDate(), "checkOutDate");
    if (checkInDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "checkInDate cannot be in the past");
    }
    if (!checkOutDate.isAfter(checkInDate)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "checkOutDate must be after checkInDate");
    }
    long nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
    if (nights > MAX_NIGHTS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A booking lasts at most 14 nights");
    }
    if (hasConflict(room.getId(), checkInDate, checkOutDate)) {
      throw new ApiException(HttpStatus.CONFLICT, "Room is already booked for these nights");
    }

    Booking booking = new Booking();
    booking.setRoom(room);
    booking.setGuestName(request.getGuestName().trim());
    booking.setCheckInDate(checkInDate);
    booking.setCheckOutDate(checkOutDate);
    booking.setNightlyRate(room.getNightlyRate());
    booking.setRoomCharge((int) nights * room.getNightlyRate());
    booking.setStatus(BookingStatus.BOOKED);
    return bookingRepository.save(booking);
  }
}

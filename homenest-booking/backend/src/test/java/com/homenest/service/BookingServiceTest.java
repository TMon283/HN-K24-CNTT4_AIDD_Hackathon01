package com.homenest.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.homenest.exception.ApiException;
import com.homenest.model.Booking;
import com.homenest.model.BookingStatus;
import com.homenest.model.Room;
import com.homenest.model.RoomType;
import com.homenest.repository.BookingRepository;
import com.homenest.repository.RoomRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

/** Unit tests without MySQL. Test data mirrors the sample data (S0) of database/init.sql. */
class BookingServiceTest {
  private static final String TODAY = "2026-12-18";

  private BookingRepository bookingRepository;
  private RoomRepository roomRepository;
  private BookingService service;
  private List<Booking> bookings;

  @BeforeEach
  void setUp() {
    bookingRepository = mock(BookingRepository.class);
    roomRepository = mock(RoomRepository.class);
    service = new BookingService(bookingRepository, roomRepository, TODAY);
    bookings = sampleBookings();
    when(bookingRepository.findAllByOrderByIdAsc()).thenReturn(bookings);
    when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
    for (Booking b : bookings) {
      when(bookingRepository.findById(b.getId())).thenReturn(Optional.of(b));
    }
    when(bookingRepository.findById(9999L)).thenReturn(Optional.empty());
  }

  // ---------- helpers ----------

  private static Room room(long id, String name, RoomType type, int rate) {
    Room r = new Room();
    r.setId(id);
    r.setName(name);
    r.setRoomType(type);
    r.setNightlyRate(rate);
    return r;
  }

  private static Booking booking(long id, Room room, String in, String out, BookingStatus status) {
    Booking b = new Booking();
    b.setId(id);
    b.setRoom(room);
    b.setGuestName("Guest " + id);
    b.setCheckInDate(LocalDate.parse(in));
    b.setCheckOutDate(LocalDate.parse(out));
    b.setNightlyRate(room.getNightlyRate());
    b.setRoomCharge((int) (room.getNightlyRate() * (LocalDate.parse(out).toEpochDay() - LocalDate.parse(in).toEpochDay())));
    b.setStatus(status);
    return b;
  }

  /** Same rooms, dates and statuses as the 21 sample bookings in init.sql. */
  private static List<Booking> sampleBookings() {
    Room r1 = room(1, "Room 101", RoomType.STANDARD, 400000);
    Room r2 = room(2, "Room 102", RoomType.STANDARD, 450000);
    Room r3 = room(3, "Room 103", RoomType.STANDARD, 500000);
    Room r4 = room(4, "Room 104", RoomType.STANDARD, 550000);
    Room r5 = room(5, "Room 201", RoomType.DELUXE, 800000);
    Room r6 = room(6, "Room 202", RoomType.DELUXE, 850000);
    Room r7 = room(7, "Room 203", RoomType.DELUXE, 900000);
    Room r8 = room(8, "Room 204", RoomType.DELUXE, 1000000);
    BookingStatus B = BookingStatus.BOOKED;
    BookingStatus I = BookingStatus.CHECKED_IN;
    BookingStatus O = BookingStatus.CHECKED_OUT;
    BookingStatus C = BookingStatus.CANCELLED;
    List<Booking> list = new ArrayList<>(List.of(
        booking(1, r1, "2026-12-18", "2026-12-20", B),
        booking(2, r2, "2026-12-19", "2026-12-21", B),
        booking(3, r5, "2026-12-16", "2026-12-19", I),
        booking(4, r6, "2026-12-17", "2026-12-18", I),
        booking(5, r3, "2026-12-27", "2026-12-29", B),
        booking(6, r4, "2026-12-22", "2026-12-25", B),
        booking(7, r7, "2026-12-20", "2026-12-22", B),
        booking(8, r7, "2026-12-24", "2026-12-26", B),
        booking(9, r2, "2026-12-23", "2026-12-25", B),
        booking(10, r8, "2026-12-15", "2026-12-17", O),
        booking(11, r1, "2026-12-22", "2026-12-24", C),
        booking(12, r3, "2026-12-20", "2026-12-23", B),
        booking(13, r6, "2026-12-19", "2026-12-20", B),
        booking(14, r8, "2026-12-17", "2026-12-19", B),
        booking(15, r4, "2026-12-12", "2026-12-15", O),
        booking(16, r5, "2026-12-10", "2026-12-13", O),
        booking(17, r1, "2026-12-14", "2026-12-17", O),
        booking(18, r2, "2026-12-15", "2026-12-16", O),
        booking(19, r6, "2026-12-14", "2026-12-17", C),
        booking(20, r5, "2026-12-27", "2026-12-30", B),
        booking(21, r7, "2026-12-28", "2026-12-30", C)));
    list.get(8).setChangeCount(2);
    list.get(8).setChangeFee(90000);
    return list;
  }

  private List<Long> ids(String status, String date, String minNights) {
    return service.listBookings(status, date, minNights).stream().map(Booking::getId).toList();
  }

  private static void assertApiError(HttpStatus expected, Runnable action) {
    ApiException ex = assertThrows(ApiException.class, action::run);
    assertEquals(expected, ex.getStatus());
  }

  // ---------- AC-F: list filters ----------

  @Test
  void f01_dateFilterIncludesCheckInOnThatDay() {
    assertEquals(List.of(1L, 3L, 14L), ids(null, "2026-12-18", null));
  }

  @Test
  void f02_dateFilterExcludesCheckOutOnThatDay() {
    assertEquals(false, ids(null, "2026-12-18", null).contains(4L));
  }

  @Test
  void f03_dateFilterHalfOpenBoundaries() {
    assertEquals(List.of(3L, 4L, 14L), ids(null, "2026-12-17", null));
  }

  @Test
  void f04_minNights3() {
    assertEquals(List.of(3L, 6L, 12L, 15L, 16L, 17L, 19L, 20L), ids(null, null, "3"));
  }

  @Test
  void f05_minNights1ReturnsAll() {
    assertEquals(21, ids(null, null, "1").size());
  }

  @Test
  void f06_statusAndMinNights() {
    assertEquals(List.of(6L, 12L, 20L), ids("BOOKED", null, "3"));
  }

  @Test
  void f07_statusDateAndMinNights() {
    assertEquals(List.of(1L, 14L), ids("BOOKED", "2026-12-18", "2"));
  }

  @Test
  void f08_dateAndMinNights() {
    assertEquals(List.of(3L), ids(null, "2026-12-18", "3"));
  }

  @ParameterizedTest(name = "f09-f14 minNights=''{0}'' -> 400")
  @ValueSource(strings = {"0", "-1", "1.5", "abc", "", "99999999999", "2147483648", "+3", " 3"})
  void f09to14_invalidMinNights(String raw) {
    assertApiError(HttpStatus.BAD_REQUEST, () -> service.listBookings(null, null, raw));
  }

  @Test
  void minNightsUpperBoundIsAccepted() {
    assertEquals(List.of(), ids(null, null, String.valueOf(Integer.MAX_VALUE)));
  }

  @Test
  void minNightsLeadingZeroIsThree() {
    assertEquals(ids(null, null, "3"), ids(null, null, "03"));
    assertEquals(List.of(3L, 6L, 12L, 15L, 16L, 17L, 19L, 20L), ids(null, null, "03"));
  }

  @Test
  void minNightsElevenDigitsWithLeadingZerosIsOne() {
    assertEquals(21, ids(null, null, "00000000001").size());
  }

  @Test
  void minNights2147483647IsValid() {
    assertEquals(List.of(), ids(null, null, "2147483647"));
  }

  @ParameterizedTest(name = "minNights=''{0}'' -> 400 with message")
  @ValueSource(strings = {"2147483648", "99999999999", "99999999999999999999", "+3", "3.5", "abc", ""})
  void minNightsInvalidReturns400WithMessage(String raw) {
    ApiException ex = assertThrows(ApiException.class, () -> service.listBookings(null, null, raw));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals("minNights must be an integer >= 1", ex.getMessage());
  }

  @ParameterizedTest(name = "f15 date=''{0}'' -> 400")
  @ValueSource(strings = {"2026-02-30", "18-12-2026"})
  void f15_invalidDate(String raw) {
    assertApiError(HttpStatus.BAD_REQUEST, () -> service.listBookings(null, raw, null));
  }

  @Test
  void f16_invalidStatus() {
    assertApiError(HttpStatus.BAD_REQUEST, () -> service.listBookings("UNKNOWN", null, null));
  }

  @Test
  void f17_noFiltersReturnsAllSortedById() {
    List<Long> all = ids(null, null, null);
    assertEquals(21, all.size());
    assertEquals(all.stream().sorted().toList(), all);
  }

  @Test
  void validationOrderStatusBeforeDateBeforeMinNights() {
    ApiException statusErr = assertThrows(ApiException.class, () -> service.listBookings("X", "bad", "0"));
    assertEquals("Invalid status filter", statusErr.getMessage());
    ApiException dateErr = assertThrows(ApiException.class, () -> service.listBookings(null, "bad", "0"));
    assertEquals("date must be a valid YYYY-MM-DD date", dateErr.getMessage());
  }

  @Test
  void reg06_statusFilterKept() {
    assertEquals(List.of(11L, 19L, 21L), ids("CANCELLED", null, null));
  }

  // ---------- AC-CI: check-in ----------

  @Test
  void ci01_checkInOnCheckInDay() {
    Booking result = service.checkIn(1L);
    assertEquals(BookingStatus.CHECKED_IN, result.getStatus());
    verify(bookingRepository).save(result);
  }

  @Test
  void ci02_lateGuestCanCheckIn() {
    assertEquals(BookingStatus.CHECKED_IN, service.checkIn(14L).getStatus());
  }

  @Test
  void ci03_beforeCheckInDate() {
    assertApiError(HttpStatus.CONFLICT, () -> service.checkIn(2L));
    assertEquals(BookingStatus.BOOKED, bookings.get(1).getStatus());
    verify(bookingRepository, never()).save(any());
  }

  @Test
  void ci04_alreadyCheckedIn() {
    assertApiError(HttpStatus.CONFLICT, () -> service.checkIn(3L));
  }

  @Test
  void ci05_cancelled() {
    assertApiError(HttpStatus.CONFLICT, () -> service.checkIn(11L));
  }

  @Test
  void ci06_checkedOut() {
    assertApiError(HttpStatus.CONFLICT, () -> service.checkIn(10L));
  }

  @Test
  void ci07_notFound() {
    assertApiError(HttpStatus.NOT_FOUND, () -> service.checkIn(9999L));
  }

  @Test
  void ci09_bookedButCheckOutReached() {
    Room r = bookings.get(0).getRoom();
    Booking stale = booking(50, r, "2026-12-16", "2026-12-18", BookingStatus.BOOKED);
    when(bookingRepository.findById(50L)).thenReturn(Optional.of(stale));
    ApiException ex = assertThrows(ApiException.class, () -> service.checkIn(50L));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals("Check-out date has passed", ex.getMessage());
  }

  @Test
  void ci10_checkInChangesOnlyStatus() {
    Booking b = bookings.get(0);
    Room roomBefore = b.getRoom();
    LocalDate in = b.getCheckInDate();
    LocalDate out = b.getCheckOutDate();
    int rate = b.getNightlyRate();
    int charge = b.getRoomCharge();
    service.checkIn(1L);
    assertEquals(roomBefore, b.getRoom());
    assertEquals(in, b.getCheckInDate());
    assertEquals(out, b.getCheckOutDate());
    assertEquals(rate, b.getNightlyRate());
    assertEquals(charge, b.getRoomCharge());
    assertEquals(0, b.getChangeCount());
    assertEquals(0, b.getChangeFee());
    assertEquals(0, b.getCancelFee());
    assertEquals(0, b.getRefundAmount());
    assertEquals(null, b.getCancelledDate());
  }

  @Test
  void checkInStatusCheckedBeforeDates() {
    // cancelled booking whose dates are also out of range: status error wins
    ApiException ex = assertThrows(ApiException.class, () -> service.checkIn(21L));
    assertEquals("Only BOOKED bookings can be checked in", ex.getMessage());
  }
}

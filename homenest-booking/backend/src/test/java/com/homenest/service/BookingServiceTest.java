package com.homenest.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.homenest.dto.ChangeDateRequest;
import com.homenest.dto.ChangeRoomRequest;
import com.homenest.dto.CreateBookingRequest;
import com.homenest.dto.DateChangeResponse;
import com.homenest.exception.ApiException;
import com.homenest.model.Booking;
import com.homenest.model.BookingDateChange;
import com.homenest.model.BookingStatus;
import com.homenest.model.Room;
import com.homenest.model.RoomType;
import com.homenest.repository.BookingDateChangeRepository;
import com.homenest.repository.BookingRepository;
import com.homenest.repository.RoomRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
  private BookingDateChangeRepository dateChangeRepository;
  private BookingService service;
  private List<Booking> bookings;
  private List<BookingDateChange> savedChanges;

  @BeforeEach
  void setUp() {
    bookingRepository = mock(BookingRepository.class);
    roomRepository = mock(RoomRepository.class);
    dateChangeRepository = mock(BookingDateChangeRepository.class);
    service = new BookingService(bookingRepository, roomRepository, dateChangeRepository, TODAY);
    bookings = sampleBookings();
    savedChanges = new ArrayList<>();
    when(bookingRepository.findAllByOrderByIdAsc()).thenReturn(bookings);
    // in-memory versions of the repository queries the service relies on
    when(bookingRepository.findByRoomIdAndStatusIn(anyLong(), anyList())).thenAnswer(inv -> {
      Long roomId = inv.getArgument(0);
      List<BookingStatus> statuses = inv.getArgument(1);
      return bookings.stream()
          .filter(b -> b.getRoom().getId().equals(roomId) && statuses.contains(b.getStatus()))
          .toList();
    });
    when(dateChangeRepository.save(any(BookingDateChange.class))).thenAnswer(inv -> {
      BookingDateChange c = inv.getArgument(0);
      c.setId((long) savedChanges.size() + 1);
      savedChanges.add(c);
      return c;
    });
    when(dateChangeRepository.findByBookingIdOrderByIdAsc(anyLong())).thenAnswer(inv -> {
      Long bookingId = inv.getArgument(0);
      return savedChanges.stream().filter(c -> c.getBooking().getId().equals(bookingId)).toList();
    });
    when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
    for (Booking b : bookings) {
      when(bookingRepository.findById(b.getId())).thenReturn(Optional.of(b));
    }
    when(bookingRepository.findById(9999L)).thenReturn(Optional.empty());
    for (Booking b : bookings) {
      when(roomRepository.findById(b.getRoom().getId())).thenReturn(Optional.of(b.getRoom()));
    }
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
    cancelled(list.get(10), 400000, 400000, "2026-12-16");
    cancelled(list.get(18), 850000, 1700000, "2026-12-10");
    cancelled(list.get(20), 0, 1800000, "2026-12-16");
    return list;
  }

  private static void cancelled(Booking b, int cancelFee, int refund, String cancelledDate) {
    b.setCancelFee(cancelFee);
    b.setRefundAmount(refund);
    b.setCancelledDate(LocalDate.parse(cancelledDate));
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

  // ---------- AC-CD: change check-in date (4.2) ----------

  private BookingService.DateChangeResult change(long id, String newDate) {
    ChangeDateRequest req = new ChangeDateRequest();
    req.setNewCheckInDate(newDate);
    return service.changeCheckInDate(id, req);
  }

  private Booking find(long id) {
    return bookings.stream().filter(b -> b.getId() == id).findFirst().orElseThrow();
  }

  /** Adds a BOOKED booking to the in-memory data (used for notice-day boundaries). */
  private Booking addBooking(long id, int roomIndexFromBooking, String in, String out) {
    Booking b = booking(id, find(roomIndexFromBooking).getRoom(), in, out, BookingStatus.BOOKED);
    bookings.add(b);
    when(bookingRepository.findById(id)).thenReturn(Optional.of(b));
    return b;
  }

  private void assertNoChangeSaved() {
    verify(bookingRepository, never()).save(any());
    verify(dateChangeRepository, never()).save(any());
  }

  @Test
  void cd01_notice9DaysFree_andCd25HistoryFields_andCd28Unchanged() {
    Booking b = find(5);
    Room room = b.getRoom();
    BookingService.DateChangeResult r = change(5, "2026-12-30");
    assertEquals(0, r.fee());
    assertEquals(LocalDate.parse("2026-12-30"), b.getCheckInDate());
    assertEquals(LocalDate.parse("2027-01-01"), b.getCheckOutDate());
    assertEquals(1, b.getChangeCount());
    assertEquals(0, b.getChangeFee());
    assertEquals(1000000, b.getRoomCharge());
    assertEquals(500000, b.getNightlyRate());
    assertEquals(room, b.getRoom());
    assertEquals(1, r.history().size());
    DateChangeResponse h = r.history().get(0);
    assertEquals(5L, h.bookingId());
    assertEquals(LocalDate.parse("2026-12-27"), h.oldCheckInDate());
    assertEquals(LocalDate.parse("2026-12-30"), h.newCheckInDate());
    assertEquals(9, h.noticeDays());
    assertEquals(0, h.fee());
    assertEquals(LocalDate.parse(TODAY), h.changedDate());
  }

  @Test
  void cd02_notice6Days10Percent() {
    BookingService.DateChangeResult r = change(8, "2026-12-27");
    assertEquals(180000, r.fee());
    assertEquals(LocalDate.parse("2026-12-29"), find(8).getCheckOutDate());
    assertEquals(180000, find(8).getChangeFee());
  }

  @Test
  void cd03_notice4Days10Percent() {
    assertEquals(165000, change(6, "2026-12-26").fee());
    assertEquals(LocalDate.parse("2026-12-29"), find(6).getCheckOutDate());
  }

  @Test
  void cd04_notice2Days25Percent() {
    assertEquals(375000, change(12, "2026-12-23").fee());
    assertEquals(LocalDate.parse("2026-12-26"), find(12).getCheckOutDate());
  }

  @Test
  void cd05_notice0Days25Percent() {
    assertEquals(200000, change(1, "2026-12-20").fee());
    assertEquals(LocalDate.parse("2026-12-22"), find(1).getCheckOutDate());
  }

  @Test
  void cd06_boundary7DaysFree() {
    addBooking(60, 1, "2026-12-25", "2026-12-26");
    assertEquals(0, change(60, "2026-12-26").fee());
  }

  @Test
  void cd07_boundary3Days10Percent() {
    addBooking(61, 1, "2026-12-21", "2026-12-22");
    assertEquals(40000, change(61, "2026-12-23").fee());
  }

  @Test
  void cd08_ownOldStayDoesNotBlock() {
    assertEquals(225000, change(2, "2026-12-20").fee());
    assertEquals(LocalDate.parse("2026-12-22"), find(2).getCheckOutDate());
  }

  @Test
  void cd09_conflictWithOtherBooking() {
    ApiException ex = assertThrows(ApiException.class, () -> change(7, "2026-12-23"));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(LocalDate.parse("2026-12-20"), find(7).getCheckInDate());
    assertEquals(0, find(7).getChangeCount());
    assertNoChangeSaved();
  }

  @Test
  void cd10_halfOpenBoundaryNoConflict() {
    assertEquals(450000, change(7, "2026-12-22").fee());
  }

  @Test
  void cd11_cancelledBookingDoesNotBlock() {
    assertEquals(200000, change(1, "2026-12-22").fee());
  }

  @Test
  void cd12_twoChangesAlready() {
    assertApiError(HttpStatus.CONFLICT, () -> change(9, "2026-12-26"));
    assertNoChangeSaved();
  }

  @Test
  void cd13_twoChangesThenThirdRejected() {
    assertEquals(180000, change(8, "2026-12-27").fee());
    BookingService.DateChangeResult second = change(8, "2026-12-31");
    assertEquals(0, second.fee());
    assertEquals(2, find(8).getChangeCount());
    assertEquals(180000, find(8).getChangeFee());
    assertEquals(2, second.history().size());
    assertEquals(LocalDate.parse("2026-12-24"), second.history().get(0).oldCheckInDate());
    assertEquals(6, second.history().get(0).noticeDays());
    assertEquals(LocalDate.parse("2026-12-27"), second.history().get(1).oldCheckInDate());
    assertEquals(9, second.history().get(1).noticeDays());
    ApiException ex = assertThrows(ApiException.class, () -> change(8, "2027-01-05"));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    verify(dateChangeRepository, times(2)).save(any());
  }

  @ParameterizedTest(name = "cd14/15 newCheckInDate=''{0}'' -> 400")
  @ValueSource(strings = {"2026/12/30", "2026-02-30", ""})
  void cd14_cd15_invalidDate(String raw) {
    assertApiError(HttpStatus.BAD_REQUEST, () -> change(5, raw));
    assertNoChangeSaved();
  }

  @Test
  void cd16_missingDateOrBody() {
    assertApiError(HttpStatus.BAD_REQUEST, () -> change(5, null));
    assertApiError(HttpStatus.BAD_REQUEST, () -> service.changeCheckInDate(5L, null));
  }

  @Test
  void cd17_pastDate() {
    ApiException ex = assertThrows(ApiException.class, () -> change(5, "2026-12-17"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals("newCheckInDate cannot be in the past", ex.getMessage());
  }

  @Test
  void cd18_sameAsCurrentDate() {
    assertApiError(HttpStatus.BAD_REQUEST, () -> change(5, "2026-12-27"));
  }

  @Test
  void cd19_checkInDatePassed() {
    assertApiError(HttpStatus.CONFLICT, () -> change(14, "2026-12-28"));
  }

  @Test
  void cd20_checkedIn() {
    assertApiError(HttpStatus.CONFLICT, () -> change(3, "2026-12-28"));
  }

  @Test
  void cd21_cancelled() {
    assertApiError(HttpStatus.CONFLICT, () -> change(11, "2026-12-28"));
  }

  @Test
  void cd22_notFound() {
    assertApiError(HttpStatus.NOT_FOUND, () -> change(9999, "2026-12-28"));
  }

  @Test
  void cd23_inputValidatedBeforeStatus() {
    assertApiError(HttpStatus.BAD_REQUEST, () -> change(3, "2026-02-30"));
  }

  @Test
  void cd24_historyEmptyAndNotFound() {
    assertEquals(List.of(), service.getDateChanges(5L));
    assertApiError(HttpStatus.NOT_FOUND, () -> service.getDateChanges(9999L));
  }

  @Test
  void cd27_roundingHalfUp() {
    assertEquals(123457, BookingService.changeFee(1234565, 5));
    assertEquals(308641, BookingService.changeFee(1234565, 1));
  }

  @Test
  void changeFeeTierBoundaries() {
    assertEquals(0, BookingService.changeFee(1000000, 7));
    assertEquals(100000, BookingService.changeFee(1000000, 6));
    assertEquals(100000, BookingService.changeFee(1000000, 3));
    assertEquals(250000, BookingService.changeFee(1000000, 2));
    assertEquals(250000, BookingService.changeFee(1000000, 0));
  }

  @Test
  void db02_oneHistoryRowPerSuccessfulChange() {
    change(5, "2026-12-30");
    verify(dateChangeRepository, times(1)).save(any());
    verify(bookingRepository, times(1)).save(find(5));
  }

  // ---------- AC-CX: cancel (4.3) ----------

  private void assertCancelled(long id, int fee, int refund) {
    Booking b = service.cancel(id);
    assertEquals(BookingStatus.CANCELLED, b.getStatus());
    assertEquals(fee, b.getCancelFee());
    assertEquals(refund, b.getRefundAmount());
    assertEquals(LocalDate.parse(TODAY), b.getCancelledDate());
  }

  @Test
  void cx01_notice9DaysNoPenalty() {
    assertCancelled(20, 0, 2400000);
  }

  @Test
  void cx02_notice4DaysOneNight() {
    assertCancelled(6, 550000, 1100000);
  }

  @Test
  void cx03_notice2DaysTwoNights() {
    assertCancelled(12, 1000000, 500000);
  }

  @Test
  void cx04_oneNightStayPenaltyCappedAtOneNight() {
    assertCancelled(13, 850000, 0);
  }

  @Test
  void cx05_cancelOnCheckInDay() {
    assertCancelled(1, 800000, 0);
  }

  @Test
  void cx06_changeFeeNotRefunded() {
    assertCancelled(9, 450000, 450000);
    assertEquals(90000, find(9).getChangeFee());
  }

  @Test
  void cx07_boundary7Days() {
    addBooking(62, 2, "2026-12-25", "2026-12-27");
    assertCancelled(62, 0, 900000);
  }

  @Test
  void cx08_boundary3Days() {
    addBooking(63, 5, "2026-12-21", "2026-12-23");
    assertCancelled(63, 500000, 500000);
  }

  @Test
  void cx09_boundary2Days() {
    assertCancelled(7, 1800000, 0);
  }

  @Test
  void penaltyNightsTiers() {
    assertEquals(0, BookingService.penaltyNights(7, 3));
    assertEquals(1, BookingService.penaltyNights(6, 3));
    assertEquals(1, BookingService.penaltyNights(3, 3));
    assertEquals(2, BookingService.penaltyNights(2, 3));
    assertEquals(2, BookingService.penaltyNights(0, 3));
    assertEquals(1, BookingService.penaltyNights(0, 1));
    assertEquals(0, BookingService.penaltyNights(10, 1));
  }

  @Test
  void cx10_checkInDatePassed() {
    assertApiError(HttpStatus.CONFLICT, () -> service.cancel(14L));
    verify(bookingRepository, never()).save(any());
  }

  @Test
  void cx11_checkedIn() {
    assertApiError(HttpStatus.CONFLICT, () -> service.cancel(3L));
  }

  @Test
  void cx12_alreadyCancelled() {
    assertApiError(HttpStatus.CONFLICT, () -> service.cancel(11L));
  }

  @Test
  void cx13_checkedOut() {
    assertApiError(HttpStatus.CONFLICT, () -> service.cancel(10L));
  }

  @Test
  void cx14_notFound() {
    assertApiError(HttpStatus.NOT_FOUND, () -> service.cancel(9999L));
  }

  @Test
  void cx15_cancelledCannotCheckIn() {
    service.cancel(1L);
    assertApiError(HttpStatus.CONFLICT, () -> service.checkIn(1L));
  }

  @Test
  void cx16_cancelledCannotChangeDate() {
    service.cancel(5L);
    assertApiError(HttpStatus.CONFLICT, () -> change(5, "2026-12-30"));
  }

  @Test
  void cx18_cancelledBookingFreesRoom() {
    service.cancel(6L);
    Room r4 = find(6).getRoom();
    when(roomRepository.findById(r4.getId())).thenReturn(Optional.of(r4));
    CreateBookingRequest req = new CreateBookingRequest();
    req.setRoomId(r4.getId());
    req.setGuestName("New guest");
    req.setCheckInDate("2026-12-22");
    req.setCheckOutDate("2026-12-25");
    assertEquals(BookingStatus.BOOKED, service.createBooking(req).getStatus());
  }

  @Test
  void db04_cancelChangesOnlyFourFields() {
    Booking b = find(6);
    Room room = b.getRoom();
    LocalDate in = b.getCheckInDate();
    LocalDate out = b.getCheckOutDate();
    service.cancel(6L);
    assertEquals(room, b.getRoom());
    assertEquals(in, b.getCheckInDate());
    assertEquals(out, b.getCheckOutDate());
    assertEquals(550000, b.getNightlyRate());
    assertEquals(1650000, b.getRoomCharge());
    assertEquals(0, b.getChangeCount());
    assertEquals(0, b.getChangeFee());
  }

  // ---------- AC-CR: same-type room change (4.3, QD1-QD7) ----------

  private static final ObjectMapper JSON = new ObjectMapper();

  private Booking changeRoomJson(long id, String targetRoomIdJson) throws Exception {
    ChangeRoomRequest req = new ChangeRoomRequest();
    req.setTargetRoomId(targetRoomIdJson == null ? null : JSON.readTree(targetRoomIdJson));
    return service.changeRoom(id, req);
  }

  private void assertRoomError(HttpStatus expected, String message, long id, String targetJson) {
    ApiException ex = assertThrows(ApiException.class, () -> changeRoomJson(id, targetJson));
    assertEquals(expected, ex.getStatus());
    if (message != null) {
      assertEquals(message, ex.getMessage());
    }
    verify(bookingRepository, never()).save(any());
  }

  @Test
  void cr01_differentRoomType() {
    assertRoomError(HttpStatus.CONFLICT, "Target room must be the same room type", 5, "5");
    assertEquals(3L, find(5).getRoom().getId());
  }

  @Test
  void cr02_booking1ToRoom103() throws Exception {
    Booking b = changeRoomJson(1, "3");
    assertEquals(3L, b.getRoom().getId());
    assertEquals("Room 103", b.getRoom().getName());
    assertEquals(LocalDate.parse("2026-12-18"), b.getCheckInDate());
    assertEquals(LocalDate.parse("2026-12-20"), b.getCheckOutDate());
    assertEquals(400000, b.getNightlyRate());
    assertEquals(800000, b.getRoomCharge());
    assertEquals(BookingStatus.BOOKED, b.getStatus());
    assertEquals(0, b.getChangeCount());
    assertEquals(0, b.getChangeFee());
  }

  @Test
  void cr03_booking5ToRoom104() throws Exception {
    assertEquals(4L, changeRoomJson(5, "4").getRoom().getId());
  }

  @Test
  void cr04_checkedIn() {
    assertRoomError(HttpStatus.CONFLICT, "Only BOOKED bookings can change room", 3, "6");
  }

  @Test
  void cr05_checkInDatePassed() {
    assertRoomError(HttpStatus.CONFLICT, "Check-in date has passed", 14, "7");
  }

  @Test
  void cr06_cheaperRoomKeepsPrice() throws Exception {
    Booking b = changeRoomJson(5, "1");
    assertEquals(1L, b.getRoom().getId());
    assertEquals(500000, b.getNightlyRate());
    assertEquals(1000000, b.getRoomCharge());
  }

  @Test
  void cr07_pricierRoomKeepsPrice() throws Exception {
    Booking b = changeRoomJson(5, "4");
    assertEquals(500000, b.getNightlyRate());
    assertEquals(1000000, b.getRoomCharge());
  }

  @Test
  void cr08_cr09_roomChangeDoesNotCountAsDateChange() throws Exception {
    Booking b = changeRoomJson(9, "1");
    assertEquals(1L, b.getRoom().getId());
    assertEquals(2, b.getChangeCount());
    assertEquals(90000, b.getChangeFee());
    assertApiError(HttpStatus.CONFLICT, () -> change(9, "2026-12-26"));
  }

  @Test
  void cr10_targetRoomTaken() {
    assertRoomError(HttpStatus.CONFLICT, "Target room is already booked for these nights", 6, "2");
    assertEquals(4L, find(6).getRoom().getId());
  }

  @Test
  void cr11_halfOpenBoundary() throws Exception {
    assertEquals(1L, changeRoomJson(12, "1").getRoom().getId());
  }

  @Test
  void cr12_cancelledBookingDoesNotBlock() throws Exception {
    assertEquals(1L, changeRoomJson(6, "1").getRoom().getId());
  }

  @Test
  void cr13_sameRoom() {
    assertRoomError(HttpStatus.CONFLICT, "Target room must be different from current room", 5, "3");
  }

  @Test
  void cr14_cr15_missingOrNull() {
    assertRoomError(HttpStatus.BAD_REQUEST, "targetRoomId is required", 5, null);
    assertRoomError(HttpStatus.BAD_REQUEST, "targetRoomId is required", 5, "null");
    assertApiError(HttpStatus.BAD_REQUEST, () -> service.changeRoom(5L, null));
  }

  @ParameterizedTest(name = "cr16/17/18/25/26 targetRoomId={0} -> 400")
  @ValueSource(strings = {"\"abc\"", "\"3\"", "3.5", "3.0", "9223372036854775808", "true", "[3]"})
  void cr16_cr17_cr18_cr25_cr26_notJsonInteger(String json) {
    assertRoomError(HttpStatus.BAD_REQUEST, "targetRoomId must be an integer", 5, json);
  }

  @Test
  void cr20_bookingNotFound() {
    assertRoomError(HttpStatus.NOT_FOUND, "Booking not found", 9999, "1");
  }

  @Test
  void cr21_statusCheckedBeforeTargetRoom() {
    assertRoomError(HttpStatus.CONFLICT, "Only BOOKED bookings can change room", 11, "9999");
  }

  @ParameterizedTest(name = "cr22/27/28 targetRoomId={0} -> 404")
  @ValueSource(strings = {"9999", "0", "-1"})
  void cr22_cr27_cr28_roomNotFound(String json) {
    assertRoomError(HttpStatus.NOT_FOUND, "Room not found", 5, json);
  }

  @Test
  void cr24_db05_onlyRoomChangesAndNoHistory() throws Exception {
    changeRoomJson(5, "1");
    verify(bookingRepository, times(1)).save(find(5));
    verify(dateChangeRepository, never()).save(any());
    assertEquals(LocalDate.parse("2026-12-27"), find(5).getCheckInDate());
    assertEquals(0, find(5).getChangeCount());
  }

  @Test
  void cx17_cancelledCannotChangeRoom() {
    service.cancel(5L);
    ApiException ex = assertThrows(ApiException.class, () -> changeRoomJson(5, "4"));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
  }

  // ---------- AC-RP: daily report (4.3) ----------

  private Map<String, Object> report(String date) {
    when(roomRepository.count()).thenReturn(8L);
    return service.dailyReport(date);
  }

  private static void assertReport(Map<String, Object> r, long occupied, long rate, long revenue, long fees) {
    assertEquals(8L, r.get("totalRooms"));
    assertEquals(occupied, r.get("occupiedRooms"));
    assertEquals(rate, r.get("occupancyRate"));
    assertEquals(revenue, r.get("roomRevenue"));
    assertEquals(fees, r.get("cancellationFees"));
  }

  @Test
  void rp01_today() {
    Map<String, Object> r = report("2026-12-18");
    assertEquals("2026-12-18", r.get("date"));
    assertEquals(List.of("date", "totalRooms", "occupiedRooms", "occupancyRate", "roomRevenue", "cancellationFees"),
        List.copyOf(r.keySet()));
    assertReport(r, 3, 38, 2200000, 0);
  }

  @Test
  void rp02_includesCheckedOutExcludesCancelled() {
    assertReport(report("2026-12-16"), 3, 38, 2200000, 400000);
  }

  @Test
  void rp03_roundHalfUp() {
    assertReport(report("2026-12-10"), 1, 13, 800000, 850000);
  }

  @Test
  void rp04_noData() {
    assertReport(report("2027-01-15"), 0, 0, 0, 0);
  }

  @Test
  void rp05_distinctRooms() {
    // second non-cancelled stay in Room 101 on the same night: room counted once, revenue counted per booking
    Booking extra = booking(70, find(1).getRoom(), "2026-12-18", "2026-12-19", BookingStatus.CHECKED_OUT);
    bookings.add(extra);
    assertReport(report("2026-12-18"), 3, 38, 2600000, 0);
  }

  @ParameterizedTest(name = "rp06-09 date=''{0}'' -> 400")
  @ValueSource(strings = {"", "2026-13-01", "18/12/2026"})
  void rp07_rp08_rp09_invalidDate(String raw) {
    assertApiError(HttpStatus.BAD_REQUEST, () -> report(raw));
  }

  @Test
  void rp06_missingDate() {
    assertApiError(HttpStatus.BAD_REQUEST, () -> report(null));
  }

  @Test
  void rp10_cancellationTodayIsCounted() {
    service.cancel(6L);
    assertReport(report(TODAY), 3, 38, 2200000, 550000);
  }

  @Test
  void zeroRoomsGivesZeroRate() {
    when(roomRepository.count()).thenReturn(0L);
    assertEquals(0L, service.dailyReport("2026-12-18").get("occupancyRate"));
  }
}

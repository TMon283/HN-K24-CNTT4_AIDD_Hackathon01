package com.homenest.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homenest.dto.ChangeRoomRequest;
import com.homenest.dto.DateChangeResponse;
import com.homenest.exception.ApiException;
import com.homenest.model.Booking;
import com.homenest.repository.BookingDateChangeRepository;
import com.homenest.repository.BookingRepository;
import com.homenest.repository.RoomRepository;
import com.homenest.service.BookingService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookingController.class)
class BookingControllerTest {
  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private BookingService bookingService;

  @Test
  void ci08_nonNumericPathIdReturns400Json() throws Exception {
    mockMvc.perform(post("/api/bookings/abc/check-in"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.error").value("Invalid booking id"));
    verifyNoInteractions(bookingService);
  }

  @Test
  void err01_serviceErrorsUseErrorJson() throws Exception {
    when(bookingService.checkIn(9999L)).thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
    mockMvc.perform(post("/api/bookings/9999/check-in"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.error").value("Booking not found"));
  }

  @Test
  void err01_conflictUsesErrorJson() throws Exception {
    when(bookingService.checkIn(2L)).thenThrow(new ApiException(HttpStatus.CONFLICT, "Check-in date has not arrived yet"));
    mockMvc.perform(post("/api/bookings/2/check-in"))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.error").value("Check-in date has not arrived yet"));
  }

  @Test
  void err01_invalidMinNightsUsesErrorJson() throws Exception {
    when(bookingService.listBookings(null, null, "0"))
        .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "minNights must be an integer >= 1"));
    mockMvc.perform(get("/api/bookings").param("minNights", "0"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.error").value("minNights must be an integer >= 1"));
  }

  @Test
  void err02_noStackTraceOrExceptionClassInBody() throws Exception {
    mockMvc.perform(post("/api/bookings/abc/check-in"))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(not(containsString("Exception"))))
        .andExpect(content().string(not(containsString("at com."))))
        .andExpect(content().string(not(containsString("trace"))));
  }

  @Test
  void changeDateResponseHasBookingFeeAndHistory() throws Exception {
    Booking b = new Booking();
    b.setId(5L);
    DateChangeResponse h = new DateChangeResponse(1L, 5L, LocalDate.parse("2026-12-27"),
        LocalDate.parse("2026-12-30"), 9, 0, LocalDate.parse("2026-12-18"));
    when(bookingService.changeCheckInDate(eq(5L), any()))
        .thenReturn(new BookingService.DateChangeResult(b, 0, List.of(h)));
    mockMvc.perform(post("/api/bookings/5/change-date")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"newCheckInDate\":\"2026-12-30\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.booking.id").value(5))
        .andExpect(jsonPath("$.fee").value(0))
        .andExpect(jsonPath("$.history[0].oldCheckInDate").value("2026-12-27"))
        .andExpect(jsonPath("$.history[0].noticeDays").value(9))
        .andExpect(jsonPath("$.history[0].changedDate").value("2026-12-18"));
  }

  @Test
  void changeDateMalformedJsonReturns400() throws Exception {
    mockMvc.perform(post("/api/bookings/5/change-date")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"newCheckInDate\":"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Invalid JSON payload"));
  }

  @Test
  void dateChangesEndpointReturnsHistory() throws Exception {
    when(bookingService.getDateChanges(5L)).thenReturn(List.of());
    mockMvc.perform(get("/api/bookings/5/date-changes"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.history").isArray());
  }

  // ---------- change-room: body goes through real Jackson and the real service validation ----------

  /** Service with empty mocked repositories: type errors are rejected before any repository call. */
  private final BookingService realService = new BookingService(
      mock(BookingRepository.class), mock(RoomRepository.class), mock(BookingDateChangeRepository.class), "2026-12-18");

  private void expectChangeRoom400(String body, String message) throws Exception {
    when(bookingService.changeRoom(eq(5L), any()))
        .thenAnswer(inv -> realService.changeRoom(5L, inv.<ChangeRoomRequest>getArgument(1)));
    var request = post("/api/bookings/5/change-room").contentType(MediaType.APPLICATION_JSON);
    if (body != null) {
      request = request.content(body);
    }
    mockMvc.perform(request)
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.error").value(message));
  }

  @Test
  void cr14_emptyObject() throws Exception {
    expectChangeRoom400("{}", "targetRoomId is required");
  }

  @Test
  void cr14_noBody() throws Exception {
    expectChangeRoom400(null, "targetRoomId is required");
  }

  @Test
  void cr15_null() throws Exception {
    expectChangeRoom400("{\"targetRoomId\": null}", "targetRoomId is required");
  }

  @Test
  void cr16_text() throws Exception {
    expectChangeRoom400("{\"targetRoomId\":\"abc\"}", "targetRoomId must be an integer");
  }

  @Test
  void cr17_numericString() throws Exception {
    expectChangeRoom400("{\"targetRoomId\":\"3\"}", "targetRoomId must be an integer");
  }

  @Test
  void cr18_decimal() throws Exception {
    expectChangeRoom400("{\"targetRoomId\": 3.5}", "targetRoomId must be an integer");
  }

  @Test
  void cr25_decimalZeroFraction() throws Exception {
    expectChangeRoom400("{\"targetRoomId\": 3.0}", "targetRoomId must be an integer");
  }

  @Test
  void cr26_beyondLongMax() throws Exception {
    expectChangeRoom400("{\"targetRoomId\": 9223372036854775808}", "targetRoomId must be an integer");
  }

  @Test
  void cr19_malformedJson() throws Exception {
    mockMvc.perform(post("/api/bookings/5/change-room")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"targetRoomId\":"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Invalid JSON payload"));
    verifyNoInteractions(bookingService);
  }

  @Test
  void changeRoomIntegerTokenReachesServiceAsIntegralNode() throws Exception {
    Booking b = new Booking();
    b.setId(5L);
    when(bookingService.changeRoom(eq(5L), any())).thenAnswer(inv -> {
      ChangeRoomRequest req = inv.getArgument(1);
      if (!req.getTargetRoomId().isIntegralNumber() || req.getTargetRoomId().longValue() != 4L) {
        throw new AssertionError("expected integral node 4");
      }
      return b;
    });
    mockMvc.perform(post("/api/bookings/5/change-room")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"targetRoomId\": 4}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.booking.id").value(5));
  }
}

package com.homenest.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homenest.exception.ApiException;
import com.homenest.service.BookingService;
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
}

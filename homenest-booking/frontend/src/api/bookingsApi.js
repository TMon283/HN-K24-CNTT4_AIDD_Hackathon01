async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchRooms() {
  return parseResponse(await fetch("/api/rooms"));
}

export async function fetchBookings({ status = "", date = "", minNights = "" } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  if (date) params.set("date", date);
  if (minNights !== "") params.set("minNights", minNights);
  const query = params.toString();
  return parseResponse(await fetch(`/api/bookings${query ? `?${query}` : ""}`));
}

export async function checkInBooking(id) {
  return parseResponse(await fetch(`/api/bookings/${id}/check-in`, { method: "POST" }));
}

export async function changeBookingDate(id, newCheckInDate) {
  return parseResponse(
    await fetch(`/api/bookings/${id}/change-date`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ newCheckInDate }),
    })
  );
}

export async function fetchDateChanges(id) {
  return parseResponse(await fetch(`/api/bookings/${id}/date-changes`));
}

export async function cancelBooking(id) {
  return parseResponse(await fetch(`/api/bookings/${id}/cancel`, { method: "POST" }));
}

export async function changeBookingRoom(id, targetRoomId) {
  return parseResponse(
    await fetch(`/api/bookings/${id}/change-room`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ targetRoomId }),
    })
  );
}

export async function fetchDailyReport(date) {
  const params = new URLSearchParams({ date });
  return parseResponse(await fetch(`/api/reports/daily?${params.toString()}`));
}

export async function createBooking(payload) {
  return parseResponse(
    await fetch("/api/bookings", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

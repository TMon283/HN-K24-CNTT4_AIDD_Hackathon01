import { useEffect, useState } from "react";
import {
  cancelBooking,
  changeBookingDate,
  changeBookingRoom,
  checkInBooking,
  createBooking,
  fetchBookings,
  fetchDailyReport,
  fetchDateChanges,
  fetchHealth,
  fetchRooms,
} from "./api/bookingsApi";

const INITIAL_FORM = {
  roomId: "1",
  guestName: "",
  checkInDate: "2026-12-26",
  checkOutDate: "2026-12-27",
};

const STATUS_LABELS = {
  BOOKED: "Đã đặt",
  CHECKED_IN: "Đang ở",
  CHECKED_OUT: "Đã trả phòng",
  CANCELLED: "Đã huỷ",
};

const ROOM_TYPE_LABELS = {
  STANDARD: "Tiêu chuẩn",
  DELUXE: "Cao cấp",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [rooms, setRooms] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", date: "", minNights: "" });
  const [banner, setBanner] = useState(null);
  const [busyId, setBusyId] = useState(null);
  // panel below the table: { type: "date" | "history" | "room", booking }
  const [panel, setPanel] = useState(null);
  const [newCheckInDate, setNewCheckInDate] = useState("");
  const [history, setHistory] = useState([]);
  const [targetRoomId, setTargetRoomId] = useState("");
  const [reportDate, setReportDate] = useState("");
  const [report, setReport] = useState(null);
  const [reportLoading, setReportLoading] = useState(false);

  // only same-type rooms other than the current one (backend still validates)
  const roomChoices = (booking) =>
    rooms.filter((room) => room.roomType === booking.room?.roomType && room.id !== booking.room?.id);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, bookingsData] = await Promise.all([fetchHealth(), fetchBookings(nextFilters)]);
      setToday(healthData.today);
      setBookings(bookingsData.bookings);
    } catch (err) {
      setBanner({ type: "err", text: `Không thể tải danh sách: ${err.message}` });
    }
  }

  useEffect(() => {
    refreshList();
    fetchRooms()
      .then((data) => setRooms(data.rooms))
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createBooking({ ...form, roomId: Number(form.roomId) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.booking.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleCheckIn(booking) {
    setBusyId(booking.id);
    try {
      await checkInBooking(booking.id);
      setBanner({ type: "ok", text: `Đã nhận phòng đơn #${booking.id}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: `Nhận phòng thất bại: ${err.message}` });
    } finally {
      setBusyId(null);
    }
  }

  function openChangeDate(booking) {
    setNewCheckInDate(booking.checkInDate);
    setPanel({ type: "date", booking });
  }

  async function openHistory(booking) {
    setBusyId(booking.id);
    try {
      const data = await fetchDateChanges(booking.id);
      setHistory(data.history);
      setPanel({ type: "history", booking });
    } catch (err) {
      setBanner({ type: "err", text: `Không thể xem lịch sử: ${err.message}` });
    } finally {
      setBusyId(null);
    }
  }

  async function handleChangeDate(event) {
    event.preventDefault();
    const booking = panel.booking;
    setBusyId(booking.id);
    try {
      const data = await changeBookingDate(booking.id, newCheckInDate);
      setBanner({ type: "ok", text: `Đã đổi ngày đơn #${booking.id}. Phí đổi: ${money(data.fee)}` });
      setHistory(data.history);
      setPanel({ type: "history", booking: data.booking });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: `Đổi ngày thất bại: ${err.message}` });
    } finally {
      setBusyId(null);
    }
  }

  async function handleCancel(booking) {
    if (!window.confirm(`Huỷ đơn #${booking.id} của khách ${booking.guestName}?`)) return;
    setBusyId(booking.id);
    try {
      const data = await cancelBooking(booking.id);
      setBanner({
        type: "ok",
        text: `Đã huỷ đơn #${booking.id}. Tiền phạt: ${money(data.booking.cancelFee)}, tiền hoàn: ${money(data.booking.refundAmount)}`,
      });
      if (panel?.booking.id === booking.id) setPanel(null);
      await refreshList();
      if (report) await loadReport(report.date);
    } catch (err) {
      setBanner({ type: "err", text: `Huỷ đơn thất bại: ${err.message}` });
    } finally {
      setBusyId(null);
    }
  }

  function openChangeRoom(booking) {
    const choices = roomChoices(booking);
    setTargetRoomId(choices.length > 0 ? String(choices[0].id) : "");
    setPanel({ type: "room", booking });
  }

  async function handleChangeRoom(event) {
    event.preventDefault();
    const booking = panel.booking;
    setBusyId(booking.id);
    try {
      const data = await changeBookingRoom(booking.id, Number(targetRoomId));
      setBanner({ type: "ok", text: `Đã chuyển đơn #${booking.id} sang ${data.booking.room?.name}` });
      setPanel(null);
      await refreshList();
      if (report) await loadReport(report.date);
    } catch (err) {
      setBanner({ type: "err", text: `Đổi phòng thất bại: ${err.message}` });
    } finally {
      setBusyId(null);
    }
  }

  async function loadReport(date) {
    setReportLoading(true);
    try {
      setReport(await fetchDailyReport(date));
    } catch (err) {
      setReport(null);
      setBanner({ type: "err", text: `Không thể lấy báo cáo: ${err.message}` });
    } finally {
      setReportLoading(false);
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  return (
    <div>
      <h1>HomeNest</h1>
      <div className="meta">Quản lý đặt phòng homestay · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn đặt phòng</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.roomId} onChange={(e) => setForm({ ...form, roomId: e.target.value })}>
            {rooms.map((room) => (
              <option key={room.id} value={room.id}>
                {room.name} - {ROOM_TYPE_LABELS[room.roomType]} ({money(room.nightlyRate)}/đêm)
              </option>
            ))}
          </select>
          <input
            placeholder="Tên khách"
            value={form.guestName}
            onChange={(e) => setForm({ ...form, guestName: e.target.value })}
          />
          <span />
          <label>
            Nhận phòng <input type="date" value={form.checkInDate} onChange={(e) => setForm({ ...form, checkInDate: e.target.value })} />
          </label>
          <label>
            Trả phòng <input type="date" value={form.checkOutDate} onChange={(e) => setForm({ ...form, checkOutDate: e.target.value })} />
          </label>
          <button type="submit">Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <label>
            Có khách ở đêm <input type="date" value={filters.date} onChange={(e) => changeFilter("date", e.target.value)} />
          </label>
          <label>
            Số đêm tối thiểu{" "}
            <input
              type="number"
              min="1"
              step="1"
              value={filters.minNights}
              onChange={(e) => changeFilter("minNights", e.target.value)}
            />
          </label>
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Phòng</th><th>Khách</th><th>Nhận → Trả</th><th>Tiền phòng</th><th>Phí đổi</th><th>Tiền phạt</th><th>Tiền hoàn</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {bookings.map((booking) => (
              <tr key={booking.id}>
                <td>{booking.id}</td>
                <td>{booking.room?.name}</td>
                <td>{booking.guestName}</td>
                <td>{booking.checkInDate} → {booking.checkOutDate}</td>
                <td>{money(booking.roomCharge)}</td>
                <td>{money(booking.changeFee)}</td>
                <td>{booking.status === "CANCELLED" ? money(booking.cancelFee) : "—"}</td>
                <td>{booking.status === "CANCELLED" ? money(booking.refundAmount) : "—"}</td>
                <td>{STATUS_LABELS[booking.status] || booking.status}</td>
                <td>
                  {booking.status === "BOOKED" && (
                    <>
                      <button type="button" disabled={busyId === booking.id} onClick={() => handleCheckIn(booking)}>
                        {busyId === booking.id ? "Đang xử lý..." : "Nhận phòng"}
                      </button>
                      <button type="button" className="secondary" disabled={busyId === booking.id} onClick={() => openChangeDate(booking)}>
                        Đổi ngày
                      </button>
                      <button type="button" className="secondary" disabled={busyId === booking.id} onClick={() => openChangeRoom(booking)}>
                        Đổi phòng
                      </button>
                      <button type="button" className="secondary" disabled={busyId === booking.id} onClick={() => handleCancel(booking)}>
                        Huỷ
                      </button>
                    </>
                  )}
                  <button type="button" className="secondary" disabled={busyId === booking.id} onClick={() => openHistory(booking)}>
                    Lịch sử
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {panel?.type === "date" && (
        <div className="card">
          <h3>Đổi ngày nhận phòng – đơn #{panel.booking.id} ({panel.booking.room?.name})</h3>
          <p>
            Hiện tại: {panel.booking.checkInDate} → {panel.booking.checkOutDate} · Đã đổi {panel.booking.changeCount} lần
          </p>
          <form onSubmit={handleChangeDate}>
            <label>
              Ngày nhận phòng mới{" "}
              <input type="date" value={newCheckInDate} onChange={(e) => setNewCheckInDate(e.target.value)} />
            </label>{" "}
            <button type="submit" disabled={busyId === panel.booking.id}>
              {busyId === panel.booking.id ? "Đang xử lý..." : "Xác nhận"}
            </button>{" "}
            <button type="button" className="secondary" onClick={() => setPanel(null)}>
              Đóng
            </button>
          </form>
        </div>
      )}

      {panel?.type === "room" && (
        <div className="card">
          <h3>Đổi phòng cùng hạng – đơn #{panel.booking.id}</h3>
          <p>
            Phòng hiện tại: {panel.booking.room?.name} ({ROOM_TYPE_LABELS[panel.booking.room?.roomType]}) ·{" "}
            {panel.booking.checkInDate} → {panel.booking.checkOutDate}. Giá đêm và tiền phòng giữ nguyên.
          </p>
          {roomChoices(panel.booking).length === 0 ? (
            <p>Không có phòng khác cùng hạng.</p>
          ) : (
            <form onSubmit={handleChangeRoom}>
              <label>
                Phòng mới{" "}
                <select value={targetRoomId} onChange={(e) => setTargetRoomId(e.target.value)}>
                  {roomChoices(panel.booking).map((room) => (
                    <option key={room.id} value={room.id}>
                      {room.name} ({money(room.nightlyRate)}/đêm)
                    </option>
                  ))}
                </select>
              </label>{" "}
              <button type="submit" disabled={busyId === panel.booking.id}>
                {busyId === panel.booking.id ? "Đang xử lý..." : "Xác nhận"}
              </button>{" "}
              <button type="button" className="secondary" onClick={() => setPanel(null)}>
                Đóng
              </button>
            </form>
          )}
        </div>
      )}

      {panel?.type === "history" && (
        <div className="card">
          <h3>Lịch sử đổi ngày – đơn #{panel.booking.id}</h3>
          {history.length === 0 ? (
            <p>Chưa có lần đổi ngày nào</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Lần</th><th>Ngày cũ</th><th>Ngày mới</th><th>Báo trước (ngày)</th><th>Phí</th><th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {history.map((item, index) => (
                  <tr key={item.id}>
                    <td>{index + 1}</td>
                    <td>{item.oldCheckInDate}</td>
                    <td>{item.newCheckInDate}</td>
                    <td>{item.noticeDays}</td>
                    <td>{money(item.fee)}</td>
                    <td>{item.changedDate}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <button type="button" className="secondary" onClick={() => setPanel(null)}>
            Đóng
          </button>
        </div>
      )}

      <div className="card">
        <h3>Báo cáo theo ngày</h3>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            loadReport(reportDate);
          }}
        >
          <label>
            Ngày <input type="date" value={reportDate} onChange={(e) => setReportDate(e.target.value)} />
          </label>{" "}
          <button type="submit" disabled={reportLoading}>
            {reportLoading ? "Đang tải..." : "Xem báo cáo"}
          </button>
        </form>
        {report && (
          <table>
            <tbody>
              <tr><th>Ngày</th><td>{report.date}</td></tr>
              <tr><th>Số phòng có khách</th><td>{report.occupiedRooms} / {report.totalRooms}</td></tr>
              <tr><th>Công suất</th><td>{report.occupancyRate}%</td></tr>
              <tr><th>Doanh thu phòng</th><td>{money(report.roomRevenue)}</td></tr>
              <tr><th>Tiền phạt huỷ</th><td>{money(report.cancellationFees)}</td></tr>
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

# Specification – HomeNest Booking (AIDD Hackathon 01 – Đề 10)

- **Phiên bản:** 1.0 (bản nháp chờ người dùng review)
- **Ngày lập:** 2026-12-18
- **Phạm vi:** yêu cầu nghiệp vụ 4.1, 4.2, 4.3 (Backend Spring Boot, MySQL, React)
- **Nguồn:** `homenest-booking/AGENTS.md` (quy ước gắn trực tiếp với ứng dụng); yêu cầu Chặng 4 do người dùng cung cấp; mã nguồn hiện tại (`backend/`, `frontend/`, `database/init.sql`); Bản ghi quyết định nghiệp vụ đổi phòng QĐ1–QĐ7 (Brainstorm, đã được người dùng xác nhận).
- **Lưu ý nguồn:** file đề thi gốc (mục 2, 3, 4.5 và thang điểm) **không có** trong repository. Specification bám theo yêu cầu người dùng đã liệt kê cho 4.1–4.3 và `AGENTS.md`. Xem mục 13 (rủi ro R-01).

---

## 1. Mục tiêu và bối cảnh

HomeNest Booking là ứng dụng nội bộ cho lễ tân homestay quản lý 8 phòng (2 hạng `STANDARD`, `DELUXE`) và các đơn đặt phòng. Starter Kit đã có:

| Thành phần | Đã có |
|---|---|
| API | `GET /api/health`, `GET /api/rooms`, `GET /api/bookings?status&date`, `POST /api/bookings` |
| Model | `Room` (id, name, roomType, nightlyRate), `Booking` (room, guestName, checkInDate, checkOutDate, nightlyRate, roomCharge, status, changeCount, changeFee, cancelFee, refundAmount, cancelledDate) |
| Trạng thái | `BOOKED`, `CHECKED_IN`, `CHECKED_OUT`, `CANCELLED` |
| Lỗi | `ApiException` + `GlobalExceptionHandler` trả `{"error":"..."}`; xử lý JSON hỏng trả 400 `Invalid JSON payload` |
| Frontend | Form tạo đơn, bộ lọc trạng thái + ngày, bảng danh sách đơn, banner thông báo |

Mục tiêu: bổ sung lọc theo số đêm, nhận phòng, đổi ngày nhận phòng có phí và lịch sử, hủy đơn có phí phạt, đổi phòng cùng hạng và báo cáo theo ngày; đồng thời sửa sai lệch của bộ lọc ngày hiện tại.

### 1.1. Sai lệch giữa code hiện tại và yêu cầu (Specification ghi theo yêu cầu, không hợp thức hóa lỗi)

| ID | Code hiện tại | Yêu cầu đúng |
|---|---|---|
| GAP-01 | `listBookings` lọc ngày bằng `checkInDate.isBefore(D) && checkOutDate.isAfter(D)` → **bỏ sót đơn nhận phòng đúng ngày D** | `checkInDate <= D < checkOutDate` |
| GAP-02 | Path id không phải số (VD `/api/bookings/abc/...`) sẽ rơi vào lỗi mặc định của Spring, không đúng dạng `{"error":"..."}` | Mọi lỗi API trả `{"error":"..."}` (400) |
| GAP-03 | Không có `src/test` trong Backend | Logic mới cần unit test (mục 10.1) |

---

## 2. Phạm vi và ngoài phạm vi

### 2.1. Trong phạm vi

- **4.1:** Sửa lọc ngày; bổ sung `minNights`; kết hợp AND; API nhận phòng; Frontend ô số đêm tối thiểu và nút Nhận phòng.
- **4.2:** API đổi ngày nhận phòng có phí; bảng lịch sử đổi ngày trong MySQL; API xem lịch sử; Frontend nút Đổi ngày và xem lịch sử.
- **4.3:** API hủy đơn có phí phạt và tiền hoàn; API đổi phòng cùng hạng theo QĐ1–QĐ7; API báo cáo theo ngày; Frontend tương ứng.
- Giữ nguyên hành vi đúng của các API hiện có (mục 9.9).

### 2.2. Ngoài phạm vi

- Trả phòng (`CHECKED_IN → CHECKED_OUT`): yêu cầu không đề cập.
- Đổi phòng cho đơn `CHECKED_IN`, khách đến trễ (`checkInDate < TODAY`), đổi sang khác hạng, hoán đổi phòng giữa hai đơn, gợi ý phòng trống từ Backend (QĐ2, QĐ5).
- Lưu lịch sử đổi phòng (QĐ7).
- Thu thêm / hoàn chênh lệch giá khi đổi phòng (QĐ3); phí đổi phòng (QĐ4).
- Đăng nhập, phân quyền, đa người dùng đồng thời ở mức khóa phân tán.
- Thay đổi `HOMENEST_TODAY`, port 8080/5173, thêm dependency mới.

---

## 3. Actors và user stories

**Actor duy nhất:** Lễ tân (sử dụng giao diện nội bộ). Hệ thống: Backend (nguồn dữ liệu chính thức), MySQL.

| ID | User story |
|---|---|
| US-01 | Là lễ tân, tôi muốn lọc các đơn có khách ở đêm D để biết phòng nào đang có khách. |
| US-02 | Là lễ tân, tôi muốn lọc đơn có số đêm tối thiểu, kết hợp với trạng thái và ngày. |
| US-03 | Là lễ tân, tôi muốn nhận phòng cho khách đến đúng hạn hoặc đến trễ nhưng chưa quá ngày trả phòng. |
| US-04 | Là lễ tân, tôi muốn đổi ngày nhận phòng cho khách (giữ số đêm), biết ngay phí phải thu. |
| US-05 | Là lễ tân, tôi muốn xem lại lịch sử đổi ngày của một đơn, kể cả sau khi tải lại trang. |
| US-06 | Là lễ tân, tôi muốn hủy đơn và biết tiền phạt, tiền hoàn cho khách. |
| US-07 | Là lễ tân, tôi muốn chuyển đơn sang phòng khác cùng hạng mà không thay đổi tiền của khách. |
| US-08 | Là lễ tân/quản lý, tôi muốn xem báo cáo một ngày: số phòng có khách, công suất, doanh thu phòng, tiền phạt hủy. |

---

## 4. Business rules nền

| ID | Quy tắc |
|---|---|
| BR-01 | `TODAY` lấy từ cấu hình `homenest.today` (biến `HOMENEST_TODAY`, hiện là `2026-12-18`) qua `BookingService.getToday()`. Không dùng `LocalDate.now()`. |
| BR-02 | Khoảng lưu trú nửa mở `[checkInDate, checkOutDate)`. `nights = DAYS.between(checkInDate, checkOutDate)`. |
| BR-03 | Đơn có khách đêm D ⇔ `checkInDate <= D < checkOutDate`. |
| BR-04 | Hai khoảng trùng ⇔ có ít nhất một đêm chung (`staysOverlap` hiện có). Trả phòng ngày X và nhận phòng ngày X không trùng. |
| BR-05 | Chỉ đơn `BOOKED` và `CHECKED_IN` giữ phòng khi kiểm tra trùng lịch. |
| BR-06 | Ngày API dạng `YYYY-MM-DD`, phải là ngày lịch có thật (dùng `parseStrictDate` hiện có). |
| BR-07 | Tiền là số nguyên VND (`int` trong DB), phép tính trung gian dùng `long`; không dùng `float/double`. |
| BR-08 | Làm tròn phần trăm tiền: **làm tròn đến đồng, nửa lên (half-up)**: `round(x × p / 100)` = `(x × p + 50) / 100` với `x ≥ 0` (số nguyên, `long`). |
| BR-09 | `notice` (số ngày báo trước) = `DAYS.between(TODAY, checkInDate hiện tại của đơn)`. |
| BR-10 | Lỗi trả JSON `{"error":"..."}`: 400 dữ liệu sai/thiếu; 404 không tìm thấy; 409 trạng thái hoặc quy tắc nghiệp vụ không cho phép. Không trả lỗi nghiệp vụ bằng 200, không trả stack trace. |
| BR-11 | `nightlyRate` của đơn là giá tại thời điểm đặt; `roomCharge = nights × nightlyRate`; khách trả trước toàn bộ `roomCharge`. |
| BR-12 | Phí đổi ngày đã thu (`changeFee`) không được hoàn khi hủy. |
| BR-13 | Mọi thao tác ghi (nhận phòng, đổi ngày, hủy, đổi phòng) chạy trong một transaction (`@Transactional`); thất bại thì không ghi gì. |
| BR-14 | Kiểm tra nghiệp vụ luôn thực hiện ở Backend, kể cả khi Frontend đã ẩn/khóa nút. |
| BR-15 | Không hardcode ID, tên/số phòng, giá, ngày hoặc tên khách của dữ liệu mẫu trong implementation. ID mẫu chỉ xuất hiện trong test scenario. |

---

## 5. Specification nghiệp vụ

### 5.1. Mục 4.1 – Lọc đơn và nhận phòng

#### 5.1.1. Lọc danh sách đơn

- Tham số tùy chọn: `status`, `date`, `minNights`. Các tham số được truyền kết hợp theo **AND**.
- `status`: giữ hành vi hiện tại (rỗng = không lọc; giá trị không thuộc enum → 400).
- `date`: giữ hành vi hiện tại (rỗng = không lọc; sai định dạng/ngày không có thật → 400). **Sửa điều kiện** thành BR-03 (GAP-01). Không giới hạn trạng thái khi chỉ lọc theo ngày (đơn `CANCELLED`/`CHECKED_OUT` thỏa khoảng ngày vẫn được trả nếu không lọc `status`).
- `minNights`:
  - Không truyền tham số → không lọc.
  - Đã truyền thì phải là chuỗi chỉ gồm chữ số thập phân (`^[0-9]+$`), giá trị trong `[1, 2147483647]`; nếu không → 400. Do đó các giá trị `0`, `-1`, `1.5`, `abc`, `+3`, chuỗi rỗng (`minNights=`), số vượt `int` đều trả 400.
  - Lọc các đơn có `nights >= minNights`.
- Thứ tự kiểm tra lỗi: `status` → `date` → `minNights`. Kết quả sắp theo `id` tăng dần (giữ hiện tại).

#### 5.1.2. Nhận phòng

- Chỉ đơn `BOOKED` được nhận phòng.
- Chỉ khi `checkInDate <= TODAY < checkOutDate`. Khách đến trễ (`checkInDate < TODAY`) vẫn được nhận nếu `TODAY < checkOutDate`.
- Thành công: `status = CHECKED_IN`; các trường khác không đổi.
- Thứ tự kiểm tra:

| # | Kiểm tra | HTTP | `error` (gợi ý) |
|---|---|---|---|
| 1 | Path `id` không phải số nguyên hợp lệ | 400 | `Invalid booking id` |
| 2 | Không tìm thấy đơn | 404 | `Booking not found` |
| 3 | `status != BOOKED` | 409 | `Only BOOKED bookings can be checked in` |
| 4 | `TODAY < checkInDate` | 409 | `Check-in date has not arrived yet` |
| 5 | `TODAY >= checkOutDate` | 409 | `Check-out date has passed` |
| ✓ | Thành công | 200 | — |

### 5.2. Mục 4.2 – Đổi ngày nhận phòng và lịch sử

- Điều kiện: đơn `BOOKED`; `checkInDate >= TODAY`; `changeCount < 2`.
- `newCheckInDate`: bắt buộc, dạng `YYYY-MM-DD`, ngày có thật, `>= TODAY`, khác `checkInDate` hiện tại.
- Giữ nguyên số đêm: `newCheckOutDate = newCheckInDate + nights`. `nightlyRate`, `roomCharge`, phòng không đổi.
- Không được trùng với đơn `BOOKED`/`CHECKED_IN` **khác** của cùng phòng (loại trừ chính đơn đang đổi).
- Phí lần đổi, tính theo `notice` của **ngày nhận phòng hiện tại trước khi đổi** (BR-09):

| `notice` | Tỷ lệ | `fee` |
|---|---|---|
| `>= 7` | 0% | 0 |
| `3 – 6` | 10% | `round(roomCharge × 10 / 100)` (BR-08) |
| `0 – 2` | 25% | `round(roomCharge × 25 / 100)` (BR-08) |

- Thành công (một transaction): cập nhật `checkInDate`, `checkOutDate`; `changeCount += 1`; `changeFee += fee`; thêm **một** bản ghi lịch sử.
- Thứ tự kiểm tra:

| # | Kiểm tra | HTTP | `error` (gợi ý) |
|---|---|---|---|
| 1 | Path `id` không hợp lệ | 400 | `Invalid booking id` |
| 2 | Body JSON hỏng | 400 | `Invalid JSON payload` (handler hiện có) |
| 3 | Thiếu/`null` `newCheckInDate`, sai định dạng, ngày không có thật | 400 | `newCheckInDate must be a valid YYYY-MM-DD date` / `newCheckInDate is not a valid calendar date` |
| 4 | `newCheckInDate < TODAY` | 400 | `newCheckInDate cannot be in the past` |
| 5 | Không tìm thấy đơn | 404 | `Booking not found` |
| 6 | `status != BOOKED` | 409 | `Only BOOKED bookings can change date` |
| 7 | `checkInDate < TODAY` | 409 | `Check-in date has passed` |
| 8 | `changeCount >= 2` | 409 | `Booking date can be changed at most 2 times` |
| 9 | `newCheckInDate == checkInDate` | 400 | `newCheckInDate must be different from current check-in date` |
| 10 | Trùng lịch cùng phòng | 409 | `Room is already booked for the new nights` |
| ✓ | Thành công | 200 | — |

> Lý do xếp #3–#4 trước #5: kiểm tra đầu vào không phụ thuộc dữ liệu trước (cùng cách QĐ6 và `createBooking` coi ngày quá khứ là 400). #9 cần đọc đơn nên đứng sau các kiểm tra trạng thái.

- **Lịch sử:** mỗi lần đổi thành công lưu: ngày nhận phòng cũ, ngày nhận phòng mới, số ngày báo trước, phí, ngày thực hiện (`= TODAY`). Đọc lại được sau khi tải lại trang và khởi động lại Backend. Lần đổi thất bại không ghi lịch sử.

### 5.3. Mục 4.3 – Hủy đơn

- Chỉ đơn `BOOKED`; `checkInDate >= TODAY` (hủy đúng ngày nhận phòng được phép).
- `penaltyNights` theo `notice` (BR-09): `>= 7` → 0; `3 – 6` → 1; `0 – 2` → 2. Sau đó `penaltyNights = min(penaltyNights, nights)`.
- `cancelFee = penaltyNights × nightlyRate`; `refundAmount = roomCharge − cancelFee`. `changeFee` giữ nguyên, không cộng vào tiền hoàn.
- Thành công: `status = CANCELLED`, `cancelFee`, `refundAmount`, `cancelledDate = TODAY`.
- Sau khi `CANCELLED`: nhận phòng, đổi ngày, đổi phòng, hủy lại → 409 (do kiểm tra trạng thái). Đơn hủy không còn giữ phòng (BR-05).
- Thứ tự kiểm tra:

| # | Kiểm tra | HTTP | `error` (gợi ý) |
|---|---|---|---|
| 1 | Path `id` không hợp lệ | 400 | `Invalid booking id` |
| 2 | Không tìm thấy đơn | 404 | `Booking not found` |
| 3 | `status != BOOKED` | 409 | `Only BOOKED bookings can be cancelled` |
| 4 | `checkInDate < TODAY` | 409 | `Check-in date has passed` |
| ✓ | Thành công | 200 | — |

### 5.4. Mục 4.3 – Đổi phòng cùng hạng (QĐ1–QĐ7, giữ nguyên)

| QĐ | Quy tắc |
|---|---|
| QĐ1 | Cho phép đổi phòng, **chỉ sang phòng cùng `roomType`**, qua API riêng. |
| QĐ2 | Chỉ đơn `BOOKED` có `checkInDate >= TODAY`. Khách đến trễ và `CHECKED_IN` ngoài phạm vi. |
| QĐ3 | Chỉ cập nhật `room_id`. Giữ nguyên `nightlyRate`, `roomCharge`; không thu thêm, không hoàn. |
| QĐ4 | Không tính vào giới hạn đổi ngày, không thu phí, không giới hạn số lần đổi phòng. `changeCount`, `changeFee` giữ nguyên. Ngày ở giữ nguyên. |
| QĐ5 | Phòng đích phải tồn tại, cùng hạng, khác phòng hiện tại, không có đơn `BOOKED`/`CHECKED_IN` nào chung đêm trong `[checkInDate, checkOutDate)` của đơn (dùng lại `hasConflict`). Trùng → từ chối toàn bộ. Kiểm tra và cập nhật trong một transaction. |
| QĐ6 | Thứ tự lỗi và mã HTTP như bảng dưới. |
| QĐ7 | Không lưu lịch sử đổi phòng; không thêm bảng. |

**Kiểu `targetRoomId` (đã chốt sau Brainstorm):** bắt buộc là **JSON integer token** biểu diễn được bằng `Long`. Backend phải kiểm tra kiểu token, **không** dựa vào cơ chế tự chuyển đổi của Jackson (mặc định Jackson đổi `"3"` → 3 và có thể cắt `3.5` → 3).

| Giá trị `targetRoomId` | Kết quả |
|---|---|
| `3` | hợp lệ, xử lý tiếp |
| `"3"` | 400 |
| `3.5` | 400 |
| `3.0` | 400 (token số thực, suy ra từ quy tắc "integer token") |
| `"abc"` | 400 |
| `null` hoặc thiếu | 400 |
| số nguyên vượt phạm vi `Long` | 400 (suy ra) |
| `0`, `-1` | kiểu hợp lệ → đi tiếp, không có phòng → 404 ở bước #5 (suy ra từ thứ tự QĐ6) |

**Thứ tự kiểm tra (QĐ6):**

| # | Kiểm tra | HTTP | `error` (gợi ý) |
|---|---|---|---|
| 0 | Path `id` không hợp lệ | 400 | `Invalid booking id` (GAP-02) |
| 1 | Body JSON sai cú pháp | 400 | `Invalid JSON payload` |
| 1 | Thiếu / `null` / không phải JSON integer token | 400 | `targetRoomId is required` / `targetRoomId must be an integer` |
| 2 | Không tìm thấy đơn | 404 | `Booking not found` |
| 3 | `status != BOOKED` | 409 | `Only BOOKED bookings can change room` |
| 4 | `checkInDate < TODAY` | 409 | `Check-in date has passed` |
| 5 | Không tìm thấy phòng đích | 404 | `Room not found` |
| 6 | Phòng đích = phòng hiện tại | 409 | `Target room must be different from current room` |
| 7 | Khác `roomType` | 409 | `Target room must be the same room type` |
| 8 | Phòng đích trùng lịch | 409 | `Target room is already booked for these nights` |
| ✓ | Thành công | 200 | — |

### 5.5. Mục 4.3 – Báo cáo theo ngày

- Tham số `date` bắt buộc; thiếu, rỗng, sai định dạng, ngày không có thật → 400.
- `occupiedBookings(D)` = các đơn **không `CANCELLED`** có `checkInDate <= D < checkOutDate` (gồm `BOOKED`, `CHECKED_IN`, `CHECKED_OUT`).
- `occupiedRooms` = số `room_id` **DISTINCT** trong `occupiedBookings(D)`.
- `totalRooms` = tổng số phòng trong bảng `rooms`.
- `occupancyRate` (số nguyên %) = `round(occupiedRooms × 100 / totalRooms)`, `.5` làm tròn lên: `(occupiedRooms × 200 + totalRooms) / (2 × totalRooms)` (số nguyên). Nếu `totalRooms = 0` → 0 (giả định A-05).
- `roomRevenue` = tổng `nightlyRate` của các đơn trong `occupiedBookings(D)`.
- `cancellationFees` = tổng `cancelFee` của các đơn `CANCELLED` có `cancelledDate = D`.
- Chỉ đọc, không ghi DB.

---

## 6. API Contract

Quy ước chung: tiền tố `/api`; request/response JSON UTF-8; ngày là chuỗi `YYYY-MM-DD`; tiền là số nguyên. Đối tượng `Booking` trả về giữ đúng dạng hiện có:

```json
{
  "id": 1,
  "room": { "id": 1, "name": "Room 101", "roomType": "STANDARD", "nightlyRate": 400000 },
  "guestName": "Nguyen Minh Anh",
  "checkInDate": "2026-12-18",
  "checkOutDate": "2026-12-20",
  "nightlyRate": 400000,
  "roomCharge": 800000,
  "status": "BOOKED",
  "changeCount": 0,
  "changeFee": 0,
  "cancelFee": 0,
  "refundAmount": 0,
  "cancelledDate": null
}
```

**Lý do thiết kế REST:** các thao tác chuyển trạng thái/nghiệp vụ là *command* có kiểm tra và tác dụng phụ (phí, lịch sử), nên dùng `POST` trên sub-resource hành động của đơn (`/api/bookings/{id}/<action>`) thay vì `PATCH`/`PUT` trường thô; nhất quán với `POST /api/bookings` hiện có và CORS đã cho phép `POST`. Lịch sử là tài nguyên con chỉ đọc (`GET /api/bookings/{id}/date-changes`). Báo cáo là tài nguyên riêng (`/api/reports/daily`). Không cần endpoint `PUT/DELETE`.

### 6.1. `GET /api/bookings` (sửa)

| Query | Kiểu | Bắt buộc | Validation |
|---|---|---|---|
| `status` | string enum | Không | rỗng = bỏ qua; không thuộc enum → 400 `Invalid status filter` |
| `date` | `YYYY-MM-DD` | Không | rỗng = bỏ qua; sai → 400 |
| `minNights` | số nguyên | Không | xem 5.1.1; sai → 400 `minNights must be an integer >= 1` |

- **200:** `{"bookings":[Booking, ...]}` (theo `id` tăng dần).
- **400:** `{"error":"..."}`.
- **DB:** chỉ đọc.

### 6.2. `POST /api/bookings/{id}/check-in` (mới)

- Path: `id` số nguyên. Body: không có (bỏ qua nếu gửi).
- **200:** `{"booking": Booking}` (status `CHECKED_IN`).
- **400 / 404 / 409:** theo bảng 5.1.2.
- **DB:** `bookings.status` = `CHECKED_IN` cho đúng một đơn.

### 6.3. `POST /api/bookings/{id}/change-date` (mới)

- Body:

```json
{ "newCheckInDate": "2026-12-30" }
```

| Trường | Kiểu | Bắt buộc | Validation |
|---|---|---|---|
| `newCheckInDate` | string `YYYY-MM-DD` | Có | 5.2 (#3, #4, #9) |

- **200:**

```json
{
  "booking": { "...": "Booking sau khi đổi" },
  "fee": 0,
  "history": [
    {
      "id": 1,
      "bookingId": 5,
      "oldCheckInDate": "2026-12-27",
      "newCheckInDate": "2026-12-30",
      "noticeDays": 9,
      "fee": 0,
      "changedDate": "2026-12-18"
    }
  ]
}
```

`fee` = phí của lần đổi này. `history` = **toàn bộ** lịch sử của đơn, sắp theo `id` tăng dần (thứ tự thực hiện). Phần tử lịch sử không nhúng lại đối tượng `Booking` (tránh vòng lặp JSON).

- **400 / 404 / 409:** theo bảng 5.2.
- **DB:** cập nhật `bookings.check_in_date`, `check_out_date`, `change_count`, `change_fee`; chèn 1 dòng `booking_date_changes`. Lỗi → không thay đổi gì.

### 6.4. `GET /api/bookings/{id}/date-changes` (mới)

- **200:** `{"history":[...]}` (cùng dạng phần tử như 6.3; mảng rỗng nếu chưa đổi lần nào).
- **400:** id không hợp lệ. **404:** không tìm thấy đơn.
- **DB:** chỉ đọc.

### 6.5. `POST /api/bookings/{id}/cancel` (mới)

- Body: không có.
- **200:** `{"booking": Booking}` với `status = CANCELLED`, `cancelFee`, `refundAmount`, `cancelledDate = TODAY`.
- **400 / 404 / 409:** theo bảng 5.3.
- **DB:** cập nhật `status`, `cancel_fee`, `refund_amount`, `cancelled_date` của một đơn; `change_fee` không đổi.

### 6.6. `POST /api/bookings/{id}/change-room` (mới)

- Body:

```json
{ "targetRoomId": 3 }
```

| Trường | Kiểu | Bắt buộc | Validation |
|---|---|---|---|
| `targetRoomId` | JSON integer token (Long) | Có | 5.4 |

- **200:** `{"booking": Booking}` với `room` mới.
- **400 / 404 / 409:** theo bảng 5.4.
- **DB:** chỉ `bookings.room_id` của một đơn thay đổi. Không chèn bảng nào.

### 6.7. `GET /api/reports/daily?date=YYYY-MM-DD` (mới)

- **200:**

```json
{
  "date": "2026-12-18",
  "totalRooms": 8,
  "occupiedRooms": 3,
  "occupancyRate": 38,
  "roomRevenue": 2200000,
  "cancellationFees": 0
}
```

- **400:** `date` thiếu/rỗng/sai → `{"error":"date must be a valid YYYY-MM-DD date"}` (hoặc thông báo ngày không có thật).
- **DB:** chỉ đọc.

### 6.8. API hiện có giữ nguyên

`GET /api/health` → `{"ok":true,"today":"2026-12-18"}`; `GET /api/rooms` → `{"rooms":[...]}`; `POST /api/bookings` → 201 `{"booking":...}` với các validation hiện tại (400/404/409).

### 6.9. Xử lý lỗi chung

- Thêm xử lý trong `GlobalExceptionHandler` để path variable sai kiểu trả 400 `{"error":"..."}` (GAP-02).
- Không lộ stack trace, câu SQL hoặc thông tin kết nối.

---

## 7. Database Specification

### 7.1. Bảng và trường tái sử dụng

| Bảng | Trường dùng | Chức năng |
|---|---|---|
| `rooms` | `id`, `room_type`, `nightly_rate` | hạng phòng (QĐ1), tổng số phòng (báo cáo) |
| `bookings` | `status` | nhận phòng, hủy |
| `bookings` | `check_in_date`, `check_out_date` | đổi ngày |
| `bookings` | `change_count`, `change_fee` | đổi ngày |
| `bookings` | `cancel_fee`, `refund_amount`, `cancelled_date` | hủy, báo cáo |
| `bookings` | `room_id` (FK `fk_bookings_room`) | đổi phòng |

Không thêm/xóa cột ở `rooms`, `bookings`.

### 7.2. Bảng mới: lịch sử đổi ngày

```sql
CREATE TABLE booking_date_changes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL,
  old_check_in_date DATE NOT NULL,
  new_check_in_date DATE NOT NULL,
  notice_days INT NOT NULL,
  fee INT NOT NULL,
  changed_date DATE NOT NULL,
  CONSTRAINT fk_date_changes_booking FOREIGN KEY (booking_id) REFERENCES bookings(id)
);
```

- Quan hệ: `bookings 1 — N booking_date_changes`. Entity JPA `@ManyToOne` tới `Booking` (FK do khóa ngoại bảo đảm).
- Ràng buộc nghiệp vụ (bảo đảm ở Service): `fee >= 0`, `notice_days >= 0`, `new_check_in_date <> old_check_in_date`; số dòng mỗi đơn ≤ 2 do giới hạn đổi ngày.
- Thứ tự lịch sử: theo `id` tăng dần.
- **Không** tạo bảng lịch sử đổi phòng (QĐ7).

### 7.3. Tạo bảng và bảo đảm tồn tại sau khởi động lại

- **Quyết định D-01 (đã chốt): KHÔNG thêm `CREATE TABLE` vào `database/init.sql`; giữ `init.sql` nguyên trạng.** Lý do: `application.properties` đã có `spring.jpa.hibernate.ddl-auto=update`. Khi Backend khởi động với entity `BookingDateChange`, Hibernate tạo bảng `booking_date_changes` (kèm khóa ngoại tới `bookings`) nếu chưa tồn tại, **không xóa dữ liệu hiện có** của `rooms`, `bookings`. Không cần chạy lại `init.sql`.
- Dữ liệu lịch sử nằm trong MySQL nên còn sau khi tải lại trang hoặc khởi động lại Backend. Không lưu lịch sử trong React state, biến static hay bộ nhớ.
- `init.sql` có `DROP DATABASE`: nếu người dùng chủ động reset, bảng lịch sử bị xóa và được Hibernate tạo lại rỗng ở lần khởi động Backend tiếp theo (theo D-01).
- Ghi booking và chèn lịch sử trong cùng một transaction.

---

## 8. Frontend Specification

Giữ cấu trúc hiện tại: gọi API qua `src/api/bookingsApi.js`; state React trong `App.jsx`; banner `ok`/`err`; không thêm thư viện UI.

### 8.1. API module (`bookingsApi.js`)

Thêm: `fetchBookings({status, date, minNights})` (chỉ đặt `minNights` khi khác rỗng), `checkInBooking(id)`, `changeBookingDate(id, newCheckInDate)`, `fetchDateChanges(id)`, `cancelBooking(id)`, `changeBookingRoom(id, targetRoomId)`, `fetchDailyReport(date)`. Dùng `parseResponse` hiện có (ném lỗi với `data.error`).

### 8.2. Bộ lọc

- Thêm ô `<input type="number" min="1" step="1">` nhãn **"Số đêm tối thiểu"** vào `filter-row`.
- Đổi giá trị → gọi lại danh sách với cả 3 bộ lọc. Ô trống → không gửi `minNights`.
- Backend trả 400 → banner lỗi tiếng Việt, ví dụ `Không thể lọc danh sách: <error>`; không xóa danh sách đang hiển thị bằng dữ liệu giả.

### 8.3. Bảng đơn – cột "Thao tác"

Với mỗi đơn, hiển thị các nút (Frontend có thể ẩn nút theo trạng thái để tiện thao tác, nhưng Backend vẫn kiểm tra đầy đủ):

| Nút | Hiển thị khi | Hành vi |
|---|---|---|
| **Nhận phòng** | `status = BOOKED` | gọi check-in; thành công: `Đã nhận phòng đơn #<id>` |
| **Đổi ngày** | `status = BOOKED` | mở form: `<input type="date">` "Ngày nhận phòng mới" + nút "Xác nhận"; thành công: `Đã đổi ngày đơn #<id>. Phí đổi: <fee> VND` và hiển thị lịch sử trả về |
| **Lịch sử** | mọi đơn | gọi `GET date-changes`; hiển thị bảng: Ngày cũ, Ngày mới, Báo trước (ngày), Phí, Ngày thực hiện; rỗng → "Chưa có lần đổi ngày nào" |
| **Huỷ** | `status = BOOKED` | `window.confirm` trước khi gửi; thành công: `Đã huỷ đơn #<id>. Tiền phạt: <cancelFee> VND, tiền hoàn: <refundAmount> VND` |
| **Đổi phòng** | `status = BOOKED` | mở form: `<select>` liệt kê phòng **cùng `roomType`, khác phòng hiện tại** (lấy từ `rooms` đã tải), nút "Xác nhận"; thành công: `Đã chuyển đơn #<id> sang <room.name>` |

Bảng hiển thị thêm cột **Tiền phạt** và **Tiền hoàn** (hoặc hiển thị trong cột trạng thái cho đơn `CANCELLED`). Tiền định dạng bằng hàm `money` hiện có.

### 8.4. Báo cáo ngày

- Card mới **"Báo cáo theo ngày"**: `<input type="date">` + nút **"Xem báo cáo"**.
- Hiển thị: Số phòng có khách (`occupiedRooms / totalRooms`), Công suất (`occupancyRate`%), Doanh thu phòng, Tiền phạt huỷ.
- Lỗi 400 → banner `Không thể lấy báo cáo: <error>`.

### 8.5. Loading, success, error, làm mới

- Trong khi gửi request: nút liên quan bị vô hiệu hóa (`disabled`) hoặc hiển thị "Đang xử lý..." để tránh gửi trùng.
- Thành công thao tác ghi: banner `ok`, đóng form, **gọi lại danh sách đơn** (với bộ lọc hiện tại); nếu đang mở báo cáo/lịch sử của đơn đó thì làm mới.
- Lỗi: banner `err` dạng `<Hành động> thất bại: <error từ Backend>`; không cập nhật dữ liệu như thành công.
- Lịch sử luôn đọc từ Backend (không cache riêng), nên tải lại trang vẫn xem được.

---

## 9. Acceptance Criteria

Ký hiệu: **S0** = dữ liệu mẫu ban đầu của `init.sql`, `TODAY = 2026-12-18`. Mỗi AC độc lập, kiểm chứng bằng API (curl/Postman), unit test hoặc thao tác UI. Danh sách ID đơn trong AC là kết quả mong đợi **chính xác** (không thừa, không thiếu).

### 9.1. Lọc danh sách (4.1)

| ID | Tiêu chí |
|---|---|
| AC-F01 | S0, `GET /api/bookings?date=2026-12-18` → 200, đúng các đơn `[1, 3, 14]` (gồm đơn 1 nhận phòng đúng ngày D). |
| AC-F02 | S0, `date=2026-12-18` **không** chứa đơn 4 (trả phòng đúng 2026-12-18). |
| AC-F03 | S0, `date=2026-12-17` → đúng `[3, 4, 14]` (đơn 4, 14 nhận phòng ngày D được tính; đơn 10, 17, 19 trả phòng ngày D không được tính). |
| AC-F04 | S0, `minNights=3` → đúng `[3, 6, 12, 15, 16, 17, 19, 20]`. |
| AC-F05 | S0, `minNights=1` → đủ 21 đơn. |
| AC-F06 | S0, `status=BOOKED&minNights=3` → đúng `[6, 12, 20]`. |
| AC-F07 | S0, `status=BOOKED&date=2026-12-18&minNights=2` → đúng `[1, 14]`. |
| AC-F08 | S0, `date=2026-12-18&minNights=3` → đúng `[3]`. |
| AC-F09 | `minNights=0` → 400 `{"error":...}`. |
| AC-F10 | `minNights=-1` → 400. |
| AC-F11 | `minNights=1.5` → 400. |
| AC-F12 | `minNights=abc` → 400. |
| AC-F13 | `minNights=` (rỗng) → 400. |
| AC-F14 | `minNights=99999999999` → 400. |
| AC-F15 | `date=2026-02-30` → 400; `date=18-12-2026` → 400 (giữ hành vi). |
| AC-F16 | `status=UNKNOWN` → 400 (giữ hành vi). |
| AC-F17 | S0, không tham số → 21 đơn theo `id` tăng dần. |

### 9.2. Nhận phòng (4.1)

| ID | Tiêu chí |
|---|---|
| AC-CI01 | S0, `POST /api/bookings/1/check-in` → 200, `booking.status = CHECKED_IN`; DB đơn 1 `CHECKED_IN`. |
| AC-CI02 | S0, đơn 14 (đến trễ, 12-17 → 12-19) → 200, `CHECKED_IN`. |
| AC-CI03 | S0, đơn 2 (nhận phòng 12-19 > TODAY) → 409, đơn giữ `BOOKED`. |
| AC-CI04 | S0, đơn 3 (`CHECKED_IN`) → 409. |
| AC-CI05 | S0, đơn 11 (`CANCELLED`) → 409. |
| AC-CI06 | S0, đơn 10 (`CHECKED_OUT`) → 409. |
| AC-CI07 | `POST /api/bookings/9999/check-in` → 404 `{"error":"Booking not found"}`. |
| AC-CI08 | `POST /api/bookings/abc/check-in` → 400 dạng `{"error":...}`. |
| AC-CI09 | Unit test: đơn `BOOKED` có `checkOutDate <= TODAY` → 409 (không có trong S0). |
| AC-CI10 | Sau AC-CI01, `nightlyRate`, `roomCharge`, các trường phí của đơn 1 không đổi. |

### 9.3. Đổi ngày và lịch sử (4.2)

| ID | Tiêu chí |
|---|---|
| AC-CD01 | Báo trước ≥ 7: S0, đơn 5 → `2026-12-30` → 200, `fee = 0`; đơn: 12-30 → 2027-01-01, `changeCount = 1`, `changeFee = 0`, `roomCharge = 1.000.000`. |
| AC-CD02 | Báo trước 6 (3–6): S0, đơn 8 → `2026-12-27` → 200, `fee = 180.000` (10% × 1.800.000); 12-27 → 12-29; `changeFee = 180.000`. |
| AC-CD03 | Báo trước 4 (3–6): S0, đơn 6 → `2026-12-26` → 200, `fee = 165.000`; 12-26 → 12-29. |
| AC-CD04 | Báo trước 2 (0–2): S0, đơn 12 → `2026-12-23` → 200, `fee = 375.000` (25% × 1.500.000); 12-23 → 12-26. |
| AC-CD05 | Báo trước 0: S0, đơn 1 → `2026-12-20` → 200, `fee = 200.000`; 12-20 → 12-22. |
| AC-CD06 | Biên 7 ngày: đơn mới tạo với nhận phòng `TODAY + 7` → đổi ngày → `fee = 0`. |
| AC-CD07 | Biên 3 ngày: đơn mới tạo với nhận phòng `TODAY + 3` → đổi ngày → `fee = 10%`. |
| AC-CD08 | Loại trừ chính đơn: S0, đơn 2 (12-19 → 12-21) → `2026-12-20` (chồng khoảng cũ của chính nó) → 200, `fee = 225.000`; 12-20 → 12-22. |
| AC-CD09 | Trùng lịch: S0, đơn 7 → `2026-12-23` (12-23 → 12-25 trùng đơn 8 12-24 → 12-26) → 409; đơn 7 không đổi, không có dòng lịch sử mới. |
| AC-CD10 | Biên nửa mở: S0, đơn 7 → `2026-12-22` (12-22 → 12-24, đơn 8 nhận phòng 12-24) → 200, `fee = 450.000`. |
| AC-CD11 | Đơn hủy không chặn: S0, đơn 1 → `2026-12-22` (12-22 → 12-24; Room 101 có đơn 11 `CANCELLED` cùng khoảng) → 200, `fee = 200.000`. |
| AC-CD12 | S0, đơn 9 (`changeCount = 2`) → `2026-12-26` → 409; DB không đổi. |
| AC-CD13 | S0, đơn 8: đổi lần 1 → `2026-12-27` (`fee` 180.000), lần 2 → `2026-12-31` (`fee` 0, báo trước 9), lần 3 → `2027-01-05` → 409. Sau lần 2: `changeCount = 2`, `changeFee = 180.000`, `history` 2 phần tử đúng thứ tự. |
| AC-CD14 | `newCheckInDate = "2026/12/30"` → 400. |
| AC-CD15 | `newCheckInDate = "2026-02-30"` → 400. |
| AC-CD16 | Body `{}` hoặc `{"newCheckInDate": null}` → 400. |
| AC-CD17 | `newCheckInDate = "2026-12-17"` (< TODAY) → 400. |
| AC-CD18 | S0, đơn 5 → `"2026-12-27"` (trùng ngày hiện tại) → 400. |
| AC-CD19 | S0, đơn 14 (nhận phòng 12-17 đã qua) → `2026-12-28` → 409. |
| AC-CD20 | S0, đơn 3 (`CHECKED_IN`) → 409. |
| AC-CD21 | S0, đơn 11 (`CANCELLED`) → 409. |
| AC-CD22 | Đơn 9999 với ngày hợp lệ → 404. |
| AC-CD23 | Thứ tự: đơn 3 (`CHECKED_IN`) với `"2026-02-30"` → 400 (đầu vào kiểm tra trước). |
| AC-CD24 | S0, `GET /api/bookings/5/date-changes` → 200 `{"history":[]}`; `GET /api/bookings/9999/date-changes` → 404. |
| AC-CD25 | Sau AC-CD01, phần tử lịch sử có `oldCheckInDate = 2026-12-27`, `newCheckInDate = 2026-12-30`, `noticeDays = 9`, `fee = 0`, `changedDate = 2026-12-18`. |
| AC-CD26 | Sau AC-CD01, khởi động lại Backend → `GET /api/bookings/5/date-changes` vẫn trả đúng 1 phần tử. |
| AC-CD27 | Unit test làm tròn: `roomCharge = 1.234.565` → 10% = **123.457**, 25% = **308.641**. |
| AC-CD28 | Sau mọi lần đổi thành công: số đêm không đổi, `nightlyRate`, `roomCharge`, `room` không đổi. |

### 9.4. Hủy đơn (4.3)

| ID | Tiêu chí |
|---|---|
| AC-CX01 | Báo trước ≥ 7: S0, đơn 20 → 200, `cancelFee = 0`, `refundAmount = 2.400.000`, `status = CANCELLED`, `cancelledDate = 2026-12-18`. |
| AC-CX02 | Báo trước 3–6: S0, đơn 6 (báo trước 4) → `cancelFee = 550.000`, `refundAmount = 1.100.000`. |
| AC-CX03 | Báo trước 0–2 nhiều đêm: S0, đơn 12 (báo trước 2, 3 đêm) → `cancelFee = 1.000.000`, `refundAmount = 500.000`. |
| AC-CX04 | Đơn 1 đêm bị phạt tối đa 1 đêm: S0, đơn 13 (báo trước 1) → `cancelFee = 850.000`, `refundAmount = 0`. |
| AC-CX05 | Hủy đúng ngày nhận phòng: S0, đơn 1 → 200, `cancelFee = 800.000`, `refundAmount = 0`. |
| AC-CX06 | Không hoàn phí đổi ngày: S0, đơn 9 (`changeFee = 90.000`) → `cancelFee = 450.000`, `refundAmount = 450.000`, `changeFee` vẫn 90.000. |
| AC-CX07 | Biên 7 ngày: đơn mới tạo nhận phòng `TODAY + 7` → `cancelFee = 0`. |
| AC-CX08 | Biên 3 ngày: đơn mới tạo 2 đêm nhận phòng `TODAY + 3` → phạt 1 đêm. |
| AC-CX09 | Biên 2 ngày: S0, đơn 7 (báo trước 2, 2 đêm × 900.000) → `cancelFee = 1.800.000`, `refundAmount = 0`. |
| AC-CX10 | S0, đơn 14 (nhận phòng đã qua) → 409. |
| AC-CX11 | S0, đơn 3 (`CHECKED_IN`) → 409. |
| AC-CX12 | S0, đơn 11 (`CANCELLED`) → 409. |
| AC-CX13 | S0, đơn 10 (`CHECKED_OUT`) → 409. |
| AC-CX14 | Đơn 9999 → 404. |
| AC-CX15 | Sau khi hủy một đơn, nhận phòng đơn đó → 409. |
| AC-CX16 | Sau khi hủy một đơn, đổi ngày đơn đó → 409. |
| AC-CX17 | Sau khi hủy một đơn, đổi phòng đơn đó → 409. |
| AC-CX18 | Sau AC-CX02, tạo đơn mới Room 104 (id 4) `2026-12-22 → 2026-12-25` → 201 (đơn hủy không giữ phòng). |

### 9.5. Đổi phòng cùng hạng (4.3, QĐ1–QĐ7)

Các test case đã được xác nhận ở Brainstorm giữ nguyên; mã TC gốc ghi trong ngoặc.

| ID | Tiêu chí |
|---|---|
| AC-CR01 | (TC 1.1 / 5.5) S0, đơn 5 (STANDARD) → `targetRoomId: 5` (DELUXE) → 409 khác hạng; đơn không đổi. |
| AC-CR02 | (TC 2.1) S0, `POST /api/bookings/1/change-room` `{"targetRoomId": 3}` → 200; `room.id = 3`, `room.name = "Room 103"`; `checkInDate` 2026-12-18, `checkOutDate` 2026-12-20, `nightlyRate` 400.000, `roomCharge` 800.000, `status` `BOOKED`, `changeCount` 0, `changeFee` 0 không đổi. |
| AC-CR03 | (TC 2.2) S0, đơn 5 → `targetRoomId: 4` → 200, `room.id = 4`. |
| AC-CR04 | (TC 2.3) S0, đơn 3 (`CHECKED_IN`) → 409. |
| AC-CR05 | (TC 2.4) S0, đơn 14 (`BOOKED`, nhận phòng 12-17) → 409. |
| AC-CR06 | (TC 3.1) S0, đơn 5 → `targetRoomId: 1` (rẻ hơn) → 200, `nightlyRate = 500.000`, `roomCharge = 1.000.000`. |
| AC-CR07 | (TC 3.2) S0, đơn 5 → `targetRoomId: 4` (đắt hơn) → 200, `nightlyRate = 500.000`, `roomCharge = 1.000.000`. |
| AC-CR08 | (TC 4.1) S0, đơn 9 → `targetRoomId: 1` → 200, `changeCount = 2`, `changeFee = 90.000`. |
| AC-CR09 | (TC 4.2) Sau AC-CR08, đổi ngày đơn 9 → 409 (vẫn hết lượt đổi ngày). |
| AC-CR10 | (TC 5.1) S0, đơn 6 → `targetRoomId: 2` (trùng đơn 9) → 409; đơn 6 vẫn Room 104. |
| AC-CR11 | (TC 5.2) S0, đơn 12 → `targetRoomId: 1` (đơn 1 trả phòng 12-20) → 200. |
| AC-CR12 | (TC 5.3) S0, đơn 6 → `targetRoomId: 1` (đơn 11 `CANCELLED` không chặn) → 200. |
| AC-CR13 | (TC 5.4) S0, đơn 5 → `targetRoomId: 3` → 409 phải khác phòng hiện tại. |
| AC-CR14 | (TC 6.1) Body `{}` → 400 `{"error":...}`. |
| AC-CR15 | (TC 6.2) `{"targetRoomId": null}` → 400. |
| AC-CR16 | (TC 6.3) `{"targetRoomId":"abc"}` → 400 `{"error":...}`; đơn không đổi. |
| AC-CR17 | (TC 6.4) `{"targetRoomId":"3"}` → 400. |
| AC-CR18 | `{"targetRoomId": 3.5}` → 400. |
| AC-CR19 | (TC 6.5) Body JSON sai cú pháp `{"targetRoomId":` → 400 `Invalid JSON payload`. |
| AC-CR20 | (TC 6.6) Đơn 9999 với `{"targetRoomId": 1}` → 404 `Booking not found`. |
| AC-CR21 | (TC 6.7) Đơn 11 (`CANCELLED`) với `{"targetRoomId": 9999}` → 409 (trạng thái trước phòng đích). |
| AC-CR22 | (TC 6.8) Đơn 5 với `{"targetRoomId": 9999}` → 404 `Room not found`. |
| AC-CR23 | (TC 7.1) Sau AC-CR06, khởi động lại Backend → `GET /api/bookings` đơn 5 có `room.id = 1`. |
| AC-CR24 | Sau mọi lần đổi phòng thành công: DB không có bảng/dòng lịch sử đổi phòng; chỉ `room_id` thay đổi. |
| AC-CR25 | Đơn 5 với `{"targetRoomId": 3.0}` (JSON number dạng số thực) → 400 `{"error":...}`; đơn không đổi, không ghi dữ liệu. |
| AC-CR26 | Đơn 5 với `{"targetRoomId": 9223372036854775808}` (vượt `Long.MAX_VALUE`) → 400 `{"error":...}`; đơn không đổi, không ghi dữ liệu. |
| AC-CR27 | S0, đơn 5 với `{"targetRoomId": 0}` (integer hợp lệ, phòng không tồn tại) → 404 `Room not found`; đơn không đổi, không ghi dữ liệu. |
| AC-CR28 | S0, đơn 5 với `{"targetRoomId": -1}` (integer hợp lệ, phòng không tồn tại) → 404 `Room not found`; đơn không đổi, không ghi dữ liệu. |

### 9.6. Báo cáo ngày (4.3)

| ID | Tiêu chí |
|---|---|
| AC-RP01 | S0, `date=2026-12-18` → `totalRooms 8`, `occupiedRooms 3`, `occupancyRate 38`, `roomRevenue 2.200.000`, `cancellationFees 0`. |
| AC-RP02 | S0, `date=2026-12-16` → `occupiedRooms 3` (Room 101, 201, 204; gồm đơn `CHECKED_OUT` 10, 17; loại đơn hủy 19, loại đơn 18 trả phòng 12-16), `occupancyRate 38`, `roomRevenue 2.200.000`, `cancellationFees 400.000`. |
| AC-RP03 | S0, `date=2026-12-10` → `occupiedRooms 1`, `occupancyRate 13` (12,5 làm tròn lên), `roomRevenue 800.000`, `cancellationFees 850.000`. |
| AC-RP04 | S0, `date=2027-01-15` → `occupiedRooms 0`, `occupancyRate 0`, `roomRevenue 0`, `cancellationFees 0`. |
| AC-RP05 | Unit test: hai đơn không hủy cùng phòng cùng đêm D → `occupiedRooms` đếm 1 phòng. |
| AC-RP06 | Thiếu `date` → 400. |
| AC-RP07 | `date=` (rỗng) → 400. |
| AC-RP08 | `date=2026-13-01` → 400. |
| AC-RP09 | `date=18/12/2026` → 400. |
| AC-RP10 | Sau khi hủy đơn hôm nay (`cancelledDate = TODAY`), báo cáo `date=TODAY` cộng `cancelFee` của đơn đó vào `cancellationFees`. |

### 9.7. Database

| ID | Tiêu chí |
|---|---|
| AC-DB01 | Pre: MySQL ở S0 (chưa có bảng `booking_date_changes`). Khởi động Backend → `SHOW TABLES` có `booking_date_changes` với các cột ở 7.2 và FK tới `bookings(id)`; `rooms` vẫn 8 dòng, `bookings` vẫn 21 dòng với dữ liệu không đổi; `database/init.sql` không bị sửa. |
| AC-DB02 | Mỗi lần đổi ngày thành công thêm đúng 1 dòng lịch sử. |
| AC-DB03 | Mỗi lần đổi ngày thất bại (400/404/409) không thêm dòng lịch sử và không đổi `bookings`. |
| AC-DB04 | Hủy thành công cập nhật đúng 4 trường `status`, `cancel_fee`, `refund_amount`, `cancelled_date`. |
| AC-DB05 | Không có bảng lịch sử đổi phòng trong schema. |

### 9.8. Frontend

| ID | Tiêu chí |
|---|---|
| AC-FE01 | Có ô "Số đêm tối thiểu"; nhập 3 → bảng hiển thị đúng kết quả AC-F04 (kết hợp bộ lọc đang chọn). |
| AC-FE02 | Nhập giá trị Backend từ chối (VD 0) → banner lỗi tiếng Việt chứa thông điệp Backend; không hiển thị thành công. |
| AC-FE03 | Nút "Nhận phòng" trên đơn `BOOKED`; bấm thành công → banner thành công, trạng thái trong bảng đổi thành "Đang ở" không cần tải lại trang. |
| AC-FE04 | Nhận phòng đơn chưa tới ngày → banner lỗi, trạng thái giữ nguyên. |
| AC-FE05 | Nút "Đổi ngày" mở form ngày; thành công → banner hiển thị phí lần đổi, bảng cập nhật ngày và phí đổi, hiển thị lịch sử. |
| AC-FE06 | Nút "Lịch sử" hiển thị các lần đổi; tải lại trang (F5) rồi xem lại vẫn có đủ. |
| AC-FE07 | Nút "Huỷ" có hộp xác nhận; thành công → banner hiển thị tiền phạt và tiền hoàn; trạng thái thành "Đã huỷ". |
| AC-FE08 | Nút "Đổi phòng": danh sách chỉ gồm phòng cùng hạng, khác phòng hiện tại; thành công → cột Phòng cập nhật. |
| AC-FE09 | Card "Báo cáo theo ngày": chọn 2026-12-18 (S0) → hiển thị 3/8 phòng, 38%, 2.200.000 VND, 0 VND. |
| AC-FE10 | Trong lúc chờ response, nút đang thao tác bị vô hiệu hóa. |
| AC-FE11 | Mọi thông báo hiển thị cho lễ tân bằng tiếng Việt (kèm chi tiết lỗi từ Backend). |
| AC-FE12 | `npm run build` trong `frontend/` thành công. |

### 9.9. Không làm hỏng chức năng hiện có

| ID | Tiêu chí |
|---|---|
| AC-REG01 | `GET /api/health` → 200 `{"ok":true,"today":"2026-12-18"}`. |
| AC-REG02 | `GET /api/rooms` → 8 phòng theo `id` tăng dần. |
| AC-REG03 | S0, `POST /api/bookings` Room 104 `2026-12-26 → 2026-12-27` → 201, `roomCharge = 550.000`. |
| AC-REG04 | S0, `POST /api/bookings` Room 203 (id 7) `2026-12-20 → 2026-12-21` → 409 (trùng đơn 7). |
| AC-REG05 | `POST /api/bookings` với `checkInDate = 2026-12-17` → 400. |
| AC-REG06 | S0, `GET /api/bookings?status=CANCELLED` → đúng `[11, 19, 21]`. |
| AC-REG07 | Form tạo đơn trên Frontend vẫn hoạt động; bộ lọc trạng thái vẫn hoạt động. |
| AC-REG08 | `.\gradlew.bat test` (hoặc `./gradlew test`) thành công. |

### 9.10. Lỗi chung

| ID | Tiêu chí |
|---|---|
| AC-ERR01 | Mọi phản hồi lỗi của các API mới có dạng `{"error":"..."}` với Content-Type JSON. |
| AC-ERR02 | Không phản hồi nào chứa stack trace hoặc tên class exception. |

**Tổng số Acceptance Criteria: 138** (F 17, CI 10, CD 28, CX 18, CR 28, RP 10, DB 5, FE 12, REG 8, ERR 2).

---

## 10. Test Scenarios

### 10.1. Chiến lược dữ liệu

1. **Unit test Service (độc lập hoàn toàn):** dùng JUnit 5 + Mockito (có sẵn trong `spring-boot-starter-test`, không thêm dependency). Mỗi test tự dựng `Room`/`Booking` trong bộ nhớ và mock repository, cố định `TODAY = 2026-12-18` qua constructor. Không cần MySQL, không reset DB. Bao phủ toàn bộ công thức, biên và thứ tự lỗi, kể cả các AC ghi "S0" (tái tạo dữ liệu tương đương trong test) và AC-CI09, AC-CD27, AC-RP05.
2. **Kiểm thử API thật trên MySQL:** mọi scenario thay đổi dữ liệu ghi rõ precondition. Có hai cách chuẩn bị trạng thái:
   - **Bộ chạy L1** (mục 10.2): một trình tự từ S0 không cần reset, đủ bằng chứng cho `submission.md`.
   - **Scenario "S0-only"** (mục 10.3): mỗi scenario yêu cầu đúng S0. Chỉ chạy sau khi người dùng **chủ động** reset bằng `init.sql` (agent không tự chạy), hoặc kiểm chứng bằng unit test.
3. Đơn tạo mới trong test dùng ID do hệ thống cấp, ghi lại từ response (không giả định ID).
4. Test đọc (`GET`) không làm thay đổi dữ liệu, chạy lúc nào cũng được nhưng kết quả mong đợi ghi theo S0.

### 10.2. Bộ chạy L1 (từ S0, không reset, chạy đúng thứ tự)

**Precondition:** DB đúng S0 (21 đơn, 8 phòng, chưa có dòng lịch sử), Backend chạy với `HOMENEST_TODAY=2026-12-18`.

**Pha 0 – chỉ đọc:** AC-REG01, REG02, REG06, AC-F01…F17, AC-RP01…RP04, RP06…RP09, AC-CD24.

**Pha 1 – các ca lỗi (không đổi dữ liệu):** AC-CI03…CI08; AC-CD09, CD12, CD14…CD23; AC-CX10…CX14; AC-CR01, CR04, CR05, CR10, CR13…CR22, CR25…CR28; AC-REG04, REG05. Sau pha 1, kiểm tra `GET /api/bookings` vẫn đúng S0.

**Pha 2 – các ca thành công (theo đúng thứ tự):**

| Bước | Thao tác | Kết quả mong đợi | AC |
|---|---|---|---|
| L1-01 | Nhận phòng đơn 14 | 200, `CHECKED_IN` | CI02 |
| L1-02 | Đổi ngày đơn 5 → 2026-12-30 | 200, fee 0, 12-30 → 2027-01-01 | CD01, CD25 |
| L1-03 | Đổi ngày đơn 8 → 2026-12-27 | 200, fee 180.000 | CD02 |
| L1-04 | Đổi ngày đơn 8 → 2026-12-31 | 200, fee 0, `changeCount 2`, history 2 dòng | CD13 |
| L1-05 | Đổi ngày đơn 8 → 2027-01-05 | 409 | CD13 |
| L1-06 | Đổi ngày đơn 2 → 2026-12-20 | 200, fee 225.000 | CD08 |
| L1-07 | Hủy đơn 20 | 0 / 2.400.000 | CX01 |
| L1-08 | Hủy đơn 6 | 550.000 / 1.100.000 | CX02 |
| L1-09 | Hủy đơn 12 | 1.000.000 / 500.000 | CX03 |
| L1-10 | Hủy đơn 13 | 850.000 / 0 | CX04 |
| L1-11 | Hủy đơn 9 | 450.000 / 450.000, `changeFee` 90.000 | CX06 |
| L1-12 | Hủy đơn 7 | 1.800.000 / 0 | CX09 |
| L1-13 | Nhận phòng / đổi ngày / đổi phòng đơn 12 | 409 / 409 / 409 | CX15, CX16, CX17 |
| L1-14 | Đổi phòng đơn 1 → `targetRoomId 3` | 200, Room 103, tiền và ngày giữ nguyên | CR02, CR24 |
| L1-15 | Tạo đơn Room 104 `2026-12-22 → 2026-12-25` | 201 | CX18 |
| L1-16 | Tạo đơn Room 101 `2026-12-25 → 2026-12-26` (gọi là X), đổi ngày X → 2026-12-26 | đổi: 200, fee 0 (báo trước 7) | CD06 |
| L1-17 | Tạo đơn Room 101 `2026-12-21 → 2026-12-22` (Y, 400.000), đổi ngày Y → 2026-12-23 | đổi: 200, fee 40.000 (báo trước 3) | CD07 |
| L1-18 | Tạo đơn Room 102 `2026-12-25 → 2026-12-27` (Z), hủy Z | cancelFee 0 | CX07 |
| L1-19 | Tạo đơn Room 103 `2026-12-21 → 2026-12-23` (W, 2 đêm × 500.000), hủy W | cancelFee 500.000, refund 500.000 | CX08 |
| L1-20 | Báo cáo `date=2026-12-18` | occupied 3, 38%, revenue 2.200.000, cancellationFees **5.150.000** | RP10 |
| L1-21 | Khởi động lại Backend; `GET date-changes` đơn 5, 8, 2 | 1, 2, 1 dòng | CD26, DB02 |

Kiểm tra trùng lịch đã đối chiếu cho từng bước L1 (ví dụ L1-14: Room 103 lúc đó chỉ còn đơn 5 ở 12-30 → 2027-01-01, đơn 12 đã hủy). L1-20: `cancellationFees = 0 + 550.000 + 1.000.000 + 850.000 + 450.000 + 1.800.000 + 0 + 500.000`; đêm 12-18 có đơn 1 (Room 103), đơn 3 (Room 201), đơn 14 (Room 204).

### 10.3. Scenario S0-only và sequence bắt đầu từ S0

**Scenario S0-only** (mỗi scenario độc lập, cần đúng S0): AC-CD03, CD04, CD05, CD10, CD11, CX05, CR03, CR07, CR11, CR12, REG03.

**Sequence bắt đầu từ S0** (AC sau phụ thuộc AC trước nên chạy liền trong cùng sequence):

| Sequence | Trình tự | Ghi chú |
|---|---|---|
| A | S0 → AC-CI01 → AC-CI10 | CI10 kiểm tra các trường của đơn 1 sau khi nhận phòng |
| B | S0 → AC-CR08 → AC-CR09 | CR09 cần đơn 9 đã sang Room 101 |
| C | S0 → AC-CR06 → khởi động lại Backend → AC-CR23 | CR23 kiểm tra đơn 5 vẫn ở Room 101 sau restart |

Không reset giữa các bước trong cùng một sequence. Nếu dùng chung một DB, phải đưa DB về S0 (người dùng tự reset bằng `init.sql`) trước mỗi scenario S0-only và trước mỗi sequence. Agent không tự chạy `init.sql`.

Lý do không ghép vào L1: các scenario này dùng chung đơn/phòng với L1 hoặc với nhau. Ví dụ:

| Ghép | Hậu quả nếu chạy nối tiếp |
|---|---|
| CR08 (đơn 9 → Room 101) rồi CR10 | đơn 9 rời Room 102 → CR10 thành 200 thay vì 409 |
| CR08 rồi CR12 | đơn 6 → Room 101 trùng 12-23, 12-24 → 409 thay vì 200 |
| CR11 và CR12 | trùng đêm 12-22 → ca chạy sau 409 |
| CR02 rồi CR11 | vẫn 200 nhưng mất ý nghĩa kiểm tra biên |
| CR03/CR06/CR23 (đơn 5 rời Room 103) rồi CR07, CR13 | phòng hiện tại của đơn 5 không còn như mô tả |

### 10.4. Scenario chi tiết theo nhóm

Mỗi scenario ánh xạ 1-1 với AC cùng số. Định dạng chung:

| Trường | Nội dung |
|---|---|
| Precondition | S0, hoặc bước L1 trước đó, hoặc dữ liệu mock (unit test) |
| Request | method, path, body |
| Expected HTTP & response | mã và trường JSON chính |
| Expected DB | trường thay đổi / không thay đổi; số dòng lịch sử |
| Expected Frontend | banner, cập nhật bảng (với AC-FE) |

Các scenario tiêu biểu (đầy đủ trường):

**TS-F01 (AC-F01)** – Pre: S0. Request: `GET /api/bookings?date=2026-12-18`. Expect: 200, `bookings[].id = [1,3,14]`. DB: không đổi. FE: chọn ngày 2026-12-18 ở ô "Có khách ở đêm" → bảng 3 dòng.

**TS-F09 (AC-F09)** – Pre: bất kỳ. Request: `GET /api/bookings?minNights=0`. Expect: 400 `{"error":"minNights must be an integer >= 1"}`. DB: không đổi. FE: banner lỗi.

**TS-CI02 (AC-CI02)** – Pre: S0 (hoặc L1 pha 1). Request: `POST /api/bookings/14/check-in`. Expect: 200, `booking.status = "CHECKED_IN"`. DB: đơn 14 `status = CHECKED_IN`; các cột khác không đổi. FE: dòng đơn 14 hiển thị "Đang ở", nút Nhận phòng/Đổi ngày/Huỷ/Đổi phòng không còn hiển thị.

**TS-CI03 (AC-CI03)** – Pre: S0. Request: `POST /api/bookings/2/check-in`. Expect: 409 `{"error":"Check-in date has not arrived yet"}`. DB: không đổi. FE: banner "Nhận phòng thất bại: …".

**TS-CD01 (AC-CD01, CD25)** – Pre: S0. Request: `POST /api/bookings/5/change-date` `{"newCheckInDate":"2026-12-30"}`. Expect: 200; `fee = 0`; `booking.checkInDate = "2026-12-30"`, `checkOutDate = "2027-01-01"`, `changeCount = 1`, `changeFee = 0`, `roomCharge = 1000000`; `history` = 1 phần tử `{oldCheckInDate:"2026-12-27", newCheckInDate:"2026-12-30", noticeDays:9, fee:0, changedDate:"2026-12-18"}`. DB: `bookings` đơn 5 cập nhật 4 cột; `booking_date_changes` +1 dòng. FE: banner "Đã đổi ngày đơn #5. Phí đổi: 0 VND", bảng cập nhật.

**TS-CD09 (AC-CD09)** – Pre: S0. Request: đơn 7 `{"newCheckInDate":"2026-12-23"}`. Expect: 409 `{"error":"Room is already booked for the new nights"}`. DB: đơn 7 không đổi, `booking_date_changes` không thêm dòng.

**TS-CD13 (AC-CD13)** – Pre: S0. Requests tuần tự trên đơn 8: `2026-12-27` → 200 fee 180000; `2026-12-31` → 200 fee 0, `changeCount 2`, `changeFee 180000`, history 2 phần tử (12-24→12-27 notice 6 fee 180000; 12-27→12-31 notice 9 fee 0); `2027-01-05` → 409. DB: đúng 2 dòng lịch sử cho đơn 8.

**TS-CX06 (AC-CX06)** – Pre: S0. Request: `POST /api/bookings/9/cancel`. Expect: 200, `status CANCELLED`, `cancelFee 450000`, `refundAmount 450000`, `changeFee 90000`, `cancelledDate "2026-12-18"`. DB: 4 cột cập nhật, `change_fee` giữ 90000. FE: banner "Đã huỷ đơn #9. Tiền phạt: 450.000 VND, tiền hoàn: 450.000 VND".

**TS-CR02 (AC-CR02)** – Pre: S0 (hoặc L1-14). Request: `POST /api/bookings/1/change-room` `{"targetRoomId":3}`. Expect: 200, `booking.room.id = 3`, `room.name = "Room 103"`; ngày, tiền, trạng thái, `changeCount`, `changeFee` như trước. DB: chỉ `bookings.room_id` của đơn 1 = 3; không bảng nào thêm dòng. FE: cột Phòng hiển thị "Room 103".

**TS-CR17 (AC-CR17)** – Pre: S0. Request: đơn 5 `{"targetRoomId":"3"}`. Expect: 400 `{"error":"targetRoomId must be an integer"}`. DB: không đổi.

**TS-CR25–CR28 (AC-CR25…CR28)** – Pre: S0 (hoặc L1 pha 1, trước L1-02). Request: `POST /api/bookings/5/change-room` lần lượt với body `{"targetRoomId":3.0}`, `{"targetRoomId":9223372036854775808}`, `{"targetRoomId":0}`, `{"targetRoomId":-1}`. Expect: 400, 400, 404 `Room not found`, 404 `Room not found`, mọi phản hồi dạng `{"error":"..."}`. DB: đơn 5 vẫn Room 103, 12-27 → 12-29; không bảng nào thêm dòng. FE: không áp dụng (Frontend chỉ gửi id từ danh sách phòng).

**TS-RP03 (AC-RP03)** – Pre: S0. Request: `GET /api/reports/daily?date=2026-12-10`. Expect: 200 `{"date":"2026-12-10","totalRooms":8,"occupiedRooms":1,"occupancyRate":13,"roomRevenue":800000,"cancellationFees":850000}`. DB: không đổi. FE: card báo cáo hiển thị 1/8, 13%, 800.000 VND, 850.000 VND.

Các scenario còn lại dùng đúng request/kết quả ghi trong AC tương ứng (mục 9) với: Expected DB = "không đổi" cho mọi ca lỗi và ca `GET`; Expected DB cho ca thành công theo mục 6 (side effects).

---

## 11. Quy tắc đổi phòng QĐ1–QĐ7 và test case đã xác nhận

Quy tắc: mục 5.4 (không thay đổi so với Brainstorm). Ánh xạ test case Brainstorm → AC:

| TC Brainstorm | AC | Precondition |
|---|---|---|
| 1.1 | AC-CR01 | S0 |
| 2.1 | AC-CR02 | S0 / L1-14 |
| 2.2 | AC-CR03 | S0 |
| 2.3 | AC-CR04 | S0 |
| 2.4 | AC-CR05 | S0 |
| 3.1 | AC-CR06 | Sequence C (bắt đầu S0) |
| 3.2 | AC-CR07 | S0 |
| 4.1 | AC-CR08 | Sequence B (bắt đầu S0) |
| 4.2 | AC-CR09 | Sequence B, sau AC-CR08 |
| 5.1 | AC-CR10 | S0 |
| 5.2 | AC-CR11 | S0 |
| 5.3 | AC-CR12 | S0 |
| 5.4 | AC-CR13 | S0 |
| 5.5 | AC-CR01 | S0 |
| 6.1 | AC-CR14 | bất kỳ |
| 6.2 | AC-CR15 | bất kỳ |
| 6.3 | AC-CR16 | bất kỳ |
| 6.4 | AC-CR17 (đã chốt: 400) | bất kỳ |
| 6.5 | AC-CR19 | bất kỳ |
| 6.6 | AC-CR20 | bất kỳ |
| 6.7 | AC-CR21 | S0 |
| 6.8 | AC-CR22 | S0 |
| 7.1 | AC-CR23 | Sequence C, sau AC-CR06 + restart |

---

## 12. Traceability Matrix

| Req ID | Yêu cầu | Mục spec | Acceptance Criteria |
|---|---|---|---|
| R-4.1-01 | Lọc ngày `checkInDate <= D < checkOutDate` | 5.1.1, GAP-01 | F01, F02, F03 |
| R-4.1-02 | `minNights` số nguyên ≥ 1 | 5.1.1 | F04, F05 |
| R-4.1-03 | Kết hợp status, date, minNights theo AND | 5.1.1 | F06, F07, F08 |
| R-4.1-04 | `minNights` sai (0, âm, thập phân, chữ, rỗng) → 400 | 5.1.1 | F09–F14 |
| R-4.1-05 | Chỉ `BOOKED` được nhận phòng | 5.1.2 | CI04, CI05, CI06 |
| R-4.1-06 | `checkInDate <= TODAY < checkOutDate` | 5.1.2 | CI01, CI03, CI09 |
| R-4.1-07 | Khách đến trễ được nhận phòng | 5.1.2 | CI02 |
| R-4.1-08 | Phân biệt 400/404/409 | 5.1.2 | CI03, CI07, CI08 |
| R-4.1-09 | FE ô số đêm, nút Nhận phòng | 8.2, 8.3 | FE01–FE04 |
| R-4.1-10 | Giữ validation `status`, `date` hiện có; không tham số trả toàn bộ | 5.1.1 | F15, F16, F17 |
| R-4.1-11 | Nhận phòng chỉ đổi trạng thái, không đổi tiền | 5.1.2 | CI10 |
| R-4.2-01 | Chỉ `BOOKED` được đổi ngày | 5.2 | CD20, CD21 |
| R-4.2-02 | Không đổi khi `checkInDate < TODAY` | 5.2 | CD19 |
| R-4.2-03 | `newCheckInDate` định dạng, có thật, ≥ TODAY, khác hiện tại | 5.2 | CD14–CD18, CD23 |
| R-4.2-04 | Giữ số đêm, tính lại `checkOutDate` | 5.2 | CD01, CD28 |
| R-4.2-05 | Tối đa 2 lần | 5.2 | CD12, CD13 |
| R-4.2-06 | Không trùng `BOOKED`/`CHECKED_IN` cùng phòng | 5.2 | CD08, CD09, CD10, CD11 |
| R-4.2-07 | Phí 0% / 10% / 25% theo báo trước | 5.2 | CD01–CD07 |
| R-4.2-08 | Làm tròn VND | BR-08 | CD27 |
| R-4.2-09 | Cập nhật `changeCount`, `changeFee` | 5.2 | CD01, CD13 |
| R-4.2-10 | Lịch sử MySQL đủ 5 thông tin | 5.2, 7.2 | CD25, DB01, DB02, DB03 |
| R-4.2-11 | API trả booking, fee, toàn bộ history | 6.3, 6.4 | CD01, CD13, CD24 |
| R-4.2-12 | FE nút Đổi ngày, xem lịch sử, còn sau tải lại | 8.3, 8.5 | FE05, FE06, CD26 |
| R-4.2-13 | Đơn không tồn tại → 404 (đổi ngày, xem lịch sử) | 5.2, 6.4 | CD22, CD24 |
| R-4.3-C01 | Chỉ `BOOKED` được hủy | 5.3 | CX11, CX12, CX13 |
| R-4.3-C02 | `checkInDate < TODAY` → 409; đúng ngày được hủy | 5.3 | CX10, CX05 |
| R-4.3-C03 | Đêm phạt 0/1/2 theo báo trước | 5.3 | CX01, CX02, CX03, CX07, CX08, CX09 |
| R-4.3-C04 | Đêm phạt ≤ số đêm | 5.3 | CX04 |
| R-4.3-C05 | `cancelFee`, `refundAmount` | 5.3 | CX01–CX09 |
| R-4.3-C06 | Không hoàn `changeFee` | 5.3, BR-12 | CX06 |
| R-4.3-C07 | Cập nhật `CANCELLED`, phí, tiền hoàn, `cancelledDate` | 5.3 | CX01, DB04 |
| R-4.3-C08 | Đơn hủy không nhận phòng/đổi ngày | 5.3 | CX15, CX16, CX17, CX18 |
| R-4.3-C09 | FE hủy, hiển thị phạt và hoàn | 8.3 | FE07 |
| R-4.3-C10 | Hủy đơn không tồn tại → 404 | 5.3 | CX14 |
| R-4.3-R01 | QĐ1 chỉ cùng hạng | 5.4 | CR01 |
| R-4.3-R02 | QĐ2 trạng thái/ngày | 5.4 | CR02, CR04, CR05 |
| R-4.3-R03 | QĐ3 giữ giá | 5.4 | CR06, CR07 |
| R-4.3-R04 | QĐ4 không tính lượt đổi ngày | 5.4 | CR08, CR09 |
| R-4.3-R05 | QĐ5 phòng đích, trùng lịch, transaction | 5.4 | CR03, CR10, CR11, CR12, CR13 |
| R-4.3-R06 | QĐ6 thứ tự lỗi, `targetRoomId` integer token | 5.4 | CR14–CR22, CR25–CR28 |
| R-4.3-R07 | QĐ7 không lưu lịch sử | 5.4, 7.2 | CR23, CR24, DB05 |
| R-4.3-R08 | FE đổi phòng | 8.3 | FE08 |
| R-4.3-P01 | `date` bắt buộc, hợp lệ | 5.5 | RP06–RP09 |
| R-4.3-P02 | Số phòng DISTINCT, không hủy, có khách đêm D | 5.5 | RP01, RP02, RP04, RP05 |
| R-4.3-P03 | Công suất làm tròn, 0,5 lên | 5.5 | RP01, RP03 |
| R-4.3-P04 | Doanh thu = tổng `nightlyRate` | 5.5 | RP01, RP02, RP03 |
| R-4.3-P05 | Tiền phạt hủy theo `cancelledDate = D` | 5.5 | RP02, RP03, RP10 |
| R-4.3-P06 | FE báo cáo | 8.4 | FE09 |
| R-BASE-01 | TODAY từ cấu hình | BR-01 | REG01, mọi AC dùng TODAY |
| R-BASE-02 | Lỗi `{"error"}`, 400/404/409 | BR-10, 6.9 | ERR01, ERR02, CI08 |
| R-BASE-03 | Tiền nguyên VND | BR-07, BR-08 | CD27 |
| R-BASE-04 | Không hỏng chức năng hiện có | 6.8 | REG01–REG08 |
| R-FE-01 | Loading/success/error/làm mới | 8.5 | FE10, FE11, FE03, FE05 |
| R-FE-02 | Build Frontend | 8 | FE12 |

Kiểm tra ngược (đối chiếu bằng script, mở rộng các khoảng như `F09–F14`): toàn bộ 138 AC ở mục 9 xuất hiện ít nhất một lần trong cột cuối của bảng trên.

---

## 13. Rủi ro, giả định và điểm phụ thuộc

### 13.1. Rủi ro

| ID | Rủi ro | Giảm thiểu |
|---|---|---|
| R-01 | Không có file đề thi gốc trong repository → có thể thiếu yêu cầu ở mục 2, 3, 4.5 hoặc thang điểm | Người dùng đối chiếu Traceability Matrix với đề gốc khi review |
| R-02 | Chạy test thay đổi dữ liệu theo thứ tự khác L1 cho kết quả khác | Mục 10.2–10.3; unit test độc lập |
| R-03 | Hai request đồng thời cùng chiếm một phòng | `@Transactional`; ứng dụng nội bộ 1 lễ tân; khóa ghi bi quan ngoài phạm vi |
| R-04 | Jackson tự chuyển kiểu làm `targetRoomId` lỏng hơn quy định | Kiểm tra kiểu token tường minh (5.4), AC-CR17/CR18 |
| R-05 | Reset `init.sql` xóa lịch sử | Chỉ reset khi người dùng yêu cầu; bảng tự tạo lại rỗng qua `ddl-auto=update` |
| R-06 | Serialize lịch sử nhúng `Booking` gây vòng lặp JSON | Response lịch sử dùng DTO phẳng (6.3) |

### 13.2. Giả định (cần người dùng xác nhận khi review)

| ID | Giả định |
|---|---|
| A-01 | `minNights=` (có tham số nhưng rỗng) → 400, khác với `status`/`date` rỗng = bỏ qua (giữ hành vi cũ). |
| A-02 | `minNights` chấp nhận số 0 đứng đầu (`03` = 3); dấu `+`, khoảng trắng → 400. |
| A-03 | Lọc chỉ theo `date` trả đơn mọi trạng thái (kể cả `CANCELLED`) nếu thỏa khoảng ngày. |
| A-04 | Đổi ngày: `newCheckInDate < TODAY` và `newCheckInDate == checkInDate` trả 400 (dữ liệu sai), theo thứ tự ở 5.2. Không giới hạn ngày tối đa trong tương lai. |
| A-05 | Báo cáo: `totalRooms = 0` → `occupancyRate = 0`. Doanh thu cộng theo từng đơn (không DISTINCT). |
| A-06 | Thông điệp `error` của Backend giữ tiếng Anh như code hiện có; Frontend hiển thị câu tiếng Việt kèm thông điệp Backend. |
| A-07 | Endpoint, tên trường JSON và tên bảng `booking_date_changes` là đề xuất của Specification (mục 6, 7). |
| A-08 | Các giá trị `targetRoomId` `3.0`, số vượt `Long` → 400; `0`/`-1` → 404 (suy ra từ quy tắc đã chốt; đã đưa thành AC-CR25–CR28). |

### 13.3. Quyết định đã chốt sau review

| ID | Quyết định | Lý do |
|---|---|---|
| D-01 | **Không** thêm `CREATE TABLE booking_date_changes` vào `database/init.sql`; giữ `init.sql` nguyên trạng. | `ddl-auto=update` đã có: Hibernate tạo bảng từ entity `BookingDateChange` khi Backend khởi động nếu bảng chưa tồn tại (mục 7.3). |

Không còn điểm nào chờ quyết định.

### 13.4. Phụ thuộc

- AC-CR09 phụ thuộc API đổi ngày (4.2).
- AC-CX15–CX17 phụ thuộc API nhận phòng, đổi ngày, đổi phòng.
- AC-RP10 phụ thuộc API hủy.
- Frontend phụ thuộc toàn bộ API mục 6.
- Bằng chứng live phụ thuộc MySQL ở trạng thái S0 khi bắt đầu L1.

---

## 14. Assignment Deliverables & Submission Checklist

Bảng này bao phủ yêu cầu bàn giao 4.4, 4.5 của đề (theo danh sách người dùng cung cấp). **Không** tính vào 138 Acceptance Criteria, **không** tạo thêm chức năng ứng dụng; các mục phải được đưa vào Implementation Plan và Final QA.

| ID | Hạng mục | Cách kiểm chứng | Nơi ghi bằng chứng |
|---|---|---|---|
| DL-01 | Phân tích đúng 3 lỗi trong `sample-agent.diff` (đoạn mã lỗi, hậu quả khi chạy thật với dữ liệu mẫu, cách sửa đúng). Không sửa `sample-agent.diff`. | Review bảng mục 5 của `submission.md` | `submission.md` mục 5 |
| DL-02 | Bằng chứng chạy thật 4.1: ca thành công và ca lỗi (lọc ngày, lọc số đêm, số đêm sai, nhận phòng chưa tới ngày, nhận phòng đơn không tồn tại). | Lệnh + kết quả thực tế (L1) | `submission.md` mục 2 |
| DL-03 | Bằng chứng chạy thật 4.2: báo trước ≥ 7, 3–6, 0–2, trùng lịch, đổi lần 3, ngày mới sai, đã qua ngày nhận phòng, xem lịch sử. | Lệnh + kết quả thực tế (L1) | `submission.md` mục 3 |
| DL-04 | Bằng chứng chạy thật 4.3: hủy ≥ 7, 3–6, 0–2, đơn 1 đêm phạt tối đa 1 đêm, hủy đơn không `BOOKED`, gọi API đổi phòng cùng hạng, báo cáo một ngày, báo cáo sai tham số. | Lệnh + kết quả thực tế (L1) | `submission.md` mục 4 |
| DL-05 | Ghi `git diff --stat <commit đầu> HEAD` và nhận xét có tệp nào bị sửa ngoài phạm vi. | Chạy lệnh, dán kết quả | `submission.md` mục 6 |
| DL-06 | Backend chạy được bằng Gradle Wrapper (`gradlew bootRun`) trên DB tạo từ `init.sql` gốc (không sửa). | Chạy thật, `GET /api/health` → 200 | `submission.md` mục 6 |
| DL-07 | Frontend `npm run build` thành công. | Chạy lệnh, dán kết quả | `submission.md` mục 6 |
| DL-08 | `git status` sạch khi nộp. | Chạy lệnh, dán kết quả | `submission.md` mục 6 |
| DL-09 | Commit đầu tiên là Starter Kit nguyên bản; có ít nhất 3 commit tiến độ sau đó. | `git log --oneline` | `submission.md` mục 6 |
| DL-10 | Không commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/` (và `frontend/dist/` theo `AGENTS.md`). | `git ls-files` không chứa các đường dẫn này | `submission.md` mục 6 |
| DL-11 | `submission.md` mục 1 ghi đường dẫn tài liệu (`homenest-booking/AGENTS.md`, Specification này, Implementation Plan) và vị trí quyết định đổi phòng cùng hạng (mục 5.4 và 11 của tài liệu này). | Review `submission.md` | `submission.md` mục 1 |

Ghi chú hiện trạng (chỉ ghi nhận, chưa xử lý): `git log` hiện có 1 commit Starter Kit (`9b0cb8d`); `homenest-booking/AGENTS.md` và thư mục `homenest-booking/docs/` chưa được commit. `homenest-booking/.gitignore` đã liệt kê `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/`.

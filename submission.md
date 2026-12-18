# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 10
- **Họ và tên:** Hoàng Thái Minh
- **Lớp:** HN-K24-CNTT4
- **Link repository GitHub:**
- **Hệ điều hành:** Window
- **Phiên bản Java, Node.js:** Java: 21.0.10; Node: v22.18.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp khách đổi sang phòng khác cùng hạng (mục 4.3):

```text
- Quy ước dự án cho agent: homenest-booking/AGENTS.md
- Specification: homenest-booking/docs/specs/homenest-booking.md
- Implementation Plan: homenest-booking/docs/plans/implementation-plan.md

Quyết định đổi phòng sang phòng khác cùng hạng (mục 4.3):
- homenest-booking/docs/specs/homenest-booking.md
  + Mục 5.4: quy tắc QĐ1–QĐ7, kiểu targetRoomId, thứ tự kiểm tra lỗi
  + Mục 6.6: API POST /api/bookings/{id}/change-room
  + Mục 9.5: Acceptance Criteria AC-CR01 – AC-CR28
  + Mục 11: test case đã xác nhận ở Brainstorm
- Tóm tắt: cho phép đổi, chỉ cùng hạng; chỉ đơn BOOKED có checkInDate >= TODAY;
  giữ nguyên nightlyRate/roomCharge/ngày ở/changeCount/changeFee, chỉ đổi room_id;
  không tính vào giới hạn 2 lần đổi ngày, không thu phí; phòng đích phải tồn tại,
  khác phòng hiện tại, không trùng lịch BOOKED/CHECKED_IN; không lưu lịch sử đổi phòng.
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Lọc theo ngày, theo số đêm, nhận phòng)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: lọc ngày `2026-12-18`, lọc số đêm tối thiểu, số đêm sai, nhận phòng đơn chưa tới ngày, nhận phòng đơn không tồn tại).

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Đổi ngày nhận phòng và lịch sử)

Ghi các ca: báo trước từ 7 ngày, báo trước 3–6 ngày, báo trước 0–2 ngày, trùng đơn khác của cùng phòng, đổi lần 3, ngày mới sai, đã qua ngày nhận phòng, xem lịch sử.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Huỷ đặt phòng và báo cáo)

Ghi các ca: huỷ báo trước từ 7 ngày, huỷ báo trước 3–6 ngày, huỷ báo trước 0–2 ngày, đơn 1 đêm bị phạt tối đa 1 đêm, huỷ đơn không ở trạng thái `BOOKED`, gọi API đổi phòng cùng hạng (theo quyết định của bạn), báo cáo một ngày, báo cáo sai tham số.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `BookingService.changeCheckInDate`: `long noticeDays = ChronoUnit.DAYS.between(oldCheckInDate, today);` – đảo thứ tự tham số nên số ngày báo trước luôn ≤ 0 với đơn còn ở tương lai, mọi lần đổi đều rơi vào mức phí 25%. | Đơn 5 (Room 103, nhận phòng 2026-12-27, `roomCharge` 1.000.000, TODAY 2026-12-18) đổi sang 2026-12-30: số ngày báo trước đúng là 9 → phí 0, nhưng code tính −9 → phí 250.000 và lịch sử ghi `noticeDays = -9`. Đơn 8 (nhận phòng 2026-12-24, 1.800.000) đổi sang 2026-12-27: đúng 6 ngày → 10% = 180.000, code tính −6 → 25% = 450.000. Khách bị thu sai phí, lịch sử sai dữ liệu. | Tính từ hôm nay tới ngày nhận phòng cũ: `ChronoUnit.DAYS.between(today, oldCheckInDate)` (Specification BR-09). Đã áp dụng trong `BookingService.changeCheckInDate`; test AC-CD01 (đơn 5 → phí 0, `noticeDays` 9) và AC-CD02 (đơn 8 → 180.000). |
| 2 | `calculateChangeFee(...)` có `booking.setChangeFee(booking.getChangeFee() + fee);` rồi `changeCheckInDate` lại gọi `booking.setChangeFee(booking.getChangeFee() + fee);` sau khi nhận `fee` – phí mỗi lần đổi bị cộng hai lần vào đơn. | Đơn 1 (Room 101, nhận phòng 2026-12-18 = TODAY, `roomCharge` 800.000) đổi sang 2026-12-20: báo trước 0 ngày (tính xuôi hay ngược đều 0, nên lỗi 1 không ảnh hưởng ca này) → phí đúng 25% = 200.000; response `fee` và lịch sử ghi 200.000 nhưng `bookings.change_fee` thành 400.000. Danh sách đơn hiển thị "Phí đổi" 400.000; khi hủy, phí đổi không được hoàn nên khách bị ghi nhận thu gấp đôi. | Hàm tính phí chỉ trả về giá trị, không sửa `booking`; cộng `changeFee` đúng một lần trong `changeCheckInDate` (`static int changeFee(int roomCharge, long noticeDays)` trong bản sửa). Test AC-CD13: sau 2 lần đổi đơn 8, `changeFee` = 180.000 = tổng phí trong lịch sử. |
| 3 | Kiểm tra trùng lịch khi đổi ngày dùng `bookingRepository.findByRoomId(booking.getRoom().getId())` (thêm mới trong `BookingRepository`) – lấy mọi đơn của phòng, không lọc trạng thái, nên đơn `CANCELLED` (và `CHECKED_OUT`) vẫn bị coi là đang giữ phòng. | Đơn 1 (Room 101, 2026-12-18 → 2026-12-20) đổi sang 2026-12-22 (→ 2026-12-24): Room 101 chỉ có đơn 11 cùng khoảng nhưng đơn 11 đã `CANCELLED`, phòng thực tế trống. Code trả 409 "Room is booked by another guest for the new nights", lễ tân không đổi được ngày hợp lệ. Trái quy tắc chỉ `BOOKED`/`CHECKED_IN` giữ phòng. | Dùng truy vấn có lọc trạng thái `findByRoomIdAndStatusIn(roomId, [BOOKED, CHECKED_IN])` và loại trừ chính đơn đang đổi (`hasConflict(roomId, checkIn, checkOut, ignoredBookingId)` trong bản sửa); bỏ `findByRoomId`. Test AC-CD11 (đơn 1 → 2026-12-22 → 200, phí 200.000) và AC-CD09 (đơn 7 → 2026-12-23 vẫn 409 vì trùng đơn 8 `BOOKED`). |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
(Dán kết quả tại đây)
```

---

## 7. Nhật ký làm việc với agent

Ghi theo trình tự thời gian (giờ Việt Nam, ngày 2026-12-18). Agent không tự commit; mọi commit do người làm bài thực hiện.

| Thời điểm | Chặng | Nội dung đã làm | File thay đổi | Kiểm chứng / ghi chú |
|---|---|---|---|---|
| 13:03 | Khởi tạo | Commit Starter Kit nguyên bản (`9b0cb8d`). | — | Người làm bài commit. |
| 13:07 | Brainstorm đổi phòng cùng hạng | Agent đọc `AGENTS.md`, Backend (model, service, controller, exception), `init.sql`, `sample-agent.diff`. Trao đổi từng câu hỏi, mỗi câu 2–4 phương án kèm khuyến nghị; người làm bài tự chọn. Chốt QĐ1–QĐ7: cho phép đổi chỉ cùng hạng; chỉ `BOOKED` có `checkInDate >= TODAY`; giữ giá; không tính vào lượt đổi ngày, không phí; phòng đích tồn tại/khác phòng/không trùng lịch; 404 cho phòng không tồn tại, 409 cho cùng phòng/khác hạng/trùng lịch; không lưu lịch sử đổi phòng. | Không có | Chỉ đọc. File đề thi gốc không có trong repository – agent làm việc theo `AGENTS.md` và yêu cầu người làm bài cung cấp. |
| 13:12 | Review bản ghi quyết định | Bổ sung test case đơn 1 (Room 101 → Room 103, 200); làm rõ `{"targetRoomId":"abc"}` → 400; phân tích Jackson tự chuyển `"3"` thành 3. Đối chiếu test case với `init.sql`, phát hiện các test thay đổi dữ liệu ảnh hưởng lẫn nhau khi chạy nối tiếp. Người làm bài chốt `targetRoomId` phải là JSON integer token (`"3"`, `3.5` → 400). | Không có | Không đổi quyết định QĐ1–QĐ7. |
| 13:16 | Chặng 4 – Specification | Agent viết Specification cho 4.1, 4.2, 4.3: business rules, API contract, Database (bảng `booking_date_changes`), Frontend, Acceptance Criteria, Test Scenarios (bộ chạy L1 từ dữ liệu mẫu không cần reset), Traceability Matrix, rủi ro/giả định. Ghi nhận sai lệch code hiện tại: lọc ngày bỏ sót đơn nhận phòng đúng ngày D; path id sai kiểu chưa trả `{"error"}`; Backend chưa có test. | `homenest-booking/docs/specs/homenest-booking.md` (mới) | 134 AC. Không lập Plan, không code. |
| 13:31 | Review Specification | Đóng D-01: không sửa `init.sql`, bảng lịch sử do `spring.jpa.hibernate.ddl-auto=update` tạo. Thêm AC-CR25–CR28 (`3.0`, vượt `Long` → 400; `0`, `-1` → 404). Tách sequence A/B/C bắt đầu từ dữ liệu mẫu. Bổ sung Traceability còn thiếu. Thêm mục 14 – Assignment Deliverables & Submission Checklist. | `homenest-booking/docs/specs/homenest-booking.md` | 138 AC. Script đối chiếu: 138/138 AC có trong Traceability Matrix; kết quả lọc, báo cáo, phí đổi ngày, phí hủy tính lại từ `init.sql` khớp Specification. Chưa chạy Backend/Frontend/MySQL. |
| 13:38 | Chốt vị trí tài liệu | Người làm bài quyết định giữ `AGENTS.md` trong `homenest-booking/` vì quy ước gắn trực tiếp với ứng dụng; cập nhật đường dẫn tham chiếu trong Specification. Ghi nhật ký vào `submission.md` (mục 1 và mục 7). | `homenest-booking/docs/specs/homenest-booking.md`, `submission.md` | Nội dung `AGENTS.md` không đổi. Chuẩn bị commit trước khi lập Implementation Plan. |
| 13:40 | Commit tài liệu | Người làm bài commit `507232c` (AGENTS.md, Specification, nhật ký). | — | Agent xác nhận `git log`, cây làm việc sạch. |
| 13:45 | Implementation Plan | Agent lập Plan 12 Task (T0 baseline, T1–T8 theo 4.1/4.2/4.3 Backend–Frontend, T9 phản biện `sample-agent.diff`, T10 chạy L1 lấy bằng chứng, T11 Final QA). Mỗi Task có file được phép sửa, thay đổi chính, test tự động, Run/Expected, phần không kiểm live để giữ dữ liệu S0. Ma trận Task ↔ AC phủ đủ 138 AC. | `homenest-booking/docs/plans/implementation-plan.md` (mới), `submission.md` | Script đối chiếu: 138/138 AC có Task chủ quản, không trùng. Không code, không chạy Backend/MySQL. Chờ người làm bài review. |
| 13:48 | Review Implementation Plan | Người làm bài chốt P-01 (chỉ danh sách lệnh `curl.exe`, không script), P-02 (UI thành công sau L1), P-03 (agent bắt buộc thử Gradle). Agent cập nhật Plan lên 1.1: xác minh Specification tại `507232c` đủ 138 AC (CR01–CR28); quy tắc `submission.md` T0–T8 chỉ sửa mục 7; 11 commit tiến độ (T0 không commit); thứ tự UI-1…UI-5 sau L1 có precondition; T9 đọc nguyên bản diff, chọn đúng 3 lỗi độc lập. | `homenest-booking/docs/plans/implementation-plan.md` | Script: 138/138 AC có Task chủ quản. Không code, không chạy `init.sql`. |
| 13:58 | T1 – Backend 4.1 | Được giao Task T1. Sửa lọc ngày thành `checkInDate <= D < checkOutDate`; thêm `minNights` (chỉ chữ số, 1 – `Integer.MAX_VALUE`, sai → 400), lọc AND theo thứ tự kiểm tra status → date → minNights; thêm `findBookingOrThrow`, `checkIn` (`@Transactional`, 404 → 409 trạng thái → 409 chưa tới ngày → 409 đã tới ngày trả phòng, chỉ đổi `status`); API `POST /api/bookings/{id}/check-in`; `GlobalExceptionHandler` trả 400 `{"error":"Invalid booking id"}` cho path id sai kiểu. Thêm `BookingServiceTest` (34 test: F01–F17, CI01–CI07, CI09, CI10, REG06, thứ tự validation) và `BookingControllerTest` (5 test `@WebMvcTest`: CI08, ERR01, ERR02 – kiểm cả status và Content-Type). | `BookingService.java`, `BookingController.java`, `GlobalExceptionHandler.java`, `BookingServiceTest.java` (mới), `BookingControllerTest.java` (mới), `submission.md` (mục 7) | Agent chạy `./gradlew test --no-daemon` trên Linux với JDK 17 tạm (Temurin 17.0.13), trên bản sao thư mục `backend/` vì môi trường agent không được xóa file trong thư mục dự án: **BUILD SUCCESSFUL, 39/39 test pass**. Kiểm chéo: khôi phục điều kiện lọc ngày cũ thì F01, F03, F07 fail. API live **chưa chạy** (agent không truy cập được localhost của người làm bài). Chờ AI-0 review; người làm bài chạy lại `.\gradlew.bat test` trên Windows. Chưa commit. |
| 14:10 | T1 – sửa sau review | Review phát hiện `parseMinNights` giới hạn độ dài 1–10 ký tự (không có trong Specification §5.1.1). Sửa: chỉ kiểm `^[0-9]+$`, parse `long` (tràn `long` → 400), phạm vi [1, `Integer.MAX_VALUE`]. Thêm test: `03` → 3; `00000000001` → 1; `2147483647` hợp lệ; `2147483648`, `99999999999`, `99999999999999999999`, `+3`, `3.5`, `abc`, chuỗi rỗng → 400 kèm đúng thông điệp. | `BookingService.java`, `BookingServiceTest.java`, `submission.md` (mục 7) | Agent chạy `./gradlew test --no-daemon` (JDK 17, bản sao `backend/`): **BUILD SUCCESSFUL, 49/49 test pass**. Chờ review. Chưa commit. |
| 14:20 | T2 – Frontend 4.1 | Người làm bài giao agent làm liên tiếp T2–T9 và cho phép agent tự commit sau mỗi Task. T2: `bookingsApi.js` thêm `minNights` vào `fetchBookings` (chỉ gửi khi khác rỗng) và `checkInBooking(id)`; `App.jsx` thêm ô "Số đêm tối thiểu" (`type=number`, min 1, step 1), cột "Thao tác" với nút "Nhận phòng" cho đơn `BOOKED`, state `busyId` khóa nút khi đang gửi ("Đang xử lý..."), thông báo tiếng Việt "Đã nhận phòng đơn #id" / "Nhận phòng thất bại: …" / "Không thể tải danh sách: …", làm mới danh sách sau khi nhận phòng thành công. | `frontend/src/api/bookingsApi.js`, `frontend/src/App.jsx`, `submission.md` (mục 7) | Agent chạy `npm ci` + `npm run build` trên bản sao `frontend/`: build thành công. Kiểm tra UI trên trình duyệt (FE01, FE02, FE04, REG07) **chưa chạy** vì agent không có Backend + MySQL; FE03 để sau L1 (P-02). Agent commit theo ủy quyền. |
| 14:35 | T3 – Backend 4.2 | Thêm entity `BookingDateChange` (bảng `booking_date_changes`, FK `fk_date_changes_booking` → `bookings(id)`), `BookingDateChangeRepository`, DTO `ChangeDateRequest`, `DateChangeResponse` (phẳng, không nhúng Booking). `BookingService`: `changeFee` (0/10/25%, số nguyên `long`, làm tròn nửa lên), `hasConflict` có tham số loại trừ chính đơn, `changeCheckInDate` (`@Transactional`, đúng thứ tự 10 bước Specification §5.2; số ngày báo trước tính từ ngày nhận phòng cũ; `changeFee` cộng một lần; lưu 1 dòng lịch sử), `getDateChanges`. API `POST /api/bookings/{id}/change-date` → `{booking, fee, history}`, `GET /api/bookings/{id}/date-changes` → `{history}`. Thêm 38 test service (CD01–CD25, CD27, CD28, DB02, DB03, biên phí) và 3 test controller. | `model/BookingDateChange.java`, `repository/BookingDateChangeRepository.java`, `dto/ChangeDateRequest.java`, `dto/DateChangeResponse.java` (mới); `BookingService.java`, `BookingController.java`, 2 file test, `submission.md` (mục 7) | `./gradlew test` (JDK 17, bản sao): **BUILD SUCCESSFUL, 80/80 pass**. Sinh DDL bằng `MySQLDialect` (test tạm ngoài dự án): bảng đúng 7 cột + FK như §7.2. DB01 live (Hibernate tạo bảng trên MySQL thật), CD26 (restart) **chưa chạy** – chờ người làm bài / L1. Agent commit theo ủy quyền. |
| 14:45 | T4 – Frontend 4.2 | `bookingsApi.js`: `changeBookingDate(id, newCheckInDate)`, `fetchDateChanges(id)`. `App.jsx`: nút "Đổi ngày" (đơn `BOOKED`) mở khung chọn "Ngày nhận phòng mới" + "Xác nhận"; thành công báo "Đã đổi ngày đơn #id. Phí đổi: …", hiển thị lịch sử trả về và làm mới danh sách; lỗi báo "Đổi ngày thất bại: …". Nút "Lịch sử" (mọi đơn) luôn gọi Backend, hiển thị bảng Ngày cũ / Ngày mới / Báo trước / Phí / Ngày thực hiện hoặc "Chưa có lần đổi ngày nào". Nút bị khóa khi đang xử lý. | `frontend/src/api/bookingsApi.js`, `frontend/src/App.jsx`, `submission.md` (mục 7) | `npm run build` (bản sao): thành công. Kiểm UI trên trình duyệt chưa chạy (cần Backend + MySQL); FE05/FE06 thành công để sau L1 (UI-3, UI-4). Agent commit theo ủy quyền. |
| 14:55 | T5 – Backend hủy đơn | `BookingService`: `penaltyNights` (≥ 7 ngày: 0; 3–6: 1; 0–2: 2; không vượt số đêm), `cancel` (`@Transactional`; 404 → 409 trạng thái → 409 đã qua ngày nhận phòng; `cancelFee = đêm phạt × nightlyRate`, `refundAmount = roomCharge − cancelFee`, `cancelledDate = TODAY`, `CANCELLED`; không đụng `changeFee`). API `POST /api/bookings/{id}/cancel` → `{booking}`. Thêm 19 test (CX01–CX16, CX18, DB04, bậc phạt). | `BookingService.java`, `BookingController.java`, `BookingServiceTest.java`, `submission.md` (mục 7) | `./gradlew test` (JDK 17, bản sao): **BUILD SUCCESSFUL, 99/99 pass**. Kiểm live các ca lỗi chưa chạy (cần Backend của người làm bài). Agent commit theo ủy quyền. |
| 15:05 | T6 – Backend đổi phòng cùng hạng | DTO `ChangeRoomRequest` giữ `targetRoomId` dạng `JsonNode` (không để Jackson tự chuyển kiểu). `BookingService.changeRoom` (`@Transactional`) theo đúng QĐ6: thiếu/`null` → 400 `targetRoomId is required`; không phải JSON integer hoặc vượt `Long` → 400 `targetRoomId must be an integer`; 404 đơn → 409 trạng thái → 409 đã qua ngày nhận phòng → 404 phòng đích → 409 cùng phòng → 409 khác hạng → 409 trùng lịch (`BOOKED`/`CHECKED_IN`). Chỉ đổi `room`; giá, ngày, `changeCount`, `changeFee` giữ nguyên; không ghi lịch sử (QĐ7). API `POST /api/bookings/{id}/change-room` → `{booking}`. Test: 27 service (CR01–CR28 trừ CR19, CR23; CX17; DB05) và 10 controller (body đi qua Jackson thật và Service thật: `{}`, thiếu body, `null`, `"abc"`, `"3"`, `3.5`, `3.0`, `9223372036854775808`, JSON hỏng, số nguyên hợp lệ). | `dto/ChangeRoomRequest.java` (mới), `BookingService.java`, `BookingController.java`, 2 file test, `submission.md` (mục 7) | `./gradlew test` (JDK 17, bản sao): **BUILD SUCCESSFUL, 136/136 pass**. CR23 (restart) để Sequence C. Agent commit theo ủy quyền. |
| 15:15 | T7 – Backend báo cáo ngày | `ReportController` (`GET /api/reports/daily?date=`) gọi `BookingService.dailyReport`: `date` thiếu/rỗng/sai → 400; đơn có khách đêm D = không `CANCELLED` và `checkInDate <= D < checkOutDate`; `occupiedRooms` đếm phòng DISTINCT; `occupancyRate = (occupied×200 + total) / (2×total)` (làm tròn nửa lên, `total = 0` → 0); `roomRevenue` = tổng `nightlyRate`; `cancellationFees` = tổng `cancelFee` đơn `CANCELLED` có `cancelledDate = D`; khóa JSON theo thứ tự Specification. Thêm 11 test (RP01–RP10, tổng phòng 0); bổ sung dữ liệu test cho 3 đơn hủy mẫu (`cancelFee`, `refundAmount`, `cancelledDate` như `init.sql`) sau khi RP02, RP03 fail do dữ liệu test thiếu. | `controller/ReportController.java` (mới), `BookingService.java`, `BookingServiceTest.java`, `submission.md` (mục 7) | `./gradlew test` (JDK 17, bản sao): lần 1 fail 2 test vì dữ liệu test thiếu; sau khi sửa dữ liệu test: **BUILD SUCCESSFUL, 147/147 pass**. Agent commit theo ủy quyền. |
| 15:25 | T8 – Frontend 4.3 | `bookingsApi.js`: `cancelBooking`, `changeBookingRoom` (gửi `targetRoomId` dạng số), `fetchDailyReport`. `App.jsx`: nút "Huỷ" có `window.confirm`, báo "Đã huỷ đơn #id. Tiền phạt: …, tiền hoàn: …"; nút "Đổi phòng" mở khung chọn phòng chỉ gồm phòng cùng hạng, khác phòng hiện tại (Backend vẫn kiểm tra), báo "Đã chuyển đơn #id sang …"; bảng thêm cột "Tiền phạt", "Tiền hoàn" (hiển thị cho đơn đã hủy); card "Báo cáo theo ngày" (ô ngày + "Xem báo cáo", hiển thị số phòng có khách / tổng, công suất %, doanh thu phòng, tiền phạt hủy); khóa nút khi đang xử lý; lỗi báo tiếng Việt kèm thông điệp Backend; làm mới danh sách và báo cáo đang mở sau mỗi thao tác. | `frontend/src/api/bookingsApi.js`, `frontend/src/App.jsx`, `submission.md` (mục 7) | `npm run build` (bản sao): thành công. Kiểm UI trên trình duyệt chưa chạy; FE09 cần Backend ở S0, FE07/FE08 để sau L1 (UI-5, UI-1). Agent commit theo ủy quyền. |
| 15:35 | T9 – Phản biện `sample-agent.diff` | Đọc nguyên bản toàn bộ 347 dòng diff (file không đổi so với commit Starter Kit). Đối chiếu từng thay đổi với Specification, chọn 3 lỗi nghiệp vụ độc lập, mỗi lỗi chứng minh bằng dữ liệu S0: (1) số ngày báo trước tính ngược chiều → phí luôn 25%; (2) `changeFee` cộng hai lần; (3) kiểm tra trùng lịch tính cả đơn `CANCELLED`. Ghi vào mục 5 đủ 3 cột (đoạn mã nguyên văn, hậu quả với đơn/ngày/số tiền cụ thể, cách sửa kèm AC kiểm chứng). Nghi vấn khác không đưa vào bảng (báo cáo riêng cho người làm bài). | `submission.md` (mục 5, mục 7) | Không sửa `sample-agent.diff`. Số liệu hậu quả tính tay theo code trong diff, chưa chạy code của diff. Agent commit theo ủy quyền. |

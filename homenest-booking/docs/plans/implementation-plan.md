# Implementation Plan – HomeNest Booking (AIDD Hackathon 01 – Đề 10)

- **Phiên bản:** 1.1 (Đã review)
- **Ngày lập:** 2026-12-18
- **Căn cứ** (đường dẫn tính từ Git root `starter-kit/`):
  - Quy ước agent: `homenest-booking/AGENTS.md` (giữ nguyên vị trí, không di chuyển, không tạo bản sao).
  - Specification: `homenest-booking/docs/specs/homenest-booking.md`, commit `507232c`. Đã xác minh trực tiếp từ commit: 138 AC, không trùng ID, đủ AC-CR01 – AC-CR28.
  - Plan này: `homenest-booking/docs/plans/implementation-plan.md`.
- **Nguyên tắc:** Specification quyết định hệ thống phải làm gì; Plan này quyết định làm theo thứ tự nào, sửa file nào, kiểm chứng ra sao. Plan không thay đổi quy tắc nghiệp vụ. Nếu thực hiện Task phát hiện mâu thuẫn với Specification, agent dừng lại và báo cáo, không tự sửa Specification.

---

## 1. Nguyên tắc thực hiện

1. Mỗi lần chỉ thực hiện **một Task** do người dùng giao. Xong Task thì dừng, báo cáo theo `AGENTS.md` §9, chờ review. Agent không commit, không tự chuyển Task.
2. Chỉ sửa các file được liệt kê ở mục "File được phép sửa/tạo" của Task. Cần sửa thêm file khác → dừng và hỏi.
3. Giữ phân lớp hiện tại: Controller (HTTP) → Service (nghiệp vụ, `@Transactional`) → Repository. DTO cho request/response mới. Lỗi qua `ApiException` + `GlobalExceptionHandler`.
4. Không thêm dependency. Test dùng JUnit 5, Mockito, MockMvc có sẵn trong `spring-boot-starter-test`. Test **không cần MySQL**.
5. Không hardcode ID, tên phòng, giá, ngày, tên khách mẫu trong mã ứng dụng. `TODAY` luôn lấy từ `BookingService.getToday()`.
6. Không sửa `database/init.sql`, `.env`, `sample-agent.diff`, `HOMENEST_TODAY`, port 8080/5173. Không chạy `init.sql`.
7. Mỗi Task kết thúc bằng: test Backend toàn bộ (không chỉ test mới), build Frontend nếu Task chạm Frontend, `git diff --stat`, cập nhật nhật ký `submission.md` mục 7.
8. Quy tắc sửa `submission.md`:
   - T0–T8: **chỉ** được sửa mục 7 (nhật ký). Không sửa thông tin đầu phiếu, mục 1–6.
   - T9: thêm mục 5. T10: thêm mục 2, 3, 4. T11: mục 1, mục 6 và các dòng thông tin đầu phiếu (Link repository, Phiên bản Java/Node.js).
   - Mọi Task đều được ghi thêm mục 7.

### 1.1. Chính sách dữ liệu MySQL trong lúc phát triển

- Bằng chứng nộp bài lấy từ **bộ chạy L1** (Specification §10.2), bắt buộc bắt đầu từ dữ liệu mẫu ban đầu (S0).
- Trong Task 1–8, kiểm tra live **ưu tiên** các request chỉ đọc và các ca lỗi (không thay đổi dữ liệu). Ca thành công làm thay đổi dữ liệu được kiểm bằng unit test.
- Nếu trong lúc phát triển có thao tác làm thay đổi dữ liệu (kể cả thử trên giao diện), agent ghi lại trong báo cáo Task. Trước Task 10, **người dùng tự quyết định và tự reset** DB về S0 bằng `init.sql`; agent không chạy.
- Bảng `booking_date_changes` do Hibernate tạo khi Backend khởi động (D-01). Việc tạo bảng không xóa dữ liệu.

### 1.2. Môi trường chạy lệnh

- Lệnh chuẩn chạy trên máy người dùng (Windows PowerShell), theo `AGENTS.md` §8.
- **P-03 (đã chốt):** với mỗi Task Backend, agent **bắt buộc thử** chạy `./gradlew test` (và `npm run build` với Task Frontend) trong môi trường có quyền truy cập thư mục dự án. Nếu thất bại do môi trường/mạng (không tải được Gradle distribution hoặc dependency), agent báo nguyên văn lỗi và yêu cầu người dùng chạy `.\gradlew.bat test` trên Windows. Dù agent chạy được, người dùng vẫn tự chạy lại test khi review Task Backend.
- Agent **không** truy cập được Backend đang chạy trên `localhost` của máy người dùng. Mọi lệnh `curl.exe` gọi API do người dùng chạy và dán kết quả.
- Trong PowerShell dùng `curl.exe` (không dùng alias `curl`). Ví dụ gửi JSON: `curl.exe -s -X POST http://localhost:8080/api/bookings/5/change-room -H "Content-Type: application/json" -d '{\"targetRoomId\":3}'`.

---

## 2. Tổng quan Task

| Task | Tên | Lớp | AC phụ trách | Phụ thuộc | Commit đề xuất |
|---|---|---|---|---|---|
| T0 | Baseline môi trường | — | (đo hiện trạng) | — | không commit (chỉ cập nhật `submission.md` nếu cần) |
| T1 | 4.1 Backend: lọc + nhận phòng + lỗi path id | BE | F01–F17, CI01–CI10, ERR01–ERR02, REG01–REG06, REG08 | T0 | `feat(4.1): loc minNights, sua loc ngay, API nhan phong` |
| T2 | 4.1 Frontend: ô số đêm + nút Nhận phòng | FE | FE01–FE04, FE10, FE11, FE12, REG07 | T1 | `feat(4.1-fe): o so dem toi thieu, nut nhan phong` |
| T3 | 4.2 Backend: đổi ngày + lịch sử MySQL | BE + DB | CD01–CD28, DB01–DB03 | T1 | `feat(4.2): doi ngay nhan phong, phi va lich su` |
| T4 | 4.2 Frontend: Đổi ngày + Lịch sử | FE | FE05, FE06 | T2, T3 | `feat(4.2-fe): doi ngay va xem lich su` |
| T5 | 4.3 Backend: hủy đơn | BE | CX01–CX16, CX18, DB04 | T1, T3 | `feat(4.3): huy don, phi phat va tien hoan` |
| T6 | 4.3 Backend: đổi phòng cùng hạng | BE | CR01–CR28, CX17, DB05 | T1, T3, T5 | `feat(4.3): doi phong cung hang theo QD1-QD7` |
| T7 | 4.3 Backend: báo cáo ngày | BE | RP01–RP10 | T5 | `feat(4.3): bao cao theo ngay` |
| T8 | 4.3 Frontend: Hủy, Đổi phòng, Báo cáo | FE | FE07, FE08, FE09 | T2, T5, T6, T7 | `feat(4.3-fe): huy don, doi phong, bao cao` |
| T9 | Phản biện `sample-agent.diff` | Tài liệu | DL-01 | — (có thể làm sau T3) | `docs: phan bien sample-agent.diff` |
| T10 | Chạy L1 và ghi bằng chứng | Tài liệu | DL-02, DL-03, DL-04 (xác nhận live toàn bộ AC trong L1) | T1–T8, DB ở S0 | `docs: bang chung chay that 4.1-4.3` |
| T11 | Final QA và bàn giao | Tài liệu | DL-05–DL-11, toàn bộ AC | T10 | `docs: final QA va submission` |

Tổng AC: 17 F + 10 CI + 28 CD + 18 CX + 28 CR + 10 RP + 5 DB + 12 FE + 8 REG + 2 ERR = **138**, mỗi AC thuộc đúng một Task "chủ quản" (mục 5). Số commit tiến độ dự kiến: **11** (T1–T8: 8, T9: 1, T10: 1, T11: 1; T0 không commit), thỏa ≥ 3 theo DL-09. Chưa tính các commit tài liệu của chặng chuẩn bị (`507232c` và commit Plan).

---

## 3. Task chi tiết

### T0 – Baseline môi trường (không sửa mã)

**Mục tiêu:** xác nhận Starter Kit chạy được trước khi sửa, ghi phiên bản Java/Node.

**File được phép sửa:** `submission.md` (chỉ mục 7). Không commit.

**Các bước (người dùng chạy, dán kết quả):**

| # | Run (PowerShell) | Expected |
|---|---|---|
| 1 | `java -version`; `node -v`; `npm -v` | Java 17+, Node có phiên bản; ghi vào nhật ký `submission.md` mục 7 (dòng thông tin đầu phiếu điền ở T11) |
| 2 | `cd homenest-booking/backend; .\gradlew.bat test` | `BUILD SUCCESSFUL` (chưa có test → task test `NO-SOURCE`) |
| 3 | `.\gradlew.bat bootRun` (cửa sổ riêng) | Log `Started HomeNestApplication`, port 8080 |
| 4 | `curl.exe -s http://localhost:8080/api/health` | `{"ok":true,"today":"2026-12-18"}` |
| 5 | `curl.exe -s "http://localhost:8080/api/bookings?date=2026-12-18"` | Hiện trạng lỗi GAP-01: chỉ đơn 3 và 14 (thiếu đơn 1). Ghi lại để so sánh sau T1. |
| 6 | `cd ../frontend; npm ci; npm run build` | Build thành công |

**Điểm dừng:** nếu bước 2–4 lỗi (DB chưa tạo, sai mật khẩu `.env`), dừng và xử lý môi trường với người dùng trước khi vào T1. Agent không sửa `.env`.

---

### T1 – 4.1 Backend: lọc danh sách, nhận phòng, lỗi path id

**Spec:** §5.1, §6.1, §6.2, §6.9; GAP-01, GAP-02, GAP-03.

**File được phép sửa/tạo:**
- `backend/src/main/java/com/homenest/service/BookingService.java`
- `backend/src/main/java/com/homenest/controller/BookingController.java`
- `backend/src/main/java/com/homenest/exception/GlobalExceptionHandler.java`
- Tạo `backend/src/test/java/com/homenest/service/BookingServiceTest.java`
- Tạo `backend/src/test/java/com/homenest/controller/BookingControllerTest.java`
- `submission.md` (chỉ mục 7)

**Thay đổi chính:**
1. `listBookings(status, date, minNights)`:
   - Sửa điều kiện ngày thành `!checkInDate.isAfter(D) && checkOutDate.isAfter(D)` (BR-03).
   - Thêm parse `minNights`: `null` → bỏ qua; có tham số thì phải khớp `^[0-9]+$`, parse `long`, nằm trong `[1, Integer.MAX_VALUE]`, ngược lại 400 `minNights must be an integer >= 1` (chuỗi rỗng cũng 400 – giả định A-01).
   - Thứ tự kiểm tra: `status` → `date` → `minNights`; lọc AND; giữ sắp xếp theo id.
2. Helper `findBookingOrThrow(Long id)` → 404 `Booking not found`, dùng lại cho T3, T5, T6.
3. `checkIn(Long id)` `@Transactional`: thứ tự kiểm tra theo bảng §5.1.2 (404 → 409 trạng thái → 409 chưa tới ngày → 409 đã qua ngày trả phòng); chỉ đổi `status`.
4. Controller: thêm `@RequestParam(required = false) String minNights`; thêm `POST /api/bookings/{id}/check-in` → `{"booking": ...}`.
5. `GlobalExceptionHandler`: xử lý `MethodArgumentTypeMismatchException` → 400 `{"error":"Invalid booking id"}` (GAP-02).

**Test tự động:**
- `BookingServiceTest` (Mockito, mock `BookingRepository`, `RoomRepository`; `TODAY = "2026-12-18"` qua constructor; dữ liệu test dựng lại tương đương S0 trong một helper của test – không phải mã ứng dụng): F01–F14, F15–F17, CI01–CI07, CI09, CI10.
- `BookingControllerTest` (`@WebMvcTest(BookingController.class)`, `@MockBean BookingService`): CI08 (path `abc` → 400 JSON), ERR01 (lỗi có dạng `{"error"}`), ERR02 (không chứa stack trace).

**Run / Expected:**

| Run | Expected |
|---|---|
| `.\gradlew.bat test` | `BUILD SUCCESSFUL`, toàn bộ test pass |
| `.\gradlew.bat bootRun`, rồi `curl.exe -s "http://localhost:8080/api/bookings?date=2026-12-18"` | đơn `[1, 3, 14]` (AC-F01) |
| `curl.exe -s "http://localhost:8080/api/bookings?status=BOOKED&date=2026-12-18&minNights=2"` | `[1, 14]` (AC-F07) |
| `curl.exe -s -i "http://localhost:8080/api/bookings?minNights=0"` | 400 `{"error":"minNights must be an integer >= 1"}` |
| `curl.exe -s -i -X POST http://localhost:8080/api/bookings/2/check-in` | 409 (AC-CI03), không đổi dữ liệu |
| `curl.exe -s -i -X POST http://localhost:8080/api/bookings/9999/check-in` | 404 |
| `curl.exe -s -i -X POST http://localhost:8080/api/bookings/abc/check-in` | 400 JSON |
| `curl.exe -s http://localhost:8080/api/rooms`; `GET /api/bookings`; `GET /api/bookings?status=CANCELLED` | 8 phòng; 21 đơn; `[11, 19, 21]` (REG02, F17, REG06) |

**Không kiểm live:** check-in thành công (đã có unit test; để dành S0 cho L1).

**Rủi ro:** đổi chữ ký `listBookings` làm hỏng controller → sửa cùng Task. Frontend hiện tại không gửi `minNights` nên vẫn tương thích.

---

### T2 – 4.1 Frontend: ô số đêm tối thiểu, nút Nhận phòng

**Spec:** §8.1, §8.2, §8.3 (dòng Nhận phòng), §8.5.

**File được phép sửa:** `frontend/src/api/bookingsApi.js`, `frontend/src/App.jsx`, `frontend/src/styles.css` (chỉ khi cần style nhỏ), `submission.md` (chỉ mục 7).

**Thay đổi chính:**
1. `fetchBookings({status, date, minNights})`: chỉ đặt `minNights` khi khác rỗng. Thêm `checkInBooking(id)`.
2. `filters` thêm `minNights`; ô `<input type="number" min="1" step="1">` nhãn "Số đêm tối thiểu" trong `filter-row`.
3. Bảng thêm cột "Thao tác"; nút "Nhận phòng" cho đơn `BOOKED`.
4. State `busyId` (hoặc tương đương): khi đang gửi request của một đơn, các nút của đơn đó `disabled`.
5. Thông báo: thành công `Đã nhận phòng đơn #<id>`; lỗi `Nhận phòng thất bại: <error>`, `Không thể lọc danh sách: <error>`. Sau thành công gọi `refreshList()`.

**Run / Expected:**

| Run | Expected |
|---|---|
| `cd frontend; npm run build` | thành công (AC-FE12) |
| `npm run dev`, mở `http://localhost:5173`, nhập Số đêm tối thiểu = 3 | bảng 8 đơn như AC-F04 (AC-FE01) |
| Nhập 0 | banner lỗi tiếng Việt kèm thông điệp Backend (AC-FE02) |
| Bấm Nhận phòng đơn 2 | banner lỗi, trạng thái giữ "Đã đặt" (AC-FE04) |
| Tạo đơn bằng form, lọc trạng thái | vẫn hoạt động (AC-REG07) |

**Không kiểm trong T2 (P-02):** AC-FE03 (nhận phòng thành công trên UI) làm thay đổi dữ liệu → kiểm sau L1 ở T10, bước UI-2.

---

### T3 – 4.2 Backend: đổi ngày nhận phòng, phí, lịch sử MySQL

**Spec:** §5.2, §6.3, §6.4, §7.2, §7.3; BR-08, BR-09, BR-13.

**File được phép sửa/tạo:**
- Tạo `model/BookingDateChange.java` (entity bảng `booking_date_changes`, `@ManyToOne` tới `Booking`, `@JoinColumn(name = "booking_id", nullable = false)`)
- Tạo `repository/BookingDateChangeRepository.java` (`findByBookingIdOrderByIdAsc`)
- Tạo `dto/ChangeDateRequest.java` (`String newCheckInDate`)
- Tạo `dto/DateChangeResponse.java` (phẳng: `id, bookingId, oldCheckInDate, newCheckInDate, noticeDays, fee, changedDate`)
- Sửa `service/BookingService.java`, `controller/BookingController.java`
- Sửa/thêm test trong `BookingServiceTest.java`, `BookingControllerTest.java`
- `submission.md` (chỉ mục 7)

**Thay đổi chính:**
1. Hàm thuần `changeFee(int roomCharge, long noticeDays)`: `>= 7` → 0; `3–6` → 10%; `0–2` → 25%; tính bằng `long`: `(roomCharge * p + 50) / 100`. Không dùng `double`.
2. `hasConflict` thêm biến thể loại trừ một booking id (chỉ xét `ACTIVE_STATUSES`, bỏ qua chính đơn đang đổi). `createBooking` giữ hành vi cũ.
3. `changeCheckInDate(id, request)` `@Transactional`, đúng thứ tự 10 bước ở §5.2: input (400) → `newCheckInDate < TODAY` (400) → 404 → 409 trạng thái → 409 đã qua ngày nhận phòng → 409 đủ 2 lần → 400 trùng ngày hiện tại → 409 trùng lịch.
   - `notice = DAYS.between(TODAY, checkInDate hiện tại)` (tính **trước** khi cập nhật).
   - Cập nhật `checkInDate`, `checkOutDate = new + nights`, `changeCount + 1`, `changeFee + fee` (**cộng đúng một lần**); lưu một `BookingDateChange` (`changedDate = TODAY`).
4. `getDateChanges(id)`: 404 nếu không có đơn; trả danh sách DTO theo id tăng dần.
5. Controller: `POST /api/bookings/{id}/change-date` → `{"booking", "fee", "history"}`; `GET /api/bookings/{id}/date-changes` → `{"history"}`. Body `required = false` để tự trả 400 khi thiếu.

**Điểm dễ sai cần tránh** (căn cứ Specification BR-05, BR-07, BR-08, BR-09, không phải kết luận về `sample-agent.diff`): số ngày báo trước phải là `DAYS.between(TODAY, checkInDate hiện tại)` (không đảo chiều); `changeFee` chỉ cộng một lần mỗi lần đổi; kiểm tra trùng lịch chỉ với đơn `BOOKED`/`CHECKED_IN` và bỏ qua chính đơn đang đổi; tính phí bằng số nguyên `long`, không dùng `double`.

**Test tự động:** CD01–CD25, CD27, CD28 bằng `BookingServiceTest` (mock repository; với CD13 test chuỗi 3 lần đổi trên cùng đối tượng); CD14–CD16, CD23 kiểm thêm qua `BookingControllerTest`; DB02, DB03 kiểm bằng `verify(save)` / `verify(never())` trên repository lịch sử.

**Run / Expected:**

| Run | Expected |
|---|---|
| `.\gradlew.bat test` | toàn bộ pass |
| `bootRun`, kiểm tra MySQL: `SHOW TABLES; DESCRIBE booking_date_changes; SELECT COUNT(*) FROM rooms; SELECT COUNT(*) FROM bookings;` | có bảng mới, FK tới `bookings`; 8 và 21 dòng (AC-DB01) |
| `GET /api/bookings/5/date-changes` | `{"history":[]}` (AC-CD24) |
| `POST /api/bookings/7/change-date` body `{"newCheckInDate":"2026-12-23"}` | 409, không thêm dòng lịch sử (AC-CD09) |
| `POST /api/bookings/9/change-date` body `{"newCheckInDate":"2026-12-26"}` | 409 (AC-CD12) |
| `POST /api/bookings/5/change-date` body `{"newCheckInDate":"2026-02-30"}` | 400 (AC-CD15) |

**Không kiểm live:** CD01–CD08, CD10, CD11, CD13 thành công và CD26 (restart) → để dành cho L1 (T10).

---

### T4 – 4.2 Frontend: Đổi ngày và Lịch sử

**Spec:** §8.1, §8.3 (Đổi ngày, Lịch sử), §8.5.

**File được phép sửa:** `bookingsApi.js`, `App.jsx`, `styles.css`, `submission.md` (chỉ mục 7).

**Thay đổi chính:**
1. API: `changeBookingDate(id, newCheckInDate)`, `fetchDateChanges(id)`.
2. State khung thao tác, ví dụ `panel = {type: "date" | "history", bookingId}`; khung hiển thị dưới bảng.
3. Đổi ngày: `<input type="date">` "Ngày nhận phòng mới" + "Xác nhận". Thành công: banner `Đã đổi ngày đơn #<id>. Phí đổi: <fee>`, hiển thị `history` trả về, `refreshList()`.
4. Lịch sử: bảng Ngày cũ, Ngày mới, Báo trước (ngày), Phí, Ngày thực hiện; rỗng → "Chưa có lần đổi ngày nào". Luôn gọi Backend, không cache.

**Run / Expected:** `npm run build` thành công; UI: xem lịch sử đơn 5 → "Chưa có lần đổi ngày nào"; đổi ngày đơn 7 sang 2026-12-23 → banner lỗi, dữ liệu không đổi. AC-FE05/FE06 thành công (làm thay đổi dữ liệu) kiểm sau L1 ở T10, bước UI-3, UI-4 (P-02).

---

### T5 – 4.3 Backend: hủy đơn

**Spec:** §5.3, §6.5; BR-12.

**File được phép sửa:** `BookingService.java`, `BookingController.java`, test tương ứng, `submission.md` (chỉ mục 7).

**Thay đổi chính:**
1. Hàm thuần `penaltyNights(long notice, long nights)`: `>= 7` → 0; `3–6` → 1; `0–2` → 2; sau đó `min(..., nights)`.
2. `cancel(id)` `@Transactional`: 404 → 409 trạng thái → 409 `checkInDate < TODAY`; `cancelFee = penaltyNights × nightlyRate` (`long` rồi ép `int`); `refundAmount = roomCharge − cancelFee`; `cancelledDate = TODAY`; `status = CANCELLED`; không động vào `changeFee`.
3. Controller `POST /api/bookings/{id}/cancel` → `{"booking"}`.

**Test tự động:** CX01–CX16, CX18 (CX15, CX16 gọi `checkIn`, `changeCheckInDate` trên đơn đã hủy → 409; CX18 kiểm `hasConflict` bỏ qua đơn `CANCELLED` khi tạo đơn); DB04 (chỉ 4 trường thay đổi).

**Run / Expected:** test pass; live chỉ ca lỗi: hủy đơn 3 → 409, đơn 14 → 409, đơn 9999 → 404.

---

### T6 – 4.3 Backend: đổi phòng cùng hạng (QĐ1–QĐ7)

**Spec:** §5.4, §6.6, §11.

**File được phép sửa/tạo:** tạo `dto/ChangeRoomRequest.java`; sửa `BookingService.java`, `BookingController.java`; test tương ứng; `submission.md` (chỉ mục 7).

**Thay đổi chính:**
1. `ChangeRoomRequest.targetRoomId` khai báo kiểu `JsonNode` để nhận token gốc, **không** để Jackson tự chuyển kiểu.
2. Kiểm tra kiểu ở Service (bước 1 QĐ6): `null`/`NullNode` → 400 `targetRoomId is required`; không phải `isIntegralNumber()` (chuỗi, `3.5`, `3.0`) → 400 `targetRoomId must be an integer`; `!canConvertToLong()` (vượt `Long`) → 400.
3. `changeRoom(id, request)` `@Transactional`, đúng thứ tự QĐ6: 404 đơn → 409 trạng thái → 409 `checkInDate < TODAY` → 404 phòng đích (`0`, `-1` rơi vào đây) → 409 cùng phòng → 409 khác hạng → 409 trùng lịch (`hasConflict` hiện có với phòng đích, chỉ `BOOKED`/`CHECKED_IN`).
4. Chỉ `booking.setRoom(target)`. Không đổi `nightlyRate`, `roomCharge`, ngày, `changeCount`, `changeFee`. Không ghi lịch sử (QĐ7).
5. Controller `POST /api/bookings/{id}/change-room` → `{"booking"}`.

**Test tự động:**
- `BookingControllerTest` (đi qua Jackson thật): CR14–CR19, CR25, CR26.
- `BookingServiceTest`: CR01–CR13, CR20–CR22, CR24, CR27, CR28; CX17 (đổi phòng đơn đã hủy → 409); DB05 (không có repository/entity lịch sử đổi phòng; `verify` chỉ `save(booking)`).
- CR23 (restart) chỉ kiểm live (Sequence C, §10.3 Specification).

**Run / Expected:** test pass; live chỉ ca lỗi: CR01, CR05, CR10, CR13, CR16, CR17, CR25–CR28 → đúng mã như Specification, dữ liệu không đổi.

---

### T7 – 4.3 Backend: báo cáo theo ngày

**Spec:** §5.5, §6.7.

**File được phép sửa/tạo:** tạo `controller/ReportController.java` (`@RequestMapping("/api/reports")`, gọi Service như `RoomController`); sửa `BookingService.java` (thêm `dailyReport(String date)`); test tương ứng; `submission.md` (chỉ mục 7).

**Thay đổi chính:**
1. `dailyReport(date)`: `date` null/rỗng/sai → 400 (dùng `parseStrictDate`).
2. `occupied` = đơn không `CANCELLED` có `checkInDate <= D < checkOutDate`; `occupiedRooms` = số `room.id` distinct; `totalRooms = roomRepository.count()`; `occupancyRate = (occupied * 200 + total) / (2 * total)` (`long`), `total = 0` → 0; `roomRevenue` = tổng `nightlyRate` (`long`); `cancellationFees` = tổng `cancelFee` của đơn `CANCELLED` có `cancelledDate = D`.
3. Response giữ thứ tự khóa: `date, totalRooms, occupiedRooms, occupancyRate, roomRevenue, cancellationFees`.

**Test tự động:** RP01–RP09 (S0 dựng lại trong test), RP05 (hai đơn cùng phòng), RP10 (đơn hủy hôm nay được cộng).

**Run / Expected:**

| Run | Expected |
|---|---|
| `curl.exe -s "http://localhost:8080/api/reports/daily?date=2026-12-18"` | `occupiedRooms 3, occupancyRate 38, roomRevenue 2200000, cancellationFees 0` (RP01) |
| `?date=2026-12-10` | `1, 13, 800000, 850000` (RP03) |
| không có `date`; `date=2026-13-01` | 400 |

(Các con số chỉ đúng khi DB còn ở S0.)

---

### T8 – 4.3 Frontend: Hủy, Đổi phòng, Báo cáo

**Spec:** §8.3 (Huỷ, Đổi phòng), §8.4, §8.5.

**File được phép sửa:** `bookingsApi.js`, `App.jsx`, `styles.css`, `submission.md` (chỉ mục 7).

**Thay đổi chính:**
1. API: `cancelBooking(id)`, `changeBookingRoom(id, targetRoomId)` (gửi số `Number(...)`), `fetchDailyReport(date)`.
2. Huỷ: `window.confirm`; thành công banner `Đã huỷ đơn #<id>. Tiền phạt: …, tiền hoàn: …`.
3. Đổi phòng: `<select>` lọc từ `rooms` đã tải: cùng `roomType`, khác phòng hiện tại (Backend vẫn kiểm tra).
4. Bảng thêm cột "Tiền phạt", "Tiền hoàn".
5. Card "Báo cáo theo ngày": ô ngày + "Xem báo cáo"; hiển thị `occupiedRooms/totalRooms`, `occupancyRate`%, doanh thu, tiền phạt hủy.

**Run / Expected:** `npm run build`; UI báo cáo 2026-12-18 hiển thị 3/8, 38%, 2.200.000 VND, 0 VND (AC-FE09, khi DB ở S0); danh sách đổi phòng của đơn 5 chỉ gồm Room 101, 102, 104. FE07/FE08 thành công kiểm sau L1 ở T10, bước UI-5, UI-1 (P-02).

---

### T9 – Phản biện `sample-agent.diff` (DL-01)

**File được phép sửa:** `submission.md` mục 5 và mục 7. **Không sửa** `sample-agent.diff`.

**Các bước:**
1. Đọc **nguyên bản** toàn bộ `sample-agent.diff` (không dựa vào ghi chú trước đó, không mặc định điểm nào là lỗi).
2. Đối chiếu từng thay đổi với Specification và `AGENTS.md`, lập danh sách nghi vấn kèm căn cứ.
3. Chọn **đúng 3 lỗi nghiệp vụ độc lập** (sửa lỗi này không tự sửa lỗi kia), mỗi lỗi chứng minh được bằng dữ liệu S0.
4. Mỗi lỗi ghi đủ 3 cột: đoạn mã lỗi (trích nguyên văn từ diff), hậu quả khi chạy thật (đơn, ngày, số tiền cụ thể từ S0), cách sửa đúng theo Specification.
5. Không sửa file diff; không ghi các nghi vấn còn lại vào bảng nộp bài (có thể nêu trong báo cáo Task cho người dùng xem).

**Expected:** bảng `submission.md` mục 5 có đúng 3 dòng, đủ 3 cột; mỗi hậu quả tái hiện được bằng dữ liệu S0.

---

### T10 – Chạy bộ L1 và ghi bằng chứng (DL-02, DL-03, DL-04)

**Precondition bắt buộc:** T1–T8 xong và đã commit; **người dùng chủ động reset DB về S0** bằng `init.sql` và xác nhận với agent (agent không chạy `init.sql`, không bắt đầu T10 khi chưa có xác nhận này); Backend khởi động lại sau reset (để Hibernate tạo lại bảng `booking_date_changes` rỗng) với `HOMENEST_TODAY=2026-12-18`. Kiểm nhanh S0: `GET /api/bookings` trả 21 đơn, `GET /api/bookings/5/date-changes` trả `[]`.

**Các bước:**
1. Agent soạn **danh sách lệnh PowerShell/`curl.exe`** theo đúng thứ tự Pha 0 → Pha 1 → Pha 2 (L1-01 … L1-21) của Specification §10.2 (P-01: không tạo file script riêng). Người dùng chạy lần lượt, lưu nguyên văn output.
2. Đối chiếu từng kết quả với AC; lệch → dừng, mở lại Task liên quan, không sửa kết quả mong đợi để "cho khớp".
3. Kiểm UI các ca thành công (P-02) **sau khi L1 hoàn tất**, trên dữ liệu sau L1, đúng thứ tự:

| Bước | AC | Thao tác trên UI | Precondition (trạng thái sau L1, đã đối chiếu) | Kết quả mong đợi |
|---|---|---|---|---|
| UI-1 | FE08 | Đổi phòng đơn #1, chọn Room 101 | Đơn 1 `BOOKED`, Room 103, 12-18 → 12-20 (sau L1-14). Room 101 lúc này có X (12-26 → 12-27), Y (12-23 → 12-24), đơn 11 hủy, đơn 17 đã trả → trống 12-18 → 12-20. Danh sách chọn chỉ có Room 101, 102, 104 | Banner thành công; cột Phòng của đơn 1 = Room 101; tiền và ngày giữ nguyên |
| UI-2 | FE03 | Nhận phòng đơn #1 | Đơn 1 vẫn `BOOKED`, `checkInDate 2026-12-18 <= TODAY < 2026-12-20` | Banner `Đã nhận phòng đơn #1`; trạng thái "Đang ở" |
| UI-3 | FE05 | Đổi ngày đơn #5 sang 2027-01-02 | Đơn 5 `BOOKED`, Room 103, 12-30 → 2027-01-01, `changeCount 1` (sau L1-02); báo trước 12 ngày; Room 103 không có đơn giữ phòng 2027-01-02 → 01-04 | Banner phí 0 VND; đơn 5: 2027-01-02 → 2027-01-04, `changeCount 2` |
| UI-4 | FE06 | Xem lịch sử đơn #5, tải lại trang (F5), xem lại | Sau UI-3 | 2 dòng: 12-27 → 12-30 (báo trước 9, phí 0) và 12-30 → 2027-01-02 (báo trước 12, phí 0); vẫn đủ sau F5 |
| UI-5 | FE07 | Hủy đơn #2 (xác nhận hộp thoại) | Đơn 2 `BOOKED`, Room 102, 12-20 → 12-22, `roomCharge 900.000`, `changeFee 225.000` (sau L1-06); báo trước 2 ngày | Banner `Tiền phạt: 900.000 VND, tiền hoàn: 0 VND`; trạng thái "Đã huỷ"; `changeFee` vẫn 225.000 |

   Nếu precondition thực tế khác bảng trên (ví dụ L1 có bước lệch), dừng và báo cáo, không đổi thao tác cho khớp.
4. Ghi vào `submission.md` mục 2, 3, 4: lệnh + kết quả thật, gồm ca thành công và ca lỗi như phiếu yêu cầu (có lệnh gọi API đổi phòng cùng hạng); kết quả UI-1…UI-5 ghi vào mục tương ứng (UI-2 → mục 2; UI-3, UI-4 → mục 3; UI-1, UI-5 → mục 4).
5. Các ca S0-only và Sequence A/B/C (§10.3) chỉ chạy live nếu người dùng chủ động reset giữa các lần; nếu không, ghi rõ "kiểm bằng unit test".

---

### T11 – Final QA và bàn giao (DL-05 → DL-11)

| # | Run | Expected |
|---|---|---|
| 1 | `.\gradlew.bat test` | pass toàn bộ |
| 2 | `npm run build` | thành công |
| 3 | `git log --oneline` | commit đầu `9b0cb8d` (Starter Kit), ≥ 3 commit tiến độ |
| 4 | `git diff --stat 9b0cb8d HEAD`, `git diff --name-only 9b0cb8d HEAD` | chỉ các file trong phạm vi Plan; không có `init.sql`, `.env`, `sample-agent.diff` |
| 5 | `git ls-files` | không có `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/` |
| 6 | `git status` | sạch |
| 7 | Rà Traceability Specification §12 | mọi AC có bằng chứng (test tự động hoặc L1) |

Ghi kết quả vào `submission.md` mục 6 kèm 1–2 câu nhận xét phạm vi sửa; rà lại mục 1 (đường dẫn `AGENTS.md`, Specification, Plan đã có từ chặng chuẩn bị); điền thông tin đầu phiếu còn trống (Link repository, Phiên bản Java/Node.js); hoàn tất nhật ký mục 7.

---

## 4. Danh sách file dự kiến thay đổi

| File | Task |
|---|---|
| `backend/.../service/BookingService.java` | T1, T3, T5, T6, T7 |
| `backend/.../controller/BookingController.java` | T1, T3, T5, T6 |
| `backend/.../controller/ReportController.java` (mới) | T7 |
| `backend/.../exception/GlobalExceptionHandler.java` | T1 |
| `backend/.../model/BookingDateChange.java` (mới) | T3 |
| `backend/.../repository/BookingDateChangeRepository.java` (mới) | T3 |
| `backend/.../dto/ChangeDateRequest.java`, `DateChangeResponse.java` (mới) | T3 |
| `backend/.../dto/ChangeRoomRequest.java` (mới) | T6 |
| `backend/src/test/java/com/homenest/service/BookingServiceTest.java` (mới) | T1, T3, T5, T6, T7 |
| `backend/src/test/java/com/homenest/controller/BookingControllerTest.java` (mới) | T1, T3, T6 |
| `frontend/src/api/bookingsApi.js` | T2, T4, T8 |
| `frontend/src/App.jsx` | T2, T4, T8 |
| `frontend/src/styles.css` (nếu cần) | T2, T4, T8 |
| `submission.md` | T0–T8: chỉ mục 7; T9: mục 5 (+ mục 7); T10: mục 2–4 (+ mục 7); T11: thông tin đầu phiếu, mục 1, 6 (+ mục 7) |

**Không được thay đổi:** `database/init.sql`, `.env`, `.env.example`, `sample-agent.diff`, `application.properties`, `build.gradle`, `package.json`, `package-lock.json`, `vite.config.js`, `CorsConfig.java`, `AGENTS.md`, Specification.

---

## 5. Ma trận Task ↔ Acceptance Criteria

| Nhóm AC | Task chủ quản | Kiểm tự động | Kiểm live |
|---|---|---|---|
| F01–F17 | T1 | `BookingServiceTest` | T1 (chỉ đọc), L1 Pha 0 |
| CI01–CI10 | T1 | `BookingServiceTest`; CI08 `BookingControllerTest` | lỗi: T1; CI02: L1-01; CI01, CI10: Sequence A |
| ERR01–ERR02 | T1 | `BookingControllerTest` | T11 rà toàn bộ API lỗi |
| REG01–REG06, REG08 | T1 | — (REG08 là chính lệnh test) | T1, L1 Pha 0/1; REG03: S0-only |
| FE01–FE04, FE10–FE12, REG07 | T2 | `npm run build` | T2 (FE01, FE02, FE04, REG07); FE03: T10 UI-2 |
| CD01–CD28 | T3 | `BookingServiceTest`, `BookingControllerTest` | lỗi: T3, L1 Pha 1; thành công: L1-02…L1-06, L1-16, L1-17; còn lại S0-only |
| DB01–DB03 | T3 | DB02, DB03 qua `verify` | DB01: T3; DB02: L1-21 |
| FE05–FE06 | T4 | `npm run build` | T10 UI-3, UI-4 |
| CX01–CX16, CX18, DB04 | T5 | `BookingServiceTest` | lỗi: T5, L1 Pha 1; thành công: L1-07…L1-13, L1-15, L1-18, L1-19 |
| CR01–CR28, CX17, DB05 | T6 | `BookingControllerTest` (token JSON), `BookingServiceTest` | lỗi: T6, L1 Pha 1; CR02: L1-14; CR08/09: Sequence B; CR06/23: Sequence C |
| RP01–RP10 | T7 | `BookingServiceTest` | T7, L1 Pha 0, L1-20 |
| FE07–FE09 | T8 | `npm run build` | T8 (FE09); FE07: T10 UI-5; FE08: T10 UI-1 |

Mỗi AC thuộc đúng một nhóm trên; tổng 138.

---

## 6. Quyết định đã chốt và rủi ro còn lại

| ID | Nội dung | Trạng thái |
|---|---|---|
| P-01 | Bằng chứng live do người dùng chạy (agent không gọi được `localhost` của máy người dùng). | **Đã chốt:** agent chỉ soạn danh sách lệnh PowerShell/`curl.exe` theo thứ tự L1; **không** tạo script PowerShell riêng. |
| P-02 | Ca thành công trên UI làm thay đổi dữ liệu S0. | **Đã chốt:** FE03, FE05–FE08 thực hiện sau L1, theo bảng UI-1…UI-5 ở T10. |
| P-03 | Agent có thể không chạy được Gradle (mạng). | **Đã chốt:** agent bắt buộc thử; thất bại do môi trường/mạng thì báo chính xác và yêu cầu người dùng chạy trên Windows; người dùng luôn tự chạy lại test khi review Task Backend. |
| P-04 | `@WebMvcTest` có thể vướng cấu hình hiện có (`spring.config.import` đọc `.env`). | Rủi ro: không đổi cấu hình ứng dụng; gặp lỗi thì dừng và báo cáo. |
| P-05 | Hai thao tác đồng thời có thể cùng chiếm một phòng (R-03 Specification). | Rủi ro chấp nhận: `@Transactional` như Specification; không thêm khóa. |

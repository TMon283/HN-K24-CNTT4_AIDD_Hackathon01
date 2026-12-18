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

**Môi trường chạy thật (agent tự chạy):** máy Linux của agent (không phải máy Windows của người làm bài). MySQL 8.4.2 (conda-forge), database `homenest_db` nạp từ `homenest-booking/database/init.sql` **nguyên bản** (không đổi so với commit Starter Kit `9b0cb8d`). Backend: `homenest-backend-1.0.0.jar` build bằng `./gradlew bootJar` từ commit `95cbe67` (lấy bằng `git archive HEAD`), JDK 17.0.13, `HOMENEST_TODAY=2026-12-18`, không dùng file `.env`. Chạy lúc 2026-12-18 14:47 (UTC+7) theo đúng trình tự Specification §10.2: Pha 0 (chỉ đọc) → Pha 1 (ca lỗi, sau pha kiểm lại dữ liệu vẫn đúng S0) → Pha 2 (L1-01 … L1-21). Mỗi request do script gửi qua HTTP thật tới `http://localhost:8080`; lệnh `curl` dưới đây là request tương đương. Với response 200 chứa đơn, kết quả ghi các trường chính trích từ response; với danh sách, ghi `ids` trích từ response. Kết quả mong đợi lấy từ Specification §9/§10.2; mọi dòng PASS là so khớp tự động giữa response thật và mong đợi.
**Toàn bộ L1: 109 kiểm tra (105 request API, 3 kiểm tra SQL, 1 lần khởi động lại Backend) – PASS 109, FAIL 0.** Kiểm tra giao diện (FE03, FE05–FE08) **chưa chạy thật** vì trình duyệt không truy cập được Backend trong môi trường của agent.

```shell
# S0 [REG01]
curl -s -X GET 'http://localhost:8080/api/health'
# S0 [REG02]
curl -s -X GET 'http://localhost:8080/api/rooms'
# S0 [F17 + S0]
curl -s -X GET 'http://localhost:8080/api/bookings'
# S0 [DB01]
mysql> SHOW TABLES / SHOW CREATE TABLE booking_date_changes
# F [F01]
curl -s -X GET 'http://localhost:8080/api/bookings?date=2026-12-18'
# F [F03]
curl -s -X GET 'http://localhost:8080/api/bookings?date=2026-12-17'
# F [F04]
curl -s -X GET 'http://localhost:8080/api/bookings?minNights=3'
# F [F05]
curl -s -X GET 'http://localhost:8080/api/bookings?minNights=1'
# F [F06]
curl -s -X GET 'http://localhost:8080/api/bookings?status=BOOKED&minNights=3'
# F [F07]
curl -s -X GET 'http://localhost:8080/api/bookings?status=BOOKED&date=2026-12-18&minNights=2'
# F [F08]
curl -s -X GET 'http://localhost:8080/api/bookings?date=2026-12-18&minNights=3'
# F [REG06]
curl -s -X GET 'http://localhost:8080/api/bookings?status=CANCELLED'
# F [F02]
curl -s -X GET 'http://localhost:8080/api/bookings?date=2026-12-18'
# F [F09]
curl -s -X GET 'http://localhost:8080/api/bookings?minNights=0'
# F [F10]
curl -s -X GET 'http://localhost:8080/api/bookings?minNights=-1'
# F [F11]
curl -s -X GET 'http://localhost:8080/api/bookings?minNights=1.5'
# F [F12]
curl -s -X GET 'http://localhost:8080/api/bookings?minNights=abc'
# F [F13]
curl -s -X GET 'http://localhost:8080/api/bookings?minNights='
# F [F14]
curl -s -X GET 'http://localhost:8080/api/bookings?minNights=99999999999'
# F [F15]
curl -s -X GET 'http://localhost:8080/api/bookings?date=2026-02-30'
# F [F15]
curl -s -X GET 'http://localhost:8080/api/bookings?date=18-12-2026'
# F [F16]
curl -s -X GET 'http://localhost:8080/api/bookings?status=UNKNOWN'
# CI [CI03]
curl -s -X POST 'http://localhost:8080/api/bookings/2/check-in'
# CI [CI04]
curl -s -X POST 'http://localhost:8080/api/bookings/3/check-in'
# CI [CI05]
curl -s -X POST 'http://localhost:8080/api/bookings/11/check-in'
# CI [CI06]
curl -s -X POST 'http://localhost:8080/api/bookings/10/check-in'
# CI [CI07]
curl -s -X POST 'http://localhost:8080/api/bookings/9999/check-in'
# CI [CI08]
curl -s -X POST 'http://localhost:8080/api/bookings/abc/check-in'
# REG [REG04]
curl -s -X POST 'http://localhost:8080/api/bookings' -H 'Content-Type: application/json' -d '{"roomId": 7, "guestName": "QA conflict", "checkInDate": "2026-12-20", "checkOutDate": "2026-12-21"}'
# REG [REG05]
curl -s -X POST 'http://localhost:8080/api/bookings' -H 'Content-Type: application/json' -d '{"roomId": 4, "guestName": "QA past", "checkInDate": "2026-12-17", "checkOutDate": "2026-12-18"}'
# P1-end [S0 unchanged]
curl -s -X GET 'http://localhost:8080/api/bookings'
# L1-01 [CI02]
curl -s -X POST 'http://localhost:8080/api/bookings/14/check-in'
```

```text
# S0 [REG01] -> HTTP 200 {"today":"2026-12-18","ok":true}  (mong đợi: ok true, today 2026-12-18) => PASS
# S0 [REG02] -> HTTP 200 [[1, "Room 101", "STANDARD", 400000], [2, "Room 102", "STANDARD", 450000], [3, "Room 103", "STANDARD", 500000], [4, "Room 104", "STANDARD", 550000], [5, "Room 201", "DELUXE", 800000], [6, "Room 202", "DELUXE", 850000], [7, "Room 203", "DELUXE", 900000], [8, "Room 204", "DELUXE", 1000000]]  (mong đợi: 8 phòng id 1-8) => PASS
# S0 [F17 + S0] -> HTTP 200 ids=[1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21]  (mong đợi: 21 đơn id 1-21, từng đơn khớp init.sql (phòng, ngày, giá, trạng thái, phí)) => PASS
# S0 [DB01] -> rows=0; rooms=8; bookings=21; FK=True  (mong đợi: bảng có 7 cột + FK tới bookings(id); rooms 8, bookings 21) => PASS
# F [F01] -> HTTP 200 ids=[1, 3, 14]  (mong đợi: ids=[1, 3, 14]) => PASS
# F [F03] -> HTTP 200 ids=[3, 4, 14]  (mong đợi: ids=[3, 4, 14]) => PASS
# F [F04] -> HTTP 200 ids=[3, 6, 12, 15, 16, 17, 19, 20]  (mong đợi: ids=[3, 6, 12, 15, 16, 17, 19, 20]) => PASS
# F [F05] -> HTTP 200 ids=[1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21]  (mong đợi: ids=[1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21]) => PASS
# F [F06] -> HTTP 200 ids=[6, 12, 20]  (mong đợi: ids=[6, 12, 20]) => PASS
# F [F07] -> HTTP 200 ids=[1, 14]  (mong đợi: ids=[1, 14]) => PASS
# F [F08] -> HTTP 200 ids=[3]  (mong đợi: ids=[3]) => PASS
# F [REG06] -> HTTP 200 ids=[11, 19, 21]  (mong đợi: ids=[11, 19, 21]) => PASS
# F [F02] -> HTTP 200 ids=[1, 3, 14]  (mong đợi: không có đơn 4) => PASS
# F [F09] -> HTTP 400 {"error":"minNights must be an integer >= 1"}  (mong đợi: 400 {"error"}) => PASS
# F [F10] -> HTTP 400 {"error":"minNights must be an integer >= 1"}  (mong đợi: 400 {"error"}) => PASS
# F [F11] -> HTTP 400 {"error":"minNights must be an integer >= 1"}  (mong đợi: 400 {"error"}) => PASS
# F [F12] -> HTTP 400 {"error":"minNights must be an integer >= 1"}  (mong đợi: 400 {"error"}) => PASS
# F [F13] -> HTTP 400 {"error":"minNights must be an integer >= 1"}  (mong đợi: 400 {"error"}) => PASS
# F [F14] -> HTTP 400 {"error":"minNights must be an integer >= 1"}  (mong đợi: 400 {"error"}) => PASS
# F [F15] -> HTTP 400 {"error":"date is not a valid calendar date"}  (mong đợi: 400 {"error"}) => PASS
# F [F15] -> HTTP 400 {"error":"date must be a valid YYYY-MM-DD date"}  (mong đợi: 400 {"error"}) => PASS
# F [F16] -> HTTP 400 {"error":"Invalid status filter"}  (mong đợi: 400 {"error"}) => PASS
# CI [CI03] -> HTTP 409 {"error":"Check-in date has not arrived yet"}  (mong đợi: 409) => PASS
# CI [CI04] -> HTTP 409 {"error":"Only BOOKED bookings can be checked in"}  (mong đợi: 409) => PASS
# CI [CI05] -> HTTP 409 {"error":"Only BOOKED bookings can be checked in"}  (mong đợi: 409) => PASS
# CI [CI06] -> HTTP 409 {"error":"Only BOOKED bookings can be checked in"}  (mong đợi: 409) => PASS
# CI [CI07] -> HTTP 404 {"error":"Booking not found"}  (mong đợi: 404) => PASS
# CI [CI08] -> HTTP 400 {"error":"Invalid booking id"}  (mong đợi: 400 Invalid booking id) => PASS
# REG [REG04] -> HTTP 409 {"error":"Room is already booked for these nights"}  (mong đợi: 409) => PASS
# REG [REG05] -> HTTP 400 {"error":"checkInDate cannot be in the past"}  (mong đợi: 400) => PASS
# P1-end [S0 unchanged] -> HTTP 200 ids=[1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21]  (mong đợi: vẫn đúng S0) => PASS
# L1-01 [CI02] -> HTTP 200 {"id": 14, "status": "CHECKED_IN", "checkInDate": "2026-12-17", "checkOutDate": "2026-12-19", "roomCharge": 2000000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 204"}  (mong đợi: CHECKED_IN) => PASS
# Tổng mục này: 32 kiểm tra, PASS 32, FAIL 0
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Đổi ngày nhận phòng và lịch sử)

Ghi các ca: báo trước từ 7 ngày, báo trước 3–6 ngày, báo trước 0–2 ngày, trùng đơn khác của cùng phòng, đổi lần 3, ngày mới sai, đã qua ngày nhận phòng, xem lịch sử.

Môi trường: như mục 2.

```shell
# CD [CD24]
curl -s -X GET 'http://localhost:8080/api/bookings/5/date-changes'
# CD [CD24]
curl -s -X GET 'http://localhost:8080/api/bookings/9999/date-changes'
# CD [CD09]
curl -s -X POST 'http://localhost:8080/api/bookings/7/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-23"}'
# CD [CD12]
curl -s -X POST 'http://localhost:8080/api/bookings/9/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-26"}'
# CD [CD14]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026/12/30"}'
# CD [CD15]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-02-30"}'
# CD [CD16]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-date' -H 'Content-Type: application/json' -d '{}'
# CD [CD16]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": null}'
# CD [CD17]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-17"}'
# CD [CD18]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-27"}'
# CD [CD19]
curl -s -X POST 'http://localhost:8080/api/bookings/14/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-28"}'
# CD [CD20]
curl -s -X POST 'http://localhost:8080/api/bookings/3/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-28"}'
# CD [CD21]
curl -s -X POST 'http://localhost:8080/api/bookings/11/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-28"}'
# CD [CD22]
curl -s -X POST 'http://localhost:8080/api/bookings/9999/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-28"}'
# CD [CD23]
curl -s -X POST 'http://localhost:8080/api/bookings/3/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-02-30"}'
# P1-end [DB03]
mysql> SELECT COUNT(*) FROM booking_date_changes
# L1-02 [CD01,CD25]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-30"}'
# L1-03 [CD02]
curl -s -X POST 'http://localhost:8080/api/bookings/8/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-27"}'
# L1-04 [CD13]
curl -s -X POST 'http://localhost:8080/api/bookings/8/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-31"}'
# L1-05 [CD13]
curl -s -X POST 'http://localhost:8080/api/bookings/8/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2027-01-05"}'
# L1-06 [CD08]
curl -s -X POST 'http://localhost:8080/api/bookings/2/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-20"}'
# L1-16 [CD06 (tạo X)]
curl -s -X POST 'http://localhost:8080/api/bookings' -H 'Content-Type: application/json' -d '{"roomId": 1, "guestName": "QA L1-16 X", "checkInDate": "2026-12-25", "checkOutDate": "2026-12-26"}'
# L1-16 [CD06]
curl -s -X POST 'http://localhost:8080/api/bookings/23/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-26"}'
# L1-17 [CD07 (tạo Y)]
curl -s -X POST 'http://localhost:8080/api/bookings' -H 'Content-Type: application/json' -d '{"roomId": 1, "guestName": "QA L1-17 Y", "checkInDate": "2026-12-21", "checkOutDate": "2026-12-22"}'
# L1-17 [CD07]
curl -s -X POST 'http://localhost:8080/api/bookings/24/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-23"}'
# L1-21 [restart]
(dừng Backend, khởi động lại JVM mới từ cùng file jar)
# L1-21 [CD26,DB02]
curl -s -X GET 'http://localhost:8080/api/bookings/5/date-changes'
# L1-21 [CD26,DB02]
curl -s -X GET 'http://localhost:8080/api/bookings/8/date-changes'
# L1-21 [CD26,DB02]
curl -s -X GET 'http://localhost:8080/api/bookings/2/date-changes'
# L1-21 [DB02]
mysql> SELECT booking_id, COUNT(*) FROM booking_date_changes GROUP BY booking_id
```

```text
# CD [CD24] -> HTTP 200 {"history":[]}  (mong đợi: history []) => PASS
# CD [CD24] -> HTTP 404 {"error":"Booking not found"}  (mong đợi: 404) => PASS
# CD [CD09] -> HTTP 409 {"error":"Room is already booked for the new nights"}  (mong đợi: 409) => PASS
# CD [CD12] -> HTTP 409 {"error":"Booking date can be changed at most 2 times"}  (mong đợi: 409) => PASS
# CD [CD14] -> HTTP 400 {"error":"newCheckInDate must be a valid YYYY-MM-DD date"}  (mong đợi: 400) => PASS
# CD [CD15] -> HTTP 400 {"error":"newCheckInDate is not a valid calendar date"}  (mong đợi: 400) => PASS
# CD [CD16] -> HTTP 400 {"error":"newCheckInDate must be a valid YYYY-MM-DD date"}  (mong đợi: 400) => PASS
# CD [CD16] -> HTTP 400 {"error":"newCheckInDate must be a valid YYYY-MM-DD date"}  (mong đợi: 400) => PASS
# CD [CD17] -> HTTP 400 {"error":"newCheckInDate cannot be in the past"}  (mong đợi: 400) => PASS
# CD [CD18] -> HTTP 400 {"error":"newCheckInDate must be different from current check-in date"}  (mong đợi: 400) => PASS
# CD [CD19] -> HTTP 409 {"error":"Check-in date has passed"}  (mong đợi: 409) => PASS
# CD [CD20] -> HTTP 409 {"error":"Only BOOKED bookings can change date"}  (mong đợi: 409) => PASS
# CD [CD21] -> HTTP 409 {"error":"Only BOOKED bookings can change date"}  (mong đợi: 409) => PASS
# CD [CD22] -> HTTP 404 {"error":"Booking not found"}  (mong đợi: 404) => PASS
# CD [CD23] -> HTTP 400 {"error":"newCheckInDate is not a valid calendar date"}  (mong đợi: 400) => PASS
# P1-end [DB03] -> 0  (mong đợi: 0) => PASS
# L1-02 [CD01,CD25] -> HTTP 200 {"id": 5, "status": "BOOKED", "checkInDate": "2026-12-30", "checkOutDate": "2027-01-01", "roomCharge": 1000000, "changeCount": 1, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 103", "fee": 0, "history": [{"id": 1, "bookingId": 5, "oldCheckInDate": "2026-12-27", "newCheckInDate": "2026-12-30", "noticeDays": 9, "fee": 0, "changedDate": "2026-12-18"}]}  (mong đợi: fee 0; 2026-12-30→2027-01-01; changeCount 1; history 1 dòng (notice 9)) => PASS
# L1-03 [CD02] -> HTTP 200 {"id": 8, "status": "BOOKED", "checkInDate": "2026-12-27", "checkOutDate": "2026-12-29", "roomCharge": 1800000, "changeCount": 1, "changeFee": 180000, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 203", "fee": 180000, "history": [{"id": 2, "bookingId": 8, "oldCheckInDate": "2026-12-24", "newCheckInDate": "2026-12-27", "noticeDays": 6, "fee": 180000, "changedDate": "2026-12-18"}]}  (mong đợi: fee 180000) => PASS
# L1-04 [CD13] -> HTTP 200 {"id": 8, "status": "BOOKED", "checkInDate": "2026-12-31", "checkOutDate": "2027-01-02", "roomCharge": 1800000, "changeCount": 2, "changeFee": 180000, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 203", "fee": 0, "history": [{"id": 2, "bookingId": 8, "oldCheckInDate": "2026-12-24", "newCheckInDate": "2026-12-27", "noticeDays": 6, "fee": 180000, "changedDate": "2026-12-18"}, {"id": 3, "bookingId": 8, "oldCheckInDate": "2026-12-27", "newCheckInDate": "2026-12-31", "noticeDays": 9, "fee": 0, "changedDate": "2026-12-18"}]}  (mong đợi: fee 0, changeCount 2, changeFee 180000, history 2 dòng) => PASS
# L1-05 [CD13] -> HTTP 409 {"error":"Booking date can be changed at most 2 times"}  (mong đợi: 409) => PASS
# L1-06 [CD08] -> HTTP 200 {"id": 2, "status": "BOOKED", "checkInDate": "2026-12-20", "checkOutDate": "2026-12-22", "roomCharge": 900000, "changeCount": 1, "changeFee": 225000, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 102", "fee": 225000, "history": [{"id": 4, "bookingId": 2, "oldCheckInDate": "2026-12-19", "newCheckInDate": "2026-12-20", "noticeDays": 1, "fee": 225000, "changedDate": "2026-12-18"}]}  (mong đợi: fee 225000, 2026-12-20→2026-12-22) => PASS
# L1-16 [CD06 (tạo X)] -> HTTP 201 {"id": 23, "status": "BOOKED", "checkInDate": "2026-12-25", "checkOutDate": "2026-12-26", "roomCharge": 400000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 101"}  (mong đợi: 201) => PASS
# L1-16 [CD06] -> HTTP 200 {"id": 23, "status": "BOOKED", "checkInDate": "2026-12-26", "checkOutDate": "2026-12-27", "roomCharge": 400000, "changeCount": 1, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 101", "fee": 0, "history": [{"id": 5, "bookingId": 23, "oldCheckInDate": "2026-12-25", "newCheckInDate": "2026-12-26", "noticeDays": 7, "fee": 0, "changedDate": "2026-12-18"}]}  (mong đợi: fee 0 (báo trước 7)) => PASS
# L1-17 [CD07 (tạo Y)] -> HTTP 201 {"id": 24, "status": "BOOKED", "checkInDate": "2026-12-21", "checkOutDate": "2026-12-22", "roomCharge": 400000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 101"}  (mong đợi: 201, roomCharge 400000) => PASS
# L1-17 [CD07] -> HTTP 200 {"id": 24, "status": "BOOKED", "checkInDate": "2026-12-23", "checkOutDate": "2026-12-24", "roomCharge": 400000, "changeCount": 1, "changeFee": 40000, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 101", "fee": 40000, "history": [{"id": 6, "bookingId": 24, "oldCheckInDate": "2026-12-21", "newCheckInDate": "2026-12-23", "noticeDays": 3, "fee": 40000, "changedDate": "2026-12-18"}]}  (mong đợi: fee 40000 (báo trước 3)) => PASS
# L1-21 [restart] -> Backend khởi động lại thành công ('Started HomeNestApplication') => PASS
# L1-21 [CD26,DB02] -> HTTP 200 {"history":[{"id":1,"bookingId":5,"oldCheckInDate":"2026-12-27","newCheckInDate":"2026-12-30","noticeDays":9,"fee":0,"changedDate":"2026-12-18"}]}  (mong đợi: 1 dòng) => PASS
# L1-21 [CD26,DB02] -> HTTP 200 {"history":[{"id":2,"bookingId":8,"oldCheckInDate":"2026-12-24","newCheckInDate":"2026-12-27","noticeDays":6,"fee":180000,"changedDate":"2026-12-18"},{"id":3,"bookingId":8,"oldCheckInDate":"2026-12-27","newCheckInDate":"2026-12-31","noticeDays":9,"fee":0,"changedDate":"2026-12-18"}]}  (mong đợi: 2 dòng) => PASS
# L1-21 [CD26,DB02] -> HTTP 200 {"history":[{"id":4,"bookingId":2,"oldCheckInDate":"2026-12-19","newCheckInDate":"2026-12-20","noticeDays":1,"fee":225000,"changedDate":"2026-12-18"}]}  (mong đợi: 1 dòng) => PASS
# L1-21 [DB02] -> 2:1, 5:1, 8:2, 23:1, 24:1  (mong đợi: 5:1, 8:2, 2:1, 23:1, 24:1) => PASS
# Tổng mục này: 30 kiểm tra, PASS 30, FAIL 0
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Huỷ đặt phòng và báo cáo)

Ghi các ca: huỷ báo trước từ 7 ngày, huỷ báo trước 3–6 ngày, huỷ báo trước 0–2 ngày, đơn 1 đêm bị phạt tối đa 1 đêm, huỷ đơn không ở trạng thái `BOOKED`, gọi API đổi phòng cùng hạng (theo quyết định của bạn), báo cáo một ngày, báo cáo sai tham số.

Môi trường: như mục 2.

```shell
# RP [RP01]
curl -s -X GET 'http://localhost:8080/api/reports/daily?date=2026-12-18'
# RP [RP02]
curl -s -X GET 'http://localhost:8080/api/reports/daily?date=2026-12-16'
# RP [RP03]
curl -s -X GET 'http://localhost:8080/api/reports/daily?date=2026-12-10'
# RP [RP04]
curl -s -X GET 'http://localhost:8080/api/reports/daily?date=2027-01-15'
# RP [RP06]
curl -s -X GET 'http://localhost:8080/api/reports/daily'
# RP [RP07]
curl -s -X GET 'http://localhost:8080/api/reports/daily?date='
# RP [RP08]
curl -s -X GET 'http://localhost:8080/api/reports/daily?date=2026-13-01'
# RP [RP09]
curl -s -X GET 'http://localhost:8080/api/reports/daily?date=18/12/2026'
# CX [CX10]
curl -s -X POST 'http://localhost:8080/api/bookings/14/cancel'
# CX [CX11]
curl -s -X POST 'http://localhost:8080/api/bookings/3/cancel'
# CX [CX12]
curl -s -X POST 'http://localhost:8080/api/bookings/11/cancel'
# CX [CX13]
curl -s -X POST 'http://localhost:8080/api/bookings/10/cancel'
# CX [CX14]
curl -s -X POST 'http://localhost:8080/api/bookings/9999/cancel'
# CR [CR01]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 5}'
# CR [CR04]
curl -s -X POST 'http://localhost:8080/api/bookings/3/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 6}'
# CR [CR05]
curl -s -X POST 'http://localhost:8080/api/bookings/14/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 7}'
# CR [CR10]
curl -s -X POST 'http://localhost:8080/api/bookings/6/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 2}'
# CR [CR13]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 3}'
# CR [CR14]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{}'
# CR [CR15]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": null}'
# CR [CR16]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": "abc"}'
# CR [CR17]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": "3"}'
# CR [CR18]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 3.5}'
# CR [CR19]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId":'
# CR [CR20]
curl -s -X POST 'http://localhost:8080/api/bookings/9999/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 1}'
# CR [CR21]
curl -s -X POST 'http://localhost:8080/api/bookings/11/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 9999}'
# CR [CR22]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 9999}'
# CR [CR25]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 3.0}'
# CR [CR26]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 9223372036854775808}'
# CR [CR27]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 0}'
# CR [CR28]
curl -s -X POST 'http://localhost:8080/api/bookings/5/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": -1}'
# L1-07 [CX01]
curl -s -X POST 'http://localhost:8080/api/bookings/20/cancel'
# L1-08 [CX02]
curl -s -X POST 'http://localhost:8080/api/bookings/6/cancel'
# L1-09 [CX03]
curl -s -X POST 'http://localhost:8080/api/bookings/12/cancel'
# L1-10 [CX04]
curl -s -X POST 'http://localhost:8080/api/bookings/13/cancel'
# L1-11 [CX06]
curl -s -X POST 'http://localhost:8080/api/bookings/9/cancel'
# L1-12 [CX09]
curl -s -X POST 'http://localhost:8080/api/bookings/7/cancel'
# L1-13 [CX15]
curl -s -X POST 'http://localhost:8080/api/bookings/12/check-in'
# L1-13 [CX16]
curl -s -X POST 'http://localhost:8080/api/bookings/12/change-date' -H 'Content-Type: application/json' -d '{"newCheckInDate": "2026-12-30"}'
# L1-13 [CX17]
curl -s -X POST 'http://localhost:8080/api/bookings/12/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 1}'
# L1-14 [CR02,CR24]
curl -s -X POST 'http://localhost:8080/api/bookings/1/change-room' -H 'Content-Type: application/json' -d '{"targetRoomId": 3}'
# L1-15 [CX18]
curl -s -X POST 'http://localhost:8080/api/bookings' -H 'Content-Type: application/json' -d '{"roomId": 4, "guestName": "QA L1-15", "checkInDate": "2026-12-22", "checkOutDate": "2026-12-25"}'
# L1-18 [CX07 (tạo Z)]
curl -s -X POST 'http://localhost:8080/api/bookings' -H 'Content-Type: application/json' -d '{"roomId": 2, "guestName": "QA L1-18 Z", "checkInDate": "2026-12-25", "checkOutDate": "2026-12-27"}'
# L1-18 [CX07]
curl -s -X POST 'http://localhost:8080/api/bookings/25/cancel'
# L1-19 [CX08 (tạo W)]
curl -s -X POST 'http://localhost:8080/api/bookings' -H 'Content-Type: application/json' -d '{"roomId": 3, "guestName": "QA L1-19 W", "checkInDate": "2026-12-21", "checkOutDate": "2026-12-23"}'
# L1-19 [CX08]
curl -s -X POST 'http://localhost:8080/api/bookings/26/cancel'
# L1-20 [RP10]
curl -s -X GET 'http://localhost:8080/api/reports/daily?date=2026-12-18'
```

```text
# RP [RP01] -> HTTP 200 {"date":"2026-12-18","totalRooms":8,"occupiedRooms":3,"occupancyRate":38,"roomRevenue":2200000,"cancellationFees":0}  (mong đợi: 8/3/38/2200000/0) => PASS
# RP [RP02] -> HTTP 200 {"date":"2026-12-16","totalRooms":8,"occupiedRooms":3,"occupancyRate":38,"roomRevenue":2200000,"cancellationFees":400000}  (mong đợi: 8/3/38/2200000/400000) => PASS
# RP [RP03] -> HTTP 200 {"date":"2026-12-10","totalRooms":8,"occupiedRooms":1,"occupancyRate":13,"roomRevenue":800000,"cancellationFees":850000}  (mong đợi: 8/1/13/800000/850000) => PASS
# RP [RP04] -> HTTP 200 {"date":"2027-01-15","totalRooms":8,"occupiedRooms":0,"occupancyRate":0,"roomRevenue":0,"cancellationFees":0}  (mong đợi: 8/0/0/0/0) => PASS
# RP [RP06] -> HTTP 400 {"error":"date must be a valid YYYY-MM-DD date"}  (mong đợi: 400) => PASS
# RP [RP07] -> HTTP 400 {"error":"date must be a valid YYYY-MM-DD date"}  (mong đợi: 400) => PASS
# RP [RP08] -> HTTP 400 {"error":"date is not a valid calendar date"}  (mong đợi: 400) => PASS
# RP [RP09] -> HTTP 400 {"error":"date must be a valid YYYY-MM-DD date"}  (mong đợi: 400) => PASS
# CX [CX10] -> HTTP 409 {"error":"Check-in date has passed"}  (mong đợi: 409) => PASS
# CX [CX11] -> HTTP 409 {"error":"Only BOOKED bookings can be cancelled"}  (mong đợi: 409) => PASS
# CX [CX12] -> HTTP 409 {"error":"Only BOOKED bookings can be cancelled"}  (mong đợi: 409) => PASS
# CX [CX13] -> HTTP 409 {"error":"Only BOOKED bookings can be cancelled"}  (mong đợi: 409) => PASS
# CX [CX14] -> HTTP 404 {"error":"Booking not found"}  (mong đợi: 404) => PASS
# CR [CR01] -> HTTP 409 {"error":"Target room must be the same room type"}  (mong đợi: 409 Target room must be the same room type) => PASS
# CR [CR04] -> HTTP 409 {"error":"Only BOOKED bookings can change room"}  (mong đợi: 409 Only BOOKED bookings can change room) => PASS
# CR [CR05] -> HTTP 409 {"error":"Check-in date has passed"}  (mong đợi: 409 Check-in date has passed) => PASS
# CR [CR10] -> HTTP 409 {"error":"Target room is already booked for these nights"}  (mong đợi: 409 Target room is already booked for these nights) => PASS
# CR [CR13] -> HTTP 409 {"error":"Target room must be different from current room"}  (mong đợi: 409 Target room must be different from current room) => PASS
# CR [CR14] -> HTTP 400 {"error":"targetRoomId is required"}  (mong đợi: 400 targetRoomId is required) => PASS
# CR [CR15] -> HTTP 400 {"error":"targetRoomId is required"}  (mong đợi: 400 targetRoomId is required) => PASS
# CR [CR16] -> HTTP 400 {"error":"targetRoomId must be an integer"}  (mong đợi: 400 targetRoomId must be an integer) => PASS
# CR [CR17] -> HTTP 400 {"error":"targetRoomId must be an integer"}  (mong đợi: 400 targetRoomId must be an integer) => PASS
# CR [CR18] -> HTTP 400 {"error":"targetRoomId must be an integer"}  (mong đợi: 400 targetRoomId must be an integer) => PASS
# CR [CR19] -> HTTP 400 {"error":"Invalid JSON payload"}  (mong đợi: 400 Invalid JSON payload) => PASS
# CR [CR20] -> HTTP 404 {"error":"Booking not found"}  (mong đợi: 404 Booking not found) => PASS
# CR [CR21] -> HTTP 409 {"error":"Only BOOKED bookings can change room"}  (mong đợi: 409 Only BOOKED bookings can change room) => PASS
# CR [CR22] -> HTTP 404 {"error":"Room not found"}  (mong đợi: 404 Room not found) => PASS
# CR [CR25] -> HTTP 400 {"error":"targetRoomId must be an integer"}  (mong đợi: 400 targetRoomId must be an integer) => PASS
# CR [CR26] -> HTTP 400 {"error":"targetRoomId must be an integer"}  (mong đợi: 400 targetRoomId must be an integer) => PASS
# CR [CR27] -> HTTP 404 {"error":"Room not found"}  (mong đợi: 404 Room not found) => PASS
# CR [CR28] -> HTTP 404 {"error":"Room not found"}  (mong đợi: 404 Room not found) => PASS
# L1-07 [CX01] -> HTTP 200 {"id": 20, "status": "CANCELLED", "checkInDate": "2026-12-27", "checkOutDate": "2026-12-30", "roomCharge": 2400000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 2400000, "cancelledDate": "2026-12-18", "room": "Room 201"}  (mong đợi: CANCELLED, cancelFee 0, refund 2400000) => PASS
# L1-08 [CX02] -> HTTP 200 {"id": 6, "status": "CANCELLED", "checkInDate": "2026-12-22", "checkOutDate": "2026-12-25", "roomCharge": 1650000, "changeCount": 0, "changeFee": 0, "cancelFee": 550000, "refundAmount": 1100000, "cancelledDate": "2026-12-18", "room": "Room 104"}  (mong đợi: CANCELLED, cancelFee 550000, refund 1100000) => PASS
# L1-09 [CX03] -> HTTP 200 {"id": 12, "status": "CANCELLED", "checkInDate": "2026-12-20", "checkOutDate": "2026-12-23", "roomCharge": 1500000, "changeCount": 0, "changeFee": 0, "cancelFee": 1000000, "refundAmount": 500000, "cancelledDate": "2026-12-18", "room": "Room 103"}  (mong đợi: CANCELLED, cancelFee 1000000, refund 500000) => PASS
# L1-10 [CX04] -> HTTP 200 {"id": 13, "status": "CANCELLED", "checkInDate": "2026-12-19", "checkOutDate": "2026-12-20", "roomCharge": 850000, "changeCount": 0, "changeFee": 0, "cancelFee": 850000, "refundAmount": 0, "cancelledDate": "2026-12-18", "room": "Room 202"}  (mong đợi: CANCELLED, cancelFee 850000, refund 0) => PASS
# L1-11 [CX06] -> HTTP 200 {"id": 9, "status": "CANCELLED", "checkInDate": "2026-12-23", "checkOutDate": "2026-12-25", "roomCharge": 900000, "changeCount": 2, "changeFee": 90000, "cancelFee": 450000, "refundAmount": 450000, "cancelledDate": "2026-12-18", "room": "Room 102"}  (mong đợi: CANCELLED, cancelFee 450000, refund 450000, changeFee 90000 giữ nguyên) => PASS
# L1-12 [CX09] -> HTTP 200 {"id": 7, "status": "CANCELLED", "checkInDate": "2026-12-20", "checkOutDate": "2026-12-22", "roomCharge": 1800000, "changeCount": 0, "changeFee": 0, "cancelFee": 1800000, "refundAmount": 0, "cancelledDate": "2026-12-18", "room": "Room 203"}  (mong đợi: CANCELLED, cancelFee 1800000, refund 0) => PASS
# L1-13 [CX15] -> HTTP 409 {"error":"Only BOOKED bookings can be checked in"}  (mong đợi: 409) => PASS
# L1-13 [CX16] -> HTTP 409 {"error":"Only BOOKED bookings can change date"}  (mong đợi: 409) => PASS
# L1-13 [CX17] -> HTTP 409 {"error":"Only BOOKED bookings can change room"}  (mong đợi: 409) => PASS
# L1-14 [CR02,CR24] -> HTTP 200 {"id": 1, "status": "BOOKED", "checkInDate": "2026-12-18", "checkOutDate": "2026-12-20", "roomCharge": 800000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 103"}  (mong đợi: Room 103; ngày, giá, trạng thái, changeCount, changeFee giữ nguyên) => PASS
# L1-15 [CX18] -> HTTP 201 {"id": 22, "status": "BOOKED", "checkInDate": "2026-12-22", "checkOutDate": "2026-12-25", "roomCharge": 1650000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 104"}  (mong đợi: 201) => PASS
# L1-18 [CX07 (tạo Z)] -> HTTP 201 {"id": 25, "status": "BOOKED", "checkInDate": "2026-12-25", "checkOutDate": "2026-12-27", "roomCharge": 900000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 102"}  (mong đợi: 201) => PASS
# L1-18 [CX07] -> HTTP 200 {"id": 25, "status": "CANCELLED", "checkInDate": "2026-12-25", "checkOutDate": "2026-12-27", "roomCharge": 900000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 900000, "cancelledDate": "2026-12-18", "room": "Room 102"}  (mong đợi: cancelFee 0) => PASS
# L1-19 [CX08 (tạo W)] -> HTTP 201 {"id": 26, "status": "BOOKED", "checkInDate": "2026-12-21", "checkOutDate": "2026-12-23", "roomCharge": 1000000, "changeCount": 0, "changeFee": 0, "cancelFee": 0, "refundAmount": 0, "cancelledDate": null, "room": "Room 103"}  (mong đợi: 201) => PASS
# L1-19 [CX08] -> HTTP 200 {"id": 26, "status": "CANCELLED", "checkInDate": "2026-12-21", "checkOutDate": "2026-12-23", "roomCharge": 1000000, "changeCount": 0, "changeFee": 0, "cancelFee": 500000, "refundAmount": 500000, "cancelledDate": "2026-12-18", "room": "Room 103"}  (mong đợi: cancelFee 500000, refund 500000) => PASS
# L1-20 [RP10] -> HTTP 200 {"date":"2026-12-18","totalRooms":8,"occupiedRooms":3,"occupancyRate":38,"roomRevenue":2200000,"cancellationFees":5150000}  (mong đợi: 8/3/38/2200000/5150000) => PASS
# Tổng mục này: 47 kiểm tra, PASS 47, FAIL 0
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
| 14:50 | T10 – Chạy L1 và ghi bằng chứng | Người làm bài yêu cầu agent tự chạy trên môi trường của agent. Máy Windows của người làm bài chưa có `homenest_db` nên Backend không khởi động được; agent không truy cập được MySQL/`localhost` của máy đó. Agent dựng MySQL 8.4.2 (conda-forge) trong môi trường Linux của mình, nạp `init.sql` nguyên bản (không sửa, không chạy trên máy người làm bài), lưu bản chụp thư mục dữ liệu S0 của MySQL riêng này; build Backend jar từ commit `95cbe67` (`git archive HEAD`), JDK 17, `HOMENEST_TODAY=2026-12-18`, không dùng `.env`. Script chạy đúng Specification §10.2 (Pha 0 → Pha 1 → Pha 2 L1-01…L1-21, dừng ở bước Pha 2 đầu tiên FAIL), so khớp tự động với kết quả mong đợi; kiểm tra S0 đối chiếu từng đơn với `init.sql`; L1-21 dừng và khởi động lại Backend rồi đọc lại lịch sử. Ghi bằng chứng vào mục 2, 3, 4 (sinh tự động từ file kết quả, mỗi kết quả đúng một mục). | `submission.md` (mục 2, 3, 4, 7) | **109 kiểm tra, PASS 109, FAIL 0**, chạy một lượt từ S0, không lặp lại thao tác ghi. UI (FE03, FE05–FE08) **chưa chạy thật**. Chưa kiểm live trên máy Windows của người làm bài. Chưa commit (chờ người làm bài review). |

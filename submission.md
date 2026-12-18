# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 10
- **Họ và tên:** Hoàng Thái Minh
- **Lớp:** HN-K24-CNTT4
- **Link repository GitHub:**
- **Hệ điều hành:** Window
- **Phiên bản Java, Node.js:**

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp khách đổi sang phòng khác cùng hạng (mục 4.3):

```text
- Quy ước dự án cho agent: homenest-booking/AGENTS.md
- Specification: homenest-booking/docs/specs/homenest-booking.md
- Implementation Plan: (chưa lập – sẽ bổ sung ở chặng tiếp theo)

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
| 1 | | | |
| 2 | | | |
| 3 | | | |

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


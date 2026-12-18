# AGENTS.md – HomeNest Booking

## 1. Vai trò và mục tiêu

Bạn là coding agent làm việc trên dự án HomeNest Booking – ứng dụng nội bộ quản lý đặt phòng homestay.

Mục tiêu là hoàn thành các yêu cầu nghiệp vụ trong đề AIDD Hackathon 01 – Đề 10 trên nền mã nguồn có sẵn, bao gồm Backend, MySQL và React Frontend.

Nguyên tắc bắt buộc:

- Đọc file này, Specification và Implementation Plan trước khi thực hiện Task.
- Chỉ triển khai đúng phạm vi Task được giao.
- Không tự ý thay đổi quy tắc nghiệp vụ chưa được người dùng quyết định.
- Không phá vỡ các chức năng đang hoạt động.
- Không viết cứng ID, ngày tháng, tên khách, số phòng hoặc số tiền theo dữ liệu mẫu.
- Không tự commit Git. Sau khi hoàn thành Task, dừng lại để người dùng kiểm tra và quyết định.
- Báo cáo kết quả thực tế, không tuyên bố đã chạy lệnh hoặc kiểm thử nếu chưa thực hiện.

## 2. Cấu trúc và công nghệ hiện tại

Repository root chứa các thành phần:

- `AGENTS.md`: quy ước dành cho coding agent.
- `submission.md`: phiếu ghi bằng chứng chạy thật và kết quả bàn giao.
- `sample-agent.diff`: mã agent sinh ra dùng cho mục phản biện. Tuyệt đối không sửa file này.
- `homenest-booking/`: mã nguồn ứng dụng.

Trong `homenest-booking/`:

### Backend

Đường dẫn: `homenest-booking/backend/`

- Java 17.
- Spring Boot 3.3.5.
- Spring Web.
- Spring Data JPA.
- MySQL Connector/J.
- Gradle Wrapper có sẵn; không yêu cầu cài Gradle riêng.

Các package hiện tại:

- `controller/`: REST API endpoints.
- `service/`: xử lý nghiệp vụ.
- `repository/`: truy cập dữ liệu qua Spring Data JPA.
- `model/`: JPA entities và enum.
- `dto/`: request/response objects.
- `exception/`: xử lý lỗi API.
- `config/`: cấu hình ứng dụng.

Giữ nguyên cách phân lớp này trừ khi Specification hoặc Plan đã được duyệt yêu cầu khác.

### Database

Đường dẫn: `homenest-booking/database/init.sql`

Hai bảng hiện có:

- `rooms`
- `bookings`

Bảng `bookings` đã có các cột:

- `change_count`
- `change_fee`
- `cancel_fee`
- `refund_amount`
- `cancelled_date`

Lịch sử đổi ngày chưa có bảng riêng trong Starter Kit. Thiết kế lưu lịch sử phải được xác định trong Specification/Plan trước khi triển khai.

### Frontend

Đường dẫn: `homenest-booking/frontend/`

- React 18.
- Vite 5.
- JavaScript ES Modules.
- Không sử dụng TypeScript hoặc framework UI mới nếu chưa được người dùng chấp thuận.

Các file chính:

- `src/App.jsx`: giao diện chính.
- `src/api/bookingsApi.js`: các hàm gọi Backend.
- `src/main.jsx`: entry point.
- `src/styles.css`: giao diện.
- `vite.config.js`: Vite dev server và API proxy.

Tiếp tục tận dụng cấu trúc hiện tại, tránh viết lại ứng dụng không cần thiết.

## 3. Quy tắc kiến trúc và lập trình

### 3.1. Backend

- Controller chỉ tiếp nhận HTTP request, gọi Service và trả HTTP response.
- Service chịu trách nhiệm kiểm tra và thực hiện business logic.
- Repository chịu trách nhiệm truy vấn và lưu dữ liệu.
- Không đưa business logic vào Controller hoặc Repository.
- Dùng DTO cho dữ liệu request/response khi phù hợp; không để frontend gửi trực tiếp những trường mà server phải tự tính.
- Sử dụng `ApiException` và `GlobalExceptionHandler` hoặc cơ chế tương đương thống nhất để trả lỗi.
- Không trả stack trace hoặc thông tin bí mật ra API.
- Giữ API theo tiền tố `/api`.
- Tôn trọng các API hiện có: `GET /api/rooms`, `GET /api/bookings`, `POST /api/bookings`, `GET /api/health`.

### 3.2. Frontend

- Tách logic gọi API vào `src/api/`.
- Không viết trực tiếp các URL API rải rác trong JSX nếu có thể sử dụng API module hiện tại.
- Dùng React state để quản lý dữ liệu và trạng thái giao diện.
- Hiển thị thông báo thành công/lỗi rõ ràng bằng tiếng Việt.
- Dùng label dễ hiểu cho người dùng lễ tân.
- Sau thao tác thay đổi dữ liệu, làm mới dữ liệu liên quan để giao diện phản ánh trạng thái mới.
- Không giả lập thành công khi Backend trả lỗi.
- Không lưu nghiệp vụ quan trọng chỉ ở frontend; Backend phải kiểm tra lại.

### 3.3. Database và persistence

- Dữ liệu nghiệp vụ phải được lưu trong MySQL.
- Lịch sử đổi ngày phải tồn tại sau khi tải lại trang hoặc khởi động lại Backend.
- Không lưu lịch sử chỉ trong React state, biến static hoặc bộ nhớ tạm.
- Thiết kế quan hệ và khóa ngoại hợp lý.
- Không xóa dữ liệu hoặc bảng hiện có trong quá trình chạy chức năng thông thường.
- Không tự chạy lại `database/init.sql` khi chưa được người dùng cho phép.

**Cảnh báo:** `database/init.sql` có lệnh DROP DATABASE và tạo lại toàn bộ `homenest_db`. Chạy file này sẽ xóa dữ liệu hiện tại, bao gồm các bảng bổ sung. Chỉ chạy khi người dùng chủ động yêu cầu reset dữ liệu mẫu.

## 4. Quy tắc nghiệp vụ nền tảng

Các quy tắc dưới đây lấy từ đề bài và phải được tuân thủ xuyên suốt Backend, Database và Frontend.

### 4.1. Ngày hiện tại của hệ thống

- Ngày nghiệp vụ là `HOMENEST_TODAY`, hiện có giá trị `2026-12-18`.
- Đọc giá trị từ cấu hình `homenest.today`.
- Không sửa giá trị mặc định trong Starter Kit nếu không có yêu cầu.
- Không dùng `LocalDate.now()` hoặc ngày trên máy người dùng để thay thế ngày nghiệp vụ.
- Khi kiểm thử, sử dụng ngày được cấu hình để kết quả có thể tái lập.

### 4.2. Khoảng thời gian lưu trú

- Một đơn ở từ `checkInDate` đến trước `checkOutDate`.
- Khoảng lưu trú là nửa mở: `[checkInDate, checkOutDate)`.
- Số đêm bằng số ngày từ ngày nhận phòng đến ngày trả phòng.
- Hai đơn cùng phòng bị trùng nếu chúng có ít nhất một đêm chung.
- Đơn trả phòng ngày X và đơn nhận phòng ngày X không bị trùng.
- Chỉ `BOOKED` và `CHECKED_IN` giữ phòng khi kiểm tra trùng lịch.

### 4.3. Trạng thái đơn

Các trạng thái hiện có:

- `BOOKED`
- `CHECKED_IN`
- `CHECKED_OUT`
- `CANCELLED`

Không tự ý đổi tên hoặc thay thế enum hiện có.

Mọi thao tác chuyển trạng thái phải kiểm tra trạng thái hiện tại ở Backend. Không chỉ ẩn hoặc vô hiệu hóa nút trên giao diện để thay thế validation phía server.

### 4.4. Ngày tháng và validation

- Ngày API sử dụng định dạng `YYYY-MM-DD`.
- Phải kiểm tra cả định dạng và ngày lịch có thật.
- Dùng Java `LocalDate` và các API `java.time` cho xử lý ngày.
- Không so sánh ngày bằng chuỗi hoặc dùng phép tính ngày thủ công thiếu kiểm soát.
- Validation phải thực hiện ở Backend kể cả khi Frontend đã có kiểm tra.

### 4.5. Tiền tệ

- Tất cả giá trị tiền là số nguyên VND.
- Không dùng `float` hoặc `double` để tính tiền.
- Khi tính phần trăm, sử dụng cách làm tròn đến đồng nhất quán với quy định nghiệp vụ.
- Tránh overflow khi nhân tiền với số đêm hoặc tỷ lệ; cân nhắc dùng `long` cho giá trị trung gian.
- Backend là nguồn dữ liệu chính thức cho giá đêm, tiền phòng, phí và tiền hoàn.

Quy ước nền:

- `nightlyRate` của đơn là giá phòng tại thời điểm đặt.
- `roomCharge = số đêm × nightlyRate`.
- Khách thanh toán trước toàn bộ tiền phòng khi đặt.
- Phí đổi ngày đã thu không được tự động hoàn khi hủy đơn.

### 4.6. Quy tắc lỗi API

API phải trả JSON theo dạng:

`{"error":"..."}`

Mã HTTP:

- `400 Bad Request`: dữ liệu đầu vào sai hoặc thiếu.
- `404 Not Found`: không tìm thấy tài nguyên.
- `409 Conflict`: trạng thái hoặc quy tắc nghiệp vụ không cho phép thao tác.

Không trả lỗi nghiệp vụ dưới dạng HTTP 200.

## 5. Quy tắc cho các nhóm chức năng

Specification được duyệt là nguồn chi tiết cuối cùng cho từng Task. Các ý dưới đây là những invariant phải giữ đúng khi triển khai.

### 5.1. Lọc đơn và nhận phòng

- Lọc ngày D phải lấy các đơn thỏa `checkInDate <= D < checkOutDate`.
- Đơn trả phòng đúng ngày D không được tính là có khách đêm D.
- Lọc trạng thái, ngày và số đêm tối thiểu phải kết hợp theo điều kiện AND.
- `minNights` phải là số nguyên từ 1 trở lên; giá trị sai phải trả HTTP 400.
- Chỉ nhận phòng đơn `BOOKED`.
- Chỉ nhận phòng khi `checkInDate <= TODAY < checkOutDate`.
- Khách đến trễ vẫn được nhận phòng nếu chưa đến ngày trả phòng.
- Không tồn tại đơn trả HTTP 404; sai trạng thái hoặc sai thời điểm trả HTTP 409.

### 5.2. Đổi ngày nhận phòng

- Kiểm tra trạng thái, ngày hiện tại, ngày mới, số lần đổi và trùng phòng ở Backend.
- Giữ nguyên số đêm; ngày trả phòng mới phải được tính lại từ ngày nhận phòng mới.
- Không cho đổi ngày nếu ngày nhận phòng hiện tại đã qua.
- Giới hạn số lần đổi theo Specification.
- Tính phí dựa trên số ngày báo trước của ngày nhận phòng hiện tại trước khi đổi.
- Cập nhật thông tin đơn và lưu từng lần đổi vào MySQL.
- API trả về phí lần đổi và lịch sử đổi của đơn.
- Lịch sử phải đọc lại được sau khi tải lại ứng dụng.

### 5.3. Hủy đơn và báo cáo

- Chỉ đơn `BOOKED` được hủy.
- Không cho hủy nếu ngày nhận phòng đã qua; hủy đúng ngày nhận phòng vẫn được.
- Tính phí phạt theo số ngày báo trước và số đêm thực tế.
- Phí phạt không được vượt quá số đêm của đơn.
- Tiền hoàn bằng tiền phòng trừ phí hủy; không hoàn phí đổi ngày đã thu.
- Cập nhật `cancelFee`, `refundAmount`, `cancelledDate` và trạng thái `CANCELLED`.
- Đơn đã hủy không được tiếp tục nhận phòng hoặc đổi ngày.
- Báo cáo ngày phải dựa trên dữ liệu MySQL và đúng công thức trong Specification.
- API báo cáo phải kiểm tra ngày đầu vào; thiếu ngày hoặc ngày sai phải trả HTTP 400.

### 5.4. Đổi phòng cùng hạng

Đây là quy tắc đề yêu cầu người làm bài tự quyết định.

- Không tự suy đoán hoặc tự chọn chính sách thay cho người dùng.
- Không triển khai nghiệp vụ đổi phòng trước khi quyết định được ghi trong Specification và được người dùng xác nhận.
- Khi triển khai, API phải thực hiện đúng quyết định đã duyệt; không được chỉ tạo endpoint hình thức.

## 6. Những điều không được tự ý làm

- Không sửa `sample-agent.diff`.
- Không sửa hoặc xóa `.env`.
- Không đưa mật khẩu, thông tin kết nối nhạy cảm hoặc secret vào source code, log, tài liệu hay Git.
- Không commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/`.
- Không thay đổi `HOMENEST_TODAY` chỉ để làm cho một ca kiểm thử dễ đạt.
- Không hardcode dữ liệu của 8 phòng hoặc 21 đơn mẫu.
- Không dùng ID mẫu như `1`, `6`, `12` làm điều kiện nghiệp vụ cố định.
- Không làm hỏng API tạo đơn, kiểm tra trùng phòng, lọc trạng thái hoặc danh sách phòng.
- Không tự ý thay đổi port Backend 8080 hoặc Frontend 5173.
- Không thêm dependency, thư viện UI, framework hoặc công cụ mới nếu không cần thiết và chưa được chấp thuận.
- Không refactor diện rộng ngoài phạm vi Task.
- Không chỉnh sửa Specification hoặc Plan để hợp thức hóa một implementation sai.

## 7. Quy trình thực hiện Task

Trước khi viết code:

1. Đọc `AGENTS.md`.
2. Đọc đúng Task trong Implementation Plan.
3. Đọc các tiêu chí Specification mà Task phụ trách.
4. Kiểm tra code hiện tại và các interface liên quan.
5. Xác định rõ file được phép sửa và các chức năng có thể bị ảnh hưởng.

Trong khi thực hiện:

1. Chỉ sửa những file cần thiết cho Task.
2. Giữ thay đổi nhỏ, dễ review.
3. Không làm Task tiếp theo khi chưa được giao.
4. Không sửa dữ liệu mẫu hoặc reset Database nếu không có yêu cầu.
5. Nếu gặp mâu thuẫn giữa yêu cầu, code hiện có và tài liệu đã duyệt, dừng lại và báo cáo thay vì tự đoán.

Sau khi thực hiện:

1. Chạy các lệnh Run/Expected của Task.
2. Chạy test phù hợp.
3. Build Backend/Frontend khi Task có ảnh hưởng tương ứng.
4. Kiểm tra diff và các file bị thay đổi.
5. Báo cáo file đã sửa, thay đổi chính, lệnh đã chạy, kết quả thực tế và phần chưa kiểm chứng.
6. Dừng để người dùng review.
7. Tuyệt đối không tự commit hoặc chuyển sang Task kế tiếp.

## 8. Lệnh kiểm tra thường dùng

Chạy lệnh tại đúng thư mục được chỉ dẫn.

### Backend – Windows PowerShell

Từ `homenest-booking/backend/`:

```powershell
.\gradlew.bat test
```

Chạy Backend:

```powershell
.\gradlew.bat bootRun
```

### Backend – macOS

Từ `homenest-booking/backend/`:

```bash
./gradlew test
./gradlew bootRun
```

### Frontend

Từ `homenest-booking/frontend/`:

Cài dependencies theo lockfile:

```bash
npm ci
```

Build:

```bash
npm run build
```

Chạy development server:

```bash
npm run dev
```

### Kiểm tra thay đổi Git

Từ repository root:

```bash
git status --short
git diff --check
git diff --stat
git diff --name-only
```

Không được báo build hoặc test thành công nếu chưa chạy lệnh và chưa quan sát kết quả.

## 9. Quy tắc báo cáo cho người dùng

Mỗi Task phải kết thúc bằng báo cáo gồm:

1. Task đã thực hiện.
2. File đã tạo hoặc sửa.
3. Tóm tắt thay đổi Backend, Database và Frontend nếu có.
4. Các lệnh kiểm thử thực tế đã chạy.
5. Kết quả từng lệnh và mã thoát nếu có.
6. Những trường hợp chưa kiểm tra hoặc còn lỗi.
7. Kết quả `git diff --stat` và danh sách file thay đổi.
8. Xác nhận không tự commit.

Không được dùng các câu như "đã kiểm tra đầy đủ", "đã đạt tất cả tiêu chí" nếu không có kết quả kiểm chứng tương ứng.

**Quy tắc cuối cùng:** Specification đã duyệt xác định hệ thống phải làm gì; Implementation Plan xác định Task được triển khai như thế nào; file này xác định cách agent làm việc. Không được tự ý thay thế quyết định của người dùng bằng suy đoán của agent.
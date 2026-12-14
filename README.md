# StudyMate

### Trợ lý học tập cá nhân từ tài liệu môn học

[![StudyMate CI](https://github.com/duongtran12/studymate-ai-product-development/actions/workflows/ci.yml/badge.svg)](https://github.com/duongtran12/studymate-ai-product-development/actions/workflows/ci.yml)

StudyMate giúp sinh viên tổ chức tài liệu theo môn học và ôn tập ngay trên nội dung đã tải lên. Một tài liệu PDF hoặc DOCX có thể được đọc lại, dùng làm căn cứ cho câu hỏi trong phiên học và liên kết với bài Quiz. Kết quả học tập được tập hợp trên trang tổng quan để người học biết mình đã làm gì và nên tiếp tục từ đâu.

Đây là đồ án phát triển sản phẩm AI của nhóm. Ứng dụng hiện có giao diện React, API Spring Boot và dữ liệu lưu trong PostgreSQL. Các tính năng AI dùng dịch vụ bên ngoài là tùy chọn; những phần cần khóa API được ghi rõ bên dưới.

## StudyMate có gì?

1. **Tổ chức môn học:** tạo môn, cập nhật thông tin và mở không gian học riêng cho từng môn.
2. **Xây thư viện tài liệu:** tải PDF/DOCX, theo dõi trạng thái xử lý và xem văn bản đã trích xuất. Tài liệu được gắn với môn học để dễ tìm lại.
3. **Học bằng câu hỏi:** mở phiên học, chọn tài liệu và đặt câu hỏi. Câu trả lời hiển thị đoạn nguồn liên quan; nếu tài liệu không cung cấp đủ căn cứ, ứng dụng thông báo giới hạn đó.
4. **Luyện tập với Quiz:** tạo một bộ nhiều câu hỏi thủ công, kết hợp trắc nghiệm và trả lời ngắn ngay cả khi môn học đã có Quiz; có thể tạo bản nháp trắc nghiệm từ tài liệu khi đã cấu hình dịch vụ AI. Bản nháp AI hiển thị đoạn trích nguồn để rà soát trước khi lưu. Người học có thể làm bài, xem đáp án và giải thích, làm lại và xem lịch sử kết quả. Câu trả lời ngắn hiện được chấm bằng so khớp văn bản, chưa hiểu các cách diễn đạt tương đương.
5. **Theo dõi tiến độ:** trang tổng quan hiển thị hoạt động gần đây, kết quả Quiz, mục tiêu học tập và gợi ý bước tiếp theo.

Ứng dụng cũng hỗ trợ đăng ký, đăng nhập, đăng xuất, cập nhật tên hiển thị và đổi mật khẩu.

## Xem StudyMate hoạt động

Một buổi học trên StudyMate bắt đầu từ việc tạo môn và đưa tài liệu vào thư viện. Từ đó, bạn có thể đặt câu hỏi theo nội dung đã tải lên và làm Quiz để tự kiểm tra kiến thức. Những đoạn quay dưới đây giới thiệu các thao tác chính.

### Bắt đầu với môn học

https://github.com/user-attachments/assets/aeae7ebe-9adf-4500-857d-58e5d17b2fbd

### Đưa tài liệu vào thư viện

https://github.com/user-attachments/assets/e3738e11-27d6-4e38-8327-bebbcc9b376a

### Hỏi đáp theo tài liệu

https://github.com/user-attachments/assets/011746f8-df74-4142-a7e3-dea147cb7a61

### Ôn tập bằng Quiz

https://github.com/user-attachments/assets/90999828-22c1-4570-a64f-8d35ee2019aa

Nếu muốn theo dõi toàn bộ hành trình, bản quay đầy đủ nằm trong [thư mục demo](docs/demo/video/). Video còn giới thiệu trang tổng quan, mục tiêu học tập, hồ sơ và tài khoản. Mười môn học xuất hiện trong video là dữ liệu mẫu phục vụ trình diễn. Tính năng tạo Quiz tự động cần cấu hình dịch vụ AI nên chưa xuất hiện trong bản demo này.

## Công nghệ và cách các phần kết nối

- **Frontend:** React, React Router và Vite. Trong môi trường phát triển, Vite chuyển các yêu cầu `/api` đến backend.
- **Backend:** Java 21, Spring Boot, Spring Security và Spring Data JDBC. Backend xử lý tài khoản, môn học, tài liệu, phiên học và Quiz.
- **Dữ liệu:** PostgreSQL 17; Flyway quản lý thay đổi cấu trúc cơ sở dữ liệu. Tệp tải lên được lưu trong thư mục dữ liệu cục bộ.
- **Xử lý tài liệu:** Apache PDFBox đọc PDF và Apache POI đọc DOCX. Nội dung trích xuất được chia thành các đoạn để tìm nguồn phù hợp cho câu hỏi.
- **Kiểm tra chất lượng:** JUnit cho backend, Vitest và ESLint cho frontend, Playwright cho hành trình học tập trên trình duyệt. GitHub Actions kiểm tra Flyway, hành trình API cốt lõi và hành trình trình duyệt trên PostgreSQL 17 sau mỗi lần push hoặc Pull Request.

## Chạy trên máy cá nhân

Hướng dẫn dưới đây dùng **PowerShell trên Windows**, từ thư mục gốc của dự án. Cần có **Java 21**, **Docker Desktop**, **Node.js 20+** và **pnpm**. Nếu `pnpm` chưa được nhận diện, chạy `npm install -g pnpm`, rồi mở terminal mới.

### 1. Khởi động PostgreSQL

```powershell
Copy-Item .env.example .env
```

Mở `.env`, đặt `POSTGRES_PASSWORD` và `SPRING_DATASOURCE_PASSWORD` thành **cùng một mật khẩu** dùng riêng trên máy. Sau đó chạy:

```powershell
docker compose up -d postgres
docker compose ps
```

Đợi dịch vụ `postgres` ở trạng thái `healthy`. Tệp `.env` chỉ dùng tại máy và không được đưa lên GitHub.

### 2. Chạy backend

Trong terminal thứ nhất, đặt mật khẩu đã chọn ở bước trên rồi chạy Spring Boot:

```powershell
$env:SPRING_DATASOURCE_PASSWORD = '<mật khẩu trong .env>'
.\mvnw.cmd spring-boot:run
```

Backend mặc định chạy tại `http://localhost:8080`. Spring Boot không tự đọc tệp `.env` của Docker Compose, vì vậy biến môi trường trong terminal này phải khớp với mật khẩu PostgreSQL.

### 3. Chạy frontend

Trong terminal thứ hai, vẫn tại thư mục gốc dự án:

```powershell
pnpm --dir frontend install
pnpm --dir frontend dev
```

Mở địa chỉ Vite in trên terminal, thường là `http://localhost:5173`. Nếu cổng đã được sử dụng, Vite có thể chọn cổng khác, chẳng hạn `5174`. Giữ cả hai terminal đang chạy khi dùng ứng dụng.

### 4. Thêm dữ liệu mẫu nếu cần

Bạn có thể đăng ký tài khoản mới và tự tạo môn học. Để có nhanh thư viện **10 môn học mẫu** như trong video, sau khi backend đã chạy, cài Python và `python-docx`, rồi chạy:

```powershell
python -m pip install python-docx
python .\scripts\seed_demo_library.py
```

Script thêm dữ liệu cho tài khoản **Demo Student** của môi trường `dev`; tài khoản vừa đăng ký sẽ có thư viện riêng và không tự thấy bộ dữ liệu này. Script bỏ qua những mục mẫu đã tồn tại, nên có thể chạy lại. Xem [chi tiết bộ dữ liệu demo](docs/demo/README.md).

### Nếu chạy không lên

- **Backend không kết nối được PostgreSQL:** kiểm tra Docker Desktop, `docker compose ps` và mật khẩu trong `.env` so với `$env:SPRING_DATASOURCE_PASSWORD` của đúng terminal chạy backend.
- **PowerShell báo không tìm thấy `pnpm`:** cài bằng `npm install -g pnpm` và mở terminal mới.
- **Giao diện mở được nhưng không tải dữ liệu:** kiểm tra backend còn chạy ở cổng `8080`; frontend gọi API qua cấu hình proxy của Vite.

Xem thêm [hướng dẫn môi trường phát triển](docs/DEVELOPMENT.md) để biết cấu hình và tài khoản demo.

## Cấu hình AI và giới hạn hiện tại

Theo cấu hình mặc định, StudyMate tìm các đoạn liên quan trong tài liệu và trả về nội dung có trích dẫn mà không cần khóa API. Khi bật dịch vụ tương thích OpenAI, ứng dụng có thể diễn đạt lại câu trả lời dựa trên các đoạn tìm được và hỗ trợ tạo Quiz từ tài liệu. Nếu dịch vụ không khả dụng, phần hỏi đáp quay về kết quả có căn cứ từ tài liệu. Xem [cách cấu hình dịch vụ AI](docs/AI_PROVIDER_SETUP.md); không đưa khóa API vào commit.

- Tài liệu cần có văn bản có thể trích xuất. PDF chỉ chứa ảnh quét chưa được hỗ trợ OCR.
- Tệp tải lên được giới hạn **10 MB** theo cấu hình hiện tại.
- Bộ 10 môn học mẫu chỉ phục vụ trình diễn và kiểm thử cục bộ.

## Kiểm tra chất lượng

Trước khi đẩy thay đổi, chạy từ thư mục gốc:

```powershell
.\scripts\verify.ps1 -FrontendRunner pnpm
```

Lệnh này chạy kiểm thử backend, kiểm thử frontend, ESLint và build frontend. [StudyMate CI](https://github.com/duongtran12/studymate-ai-product-development/actions/workflows/ci.yml) chạy lại các bước kiểm tra trên GitHub.

Để chạy thêm hành trình trên trình duyệt, hãy khởi động PostgreSQL và backend theo các bước bên trên, cài frontend bằng `pnpm --dir frontend install`, rồi chạy `pnpm --dir frontend e2e` từ thư mục gốc. Lệnh sẽ tự mở Vite và dùng Chrome trên máy; CI dùng Chromium. Bài kiểm tra tạo tài khoản và dữ liệu thử, vì vậy nên dùng cơ sở dữ liệu dành riêng cho kiểm thử.

## Tài liệu trong kho mã

- [Yêu cầu sản phẩm (PRD)](docs/PRD.md)
- [Hướng dẫn phát triển](docs/DEVELOPMENT.md)
- [Chuẩn bị dữ liệu và bản demo](docs/demo/README.md)
- [Kịch bản trình diễn](docs/demo/DEMO_SCRIPT.md)
- [Checklist nghiệm thu phiên bản hiện tại](docs/quality/CURRENT_ACCEPTANCE_CHECKLIST.md)
- [Minh chứng quá trình theo đề cương](docs/PROCESS_AND_GRADING_EVIDENCE.md)
- [Đánh giá thử độ chính xác trích dẫn](docs/evaluation/GROUNDING_BASELINE.md)
- [Đo thời gian hỏi đáp trên trình duyệt với dữ liệu mô phỏng](docs/evaluation/SYNTHETIC_BROWSER_BENCHMARK.md)
- [Kết quả và dữ liệu thô của lần đo trên PostgreSQL](docs/evaluation/results/2026-12-05-synthetic-browser.md)
- [Cấu hình dịch vụ AI](docs/AI_PROVIDER_SETUP.md)

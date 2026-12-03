# StudyMate — Trợ lý học tập từ tài liệu môn học

[![StudyMate CI](https://github.com/duongtran12/studymate-ai-product-development/actions/workflows/ci.yml/badge.svg)](https://github.com/duongtran12/studymate-ai-product-development/actions/workflows/ci.yml)

StudyMate giúp sinh viên quản lý môn học và biến tài liệu PDF/DOCX thành một quy trình ôn tập: tải tài liệu, đọc nội dung được trích xuất, hỏi đáp kèm nguồn, làm Quiz và theo dõi tiến độ. Ứng dụng gồm backend Spring Boot, giao diện React và cơ sở dữ liệu PostgreSQL.

## Video demo

[![Xem video demo StudyMate](docs/demo/video/studymate-demo-preview.jpg)](docs/demo/video/studymate-full-demo-silent.mp4)

**[Mở video demo đầy đủ (MP4, 7 phút 51 giây, không có tiếng)](docs/demo/video/studymate-full-demo-silent.mp4)**

Video đi theo một hành trình sử dụng thực tế: xem dashboard và mục tiêu học tập; tạo, sửa môn học; tải và xem trước tài liệu DOCX; mở phiên học, hỏi có nguồn trích dẫn và thử câu hỏi ngoài phạm vi tài liệu; tạo Quiz thủ công từ tài liệu, làm sai rồi làm lại để xem phản hồi và lịch sử; cập nhật hồ sơ; đăng ký, đăng xuất, đăng nhập và đổi mật khẩu. Dữ liệu 10 môn học trong phần đầu là dữ liệu mẫu cục bộ, không phải học liệu chính thức.

> Tính năng tạo Quiz tự động cần cấu hình dịch vụ AI và khóa API. Bản demo chạy với cấu hình mặc định không có khóa AI, nên giao diện hiển thị trạng thái chưa bật và dùng đường tạo Quiz thủ công. Phần hỏi đáp có căn cứ từ tài liệu vẫn được minh họa trong video.

## Chức năng

- **Tài khoản:** đăng ký, đăng nhập, đăng xuất, sửa tên hiển thị và đổi mật khẩu.
- **Môn học:** tạo, sửa, mở chi tiết và quản lý môn học.
- **Tài liệu:** tải PDF/DOCX, theo dõi xử lý, lọc và xem nội dung đã trích xuất.
- **Phiên học:** chọn tài liệu, đặt câu hỏi, xem câu trả lời có trích dẫn và lịch sử trao đổi. Khi tài liệu không đủ căn cứ, ứng dụng báo thiếu thông tin.
- **Quiz:** tạo thủ công hoặc tạo từ tài liệu khi AI được cấu hình; làm bài, xem giải thích đáp án, làm lại và theo dõi kết quả.
- **Tổng quan:** thống kê hoạt động, tiến độ Quiz, mục tiêu học tập và gợi ý việc nên làm tiếp.

## Công nghệ

- Backend: Java 21, Spring Boot, Spring Data JDBC, Flyway.
- Database: PostgreSQL 17, Docker Compose cho môi trường phát triển.
- Frontend: React, Vite.
- Kiểm tra chất lượng: JUnit, Vitest, ESLint và GitHub Actions.

## Chạy trên máy cá nhân

Cần cài **Java 21**, **Docker Desktop**, **Node.js 20+** và **pnpm**. Nếu PowerShell báo không tìm thấy `pnpm`, chạy `npm install -g pnpm` rồi mở terminal mới. Mở terminal ở thư mục gốc dự án.

1. Tạo file cấu hình:

   ```powershell
   Copy-Item .env.example .env
   ```

   Mở `.env`, sửa `POSTGRES_PASSWORD` và `SPRING_DATASOURCE_PASSWORD` thành **cùng một mật khẩu riêng trên máy bạn**. Sau đó khởi động PostgreSQL:

   ```powershell
   docker compose up -d postgres
   docker compose ps
   ```

2. Mở terminal thứ nhất để chạy backend. Giá trị biến môi trường phải trùng với mật khẩu vừa đặt trong `.env`:

   ```powershell
   $env:SPRING_DATASOURCE_PASSWORD = '<mật khẩu trong .env>'
   .\mvnw.cmd spring-boot:run
   ```

3. Mở terminal thứ hai để chạy frontend:

   ```powershell
   pnpm --dir frontend install
   pnpm --dir frontend dev
   ```

4. Mở địa chỉ Vite in trên terminal, thông thường là `http://localhost:5173`. Nếu cổng này đang được dùng, Vite có thể chuyển sang cổng khác, chẳng hạn `5174`.

Muốn có thư viện **10 môn học mẫu** như đầu video, chạy thêm `python .\scripts\seed_demo_library.py` sau khi backend đã khởi động. Script cần gói Python `python-docx` và chỉ tạo dữ liệu mẫu còn thiếu cho tài khoản Demo Student trong môi trường `dev`. Xem [hướng dẫn dữ liệu demo](docs/demo/README.md) và [hướng dẫn phát triển](docs/DEVELOPMENT.md) để biết thêm chi tiết.

## Kiểm tra trước khi đẩy code

```powershell
.\scripts\verify.ps1 -FrontendRunner pnpm
```

Lệnh này chạy kiểm thử backend, kiểm thử frontend, ESLint và bản build. GitHub Actions chạy lại các bước kiểm tra cho mỗi lần push và Pull Request. Xem [trạng thái CI](https://github.com/duongtran12/studymate-ai-product-development/actions).

## Tài liệu dự án

- [Cách chuẩn bị demo và tài liệu mẫu](docs/demo/README.md)
- [Kịch bản thuyết trình](docs/demo/DEMO_SCRIPT.md)
- [Hướng dẫn môi trường phát triển](docs/DEVELOPMENT.md)

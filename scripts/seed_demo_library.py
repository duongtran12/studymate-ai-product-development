"""Populate the local dev account with a small, usable StudyMate learning library."""

import io
import json
import os
import sys
import urllib.error
import urllib.request
from pathlib import Path

from docx import Document
from docx.shared import Cm, Pt


ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "data" / "demo-library"
BASE_URL = "http://localhost:8080/api/v1"
HEADERS = {}
DOCX_TYPE = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

# Each entry contains one concrete concept, its explanation, and a matching quiz.
SUBJECTS = [
    ("KTPM01", "Kiểm thử phần mềm", "Ôn tập kiểm thử đơn vị từ tài liệu", "kiem-thu-phan-mem",
     "Kiểm thử đơn vị", "Unit Test kiểm tra một hàm hoặc một lớp trong phạm vi cô lập. Bài kiểm thử chuẩn bị dữ liệu, thực hiện hành động và đối chiếu kết quả mong đợi theo mẫu Arrange, Act, Assert. Mock giúp thay thế phụ thuộc bên ngoài để phép thử chạy nhanh và ổn định.",
     "Unit Test chủ yếu kiểm tra điều gì?", ["Một phần nhỏ và cô lập của chương trình", "Toàn bộ hạ tầng triển khai", "Chất lượng đường truyền mạng", "Mọi trang giao diện cùng lúc"], 0),
    ("AI2025", "Phát triển sản phẩm AI", "Từ nhu cầu người học đến đánh giá sản phẩm AI.", "phat-trien-san-pham-ai",
     "Vòng đời sản phẩm AI", "Một sản phẩm AI bắt đầu từ vấn đề và người dùng, sau đó xác định dữ liệu, thiết kế trải nghiệm, xây dựng bản nhỏ có thể kiểm chứng và đo chất lượng trên tình huống thật. Cần ghi nhận cả độ chính xác, độ hữu ích, rủi ro sai lệch và phản hồi của người dùng trước khi mở rộng.",
     "Bước đầu tiên khi phát triển sản phẩm AI là gì?", ["Xác định vấn đề và người dùng", "Chọn màu logo", "Triển khai ngay lên máy chủ", "Thu thập mọi dữ liệu có thể"], 0),
    ("CSDL01", "Cơ sở dữ liệu", "Mô hình quan hệ, SQL và thiết kế dữ liệu.", "co-so-du-lieu",
     "Khóa và quan hệ", "Trong cơ sở dữ liệu quan hệ, khóa chính định danh duy nhất một bản ghi. Khóa ngoại tham chiếu đến khóa chính của bảng khác để biểu diễn quan hệ. Chuẩn hóa giúp giảm dữ liệu lặp và hạn chế bất nhất khi cập nhật; truy vấn SQL JOIN kết hợp các bảng theo điều kiện liên kết.",
     "Khóa ngoại dùng để làm gì?", ["Liên kết bản ghi giữa các bảng", "Mã hóa toàn bộ cơ sở dữ liệu", "Sắp xếp kết quả mặc định", "Xóa mọi bản ghi trùng"], 0),
    ("KTPM02", "Kiến trúc phần mềm", "Thiết kế hệ thống và phân chia trách nhiệm thành phần.", "kien-truc-phan-mem",
     "Phân tầng ứng dụng", "Kiến trúc phân tầng chia giao diện, nghiệp vụ và truy cập dữ liệu thành các phần có trách nhiệm rõ ràng. Controller tiếp nhận yêu cầu HTTP, service xử lý quy tắc nghiệp vụ và repository làm việc với dữ liệu. Phụ thuộc một chiều giúp dễ kiểm thử và thay đổi từng phần.",
     "Trong kiến trúc phân tầng, service thường chịu trách nhiệm gì?", ["Xử lý quy tắc nghiệp vụ", "Vẽ mọi màn hình", "Lưu khóa bí mật vào mã nguồn", "Thay thế hệ điều hành"], 0),
    ("JAVA01", "Lập trình Java", "Lớp, đối tượng và các nguyên lý hướng đối tượng.", "lap-trinh-java",
     "Đóng gói trong Java", "Đóng gói che giấu trạng thái bên trong đối tượng và cho phép truy cập qua phương thức có kiểm soát. Một lớp Java mô tả thuộc tính và hành vi; đối tượng là một thể hiện của lớp. Từ khóa private hạn chế truy cập trực tiếp vào trường dữ liệu từ bên ngoài lớp.",
     "Từ khóa nào thường dùng để ẩn trường dữ liệu trong Java?", ["private", "public", "static", "final"], 0),
    ("WEB01", "Phát triển Web", "Frontend, API và luồng yêu cầu giữa trình duyệt với máy chủ.", "phat-trien-web",
     "Luồng request và response", "Trình duyệt gửi HTTP request đến API; máy chủ xử lý và trả HTTP response cùng mã trạng thái. React quản lý giao diện theo component và state. Khi frontend gọi API, cần xử lý trạng thái tải, lỗi và thành công để người dùng hiểu điều gì đang xảy ra.",
     "API trả thông tin gì sau khi xử lý yêu cầu?", ["HTTP response và mã trạng thái", "Chỉ tên thư mục dự án", "Mật khẩu của máy chủ", "Một cửa sổ hệ điều hành"], 0),
    ("CTDL01", "Cấu trúc dữ liệu", "Mảng, danh sách và cách chọn cấu trúc theo bài toán.", "cau-truc-du-lieu",
     "Mảng và danh sách liên kết", "Mảng cho phép truy cập phần tử theo chỉ số nhanh, nhưng chèn giữa mảng thường phải dịch chuyển các phần tử. Danh sách liên kết gồm các nút nối với nhau; chèn nút khi đã có vị trí có thể thuận tiện hơn, còn truy cập theo chỉ số cần đi qua các nút.",
     "Ưu điểm thường gặp của mảng là gì?", ["Truy cập nhanh theo chỉ số", "Không dùng bộ nhớ", "Tự động sắp xếp", "Không có giới hạn kích thước"], 0),
    ("HDH01", "Hệ điều hành", "Tiến trình, luồng và quản lý tài nguyên hệ thống.", "he-dieu-hanh",
     "Tiến trình và luồng", "Tiến trình là một chương trình đang thực thi với không gian tài nguyên riêng. Luồng là đơn vị thực thi bên trong tiến trình; nhiều luồng có thể chia sẻ bộ nhớ của cùng tiến trình. Hệ điều hành lập lịch CPU và quản lý bộ nhớ để nhiều công việc cùng hoạt động.",
     "Các luồng trong cùng một tiến trình thường chia sẻ gì?", ["Không gian bộ nhớ của tiến trình", "Mọi tài khoản người dùng", "Ổ cứng của máy khác", "Mã nguồn của hệ điều hành"], 0),
    ("MMT01", "Mạng máy tính", "Giao thức, địa chỉ và truyền dữ liệu giữa các thiết bị.", "mang-may-tinh",
     "TCP và IP", "IP chịu trách nhiệm địa chỉ và định tuyến gói tin qua mạng. TCP tạo kết nối và hỗ trợ truyền dữ liệu đáng tin cậy, đúng thứ tự. HTTP là giao thức ứng dụng dùng cho trao đổi dữ liệu web và thường chạy trên TCP hoặc các giao thức truyền tải phù hợp.",
     "TCP chủ yếu hỗ trợ điều gì?", ["Truyền dữ liệu đáng tin cậy và đúng thứ tự", "Vẽ giao diện web", "Lưu bản ghi trong bảng SQL", "Biên dịch mã Java"], 0),
    ("ML01", "Nhập môn học máy", "Dữ liệu huấn luyện, đánh giá và khả năng tổng quát hóa.", "nhap-mon-hoc-may",
     "Tập huấn luyện và tập kiểm tra", "Tập huấn luyện dùng để mô hình học từ ví dụ. Tập kiểm tra được giữ riêng nhằm đánh giá khả năng dự đoán trên dữ liệu chưa thấy. Nếu mô hình chỉ ghi nhớ dữ liệu huấn luyện nhưng kém trên tập kiểm tra, đó là dấu hiệu quá khớp.",
     "Tập kiểm tra dùng để làm gì?", ["Đánh giá mô hình trên dữ liệu chưa thấy", "Lưu mật khẩu người dùng", "Thay thế tập huấn luyện", "Chọn màu giao diện"], 0),
]


def request(path, method="GET", payload=None, content_type="application/json"):
    body = None if payload is None else (payload if isinstance(payload, bytes) else json.dumps(payload, ensure_ascii=False).encode("utf-8"))
    headers = {**HEADERS, **({"Content-Type": content_type} if body is not None else {})}
    try:
        with urllib.request.urlopen(urllib.request.Request(BASE_URL + path, data=body, headers=headers, method=method), timeout=30) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"{method} {path}: {error.code} {error.read().decode('utf-8', errors='replace')}") from error


def document_bytes(name, concept, explanation, question, answer):
    doc = Document()
    section = doc.sections[0]
    section.top_margin = section.bottom_margin = Cm(2.2)
    section.left_margin = section.right_margin = Cm(2.4)
    normal = doc.styles["Normal"]
    normal.font.name = "Arial"
    normal.font.size = Pt(11)
    normal.paragraph_format.space_after = Pt(7)
    doc.add_heading(f"{name}: {concept}", 0)
    doc.add_paragraph("Ghi chú ôn tập StudyMate. Tài liệu mẫu để thực hành hỏi đáp và Quiz.")
    doc.add_heading("Kiến thức trọng tâm", level=1)
    doc.add_paragraph(explanation)
    doc.add_heading("Ví dụ ôn tập", level=1)
    doc.add_paragraph(f"Câu hỏi: {question}")
    doc.add_paragraph(f"Gợi ý trả lời: {answer}.")
    doc.add_heading("Tự kiểm tra", level=1)
    doc.add_paragraph("Đọc lại kiến thức trọng tâm, giải thích bằng lời của bạn và làm Quiz trong StudyMate.")
    output = io.BytesIO()
    doc.save(output)
    return output.getvalue()


def upload(course_id, filename, content):
    boundary = "studymate-demo-boundary"
    body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{filename}\"\r\n"
            f"Content-Type: {DOCX_TYPE}\r\n\r\n").encode() + content + f"\r\n--{boundary}--\r\n".encode()
    return request(f"/courses/{course_id}/documents", "POST", body, f"multipart/form-data; boundary={boundary}")


def main():
    credentials = {
        "email": os.environ.get("STUDYMATE_DEMO_EMAIL", "demo@studymate.local"),
        "password": os.environ.get("STUDYMATE_DEMO_PASSWORD", "studymate-demo"),
    }
    HEADERS["Authorization"] = "Bearer " + request("/auth/login", "POST", credentials)["token"]
    OUTPUT.mkdir(parents=True, exist_ok=True)
    courses = {item["code"]: item for item in request("/courses")}
    for code, name, description, slug, concept, explanation, question, options, correct_index in SUBJECTS:
        if code not in courses:
            courses[code] = request("/courses", "POST", {"name": name, "code": code, "description": description})
        course_id = courses[code]["id"]
        documents = request(f"/courses/{course_id}/documents")
        filename = f"studymate-{slug}.docx"
        document = next((item for item in documents if item["fileName"] == filename and item["processingStatus"] == "READY"), None)
        if document is None:
            content = document_bytes(name, concept, explanation, question, options[correct_index])
            (OUTPUT / filename).write_bytes(content)
            document = upload(course_id, filename, content)
            if document["processingStatus"] != "READY":
                raise RuntimeError(f"Document did not become ready: {filename}")
        quizzes = request(f"/courses/{course_id}/quizzes")
        quiz_title = f"Ôn tập {concept.lower()}"
        if not any(item["title"] == quiz_title for item in quizzes):
            request(f"/courses/{course_id}/quizzes", "POST", {"title": quiz_title, "documentIds": [document["id"]],
                "questions": [{"questionText": question, "options": options, "answerText": options[correct_index],
                               "explanation": explanation}]})
        sessions = request(f"/study-sessions?courseId={course_id}")
        session_title = f"Hỏi đáp {concept.lower()}"
        if not any(item["title"] == session_title for item in sessions):
            session = request("/study-sessions", "POST", {"courseId": course_id, "title": session_title, "documentIds": [document["id"]]})
            request(f"/study-sessions/{session['id']}/messages", "POST", {"question": question})
        print(f"OK {code}")
    print(f"Demo library is ready for {credentials['email']}.")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(error, file=sys.stderr)
        sys.exit(1)

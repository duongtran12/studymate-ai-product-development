import { expect, test } from "@playwright/test";
import path from "node:path";
import { fileURLToPath } from "node:url";

const demoDocument = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../../docs/demo/studymate-demo-unit-testing.docx");
const documentName = "studymate-demo-unit-testing.docx";

async function prepareCourseWithDocument(page) {
  await page.goto("/");
  await expect(page).toHaveURL(/\/login$/);
  await page.getByRole("link", { name: "Tạo tài khoản" }).click();
  await page.getByLabel("Email").fill(`browser-${Date.now()}@example.test`);
  await page.getByLabel("Mật khẩu", { exact: true }).fill("safe-password-123");
  await page.getByLabel("Xác nhận mật khẩu").fill("safe-password-123");
  await page.getByRole("button", { name: "Tạo tài khoản" }).click();
  await expect(page.getByRole("heading", { name: "Hôm nay học gì?" })).toBeVisible();

  const navigation = page.getByRole("navigation");
  await navigation.getByRole("link", { name: "Môn học" }).click();
  await page.getByRole("button", { name: "+ Tạo môn học" }).click();
  await page.getByLabel("Tên môn học").fill("Kiểm thử trình duyệt");
  await page.getByLabel("Mã môn học").fill("E2E101");
  await page.getByRole("button", { name: "Thêm môn học" }).click();
  await expect(page.getByRole("heading", { name: "Kiểm thử trình duyệt" })).toBeVisible();

  await navigation.getByRole("link", { name: "Tài liệu" }).click();
  await expect(page.locator("#document-upload")).toBeEnabled();
  await page.locator("#document-upload").setInputFiles(demoDocument);
  const documentRow = page.locator(".document-row").filter({ hasText: documentName });
  await expect(documentRow.getByText("Sẵn sàng")).toBeVisible();
  await documentRow.getByRole("button", { name: "Xem nội dung" }).click();
  await expect(documentRow.getByText(/StudyMate đã trích xuất/)).toBeVisible();
  return navigation;
}

test("live document Quiz generates a sourced draft and saves it", async ({ page }) => {
  test.skip(process.env.STUDYMATE_LIVE_QUIZ !== "1", "Requires a running model");
  test.setTimeout(360_000);
  const navigation = await prepareCourseWithDocument(page);
  await navigation.getByRole("link", { name: "Quiz" }).click();
  await page.getByLabel("Số câu").selectOption("1");
  await page.getByRole("checkbox", { name: documentName }).check();
  const response = page.waitForResponse(r => r.url().endsWith("/quizzes/generate") && r.request().method() === "POST", { timeout: 300_000 });
  await page.getByRole("button", { name: "Tạo quiz từ tài liệu" }).click();
  expect((await response).status()).toBe(200);
  await expect(page.locator(".ai-source-quote")).toContainText(/Tài liệu #\d+/);
  await page.getByRole("button", { name: "Lưu Quiz" }).click();
  await expect(page.getByRole("heading", { name: "Ôn tập tự động" })).toBeVisible();
  await page.reload();
  await expect(page.getByRole("radio")).toHaveCount(4);
});

test("learner can register, study a document and finish a mixed two-question quiz", async ({ page }) => {
  const navigation = await prepareCourseWithDocument(page);

  await navigation.getByRole("link", { name: "Phiên học" }).click();
  await page.getByRole("checkbox", { name: new RegExp(documentName) }).check();
  await page.getByLabel("Đặt câu hỏi từ tài liệu đã chọn").fill("Unit Test kiểm tra phần nào của phần mềm?");
  await page.getByRole("button", { name: "Gửi câu hỏi" }).click();
  await expect(page.getByText("Có căn cứ từ tài liệu")).toBeVisible();
  await expect(page.getByText(`Nguồn: ${documentName}`)).toBeVisible();
  await page.getByLabel("Đặt câu hỏi từ tài liệu đã chọn").fill("Kiểm thử trong y tế dùng thuốc nào?");
  await page.getByRole("button", { name: "Gửi câu hỏi" }).click();
  await expect(page.getByText("Chưa đủ căn cứ", { exact: true })).toBeVisible();

  await navigation.getByRole("link", { name: "Quiz" }).click();
  await page.getByRole("button", { name: "Tạo quiz thủ công" }).click();
  const creator = page.locator("form.course-create-form");
  await creator.getByLabel("Tên bộ quiz").fill("Ôn tập kiểm thử");
  await creator.getByLabel("Loại câu hỏi").selectOption("SHORT_ANSWER");
  await creator.getByLabel("Câu hỏi", { exact: true }).fill("Unit Test gồm ba bước nào?");
  await creator.getByLabel("Đáp án đúng").fill("Arrange Act Assert");
  await creator.getByRole("button", { name: "+ Thêm câu hỏi" }).click();
  const secondQuestion = creator.getByRole("group", { name: "Câu 2" });
  await secondQuestion.getByLabel("Câu hỏi", { exact: true }).fill("Unit Test kiểm tra gì?");
  await secondQuestion.getByLabel("Các lựa chọn (mỗi dòng một lựa chọn)").fill("Một phần nhỏ của chương trình\nToàn bộ hệ thống");
  await secondQuestion.getByLabel("Đáp án đúng").fill("Một phần nhỏ của chương trình");
  await creator.getByRole("checkbox", { name: documentName }).check();
  await creator.getByRole("button", { name: "Tạo quiz", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Ôn tập kiểm thử" })).toBeVisible();
  await page.getByLabel("Câu trả lời ngắn").fill("Arrange Act Assert");
  await page.getByRole("radio", { name: "Một phần nhỏ của chương trình" }).check();
  await page.getByRole("button", { name: "Nộp câu trả lời" }).click();
  await expect(page.getByText("Đúng rồi")).toHaveCount(2);
  await expect(page.getByText(/đạt 100%/)).toBeVisible();
  await page.screenshot({ path: "test-results/browser-quiz-success.png", fullPage: true });

  await page.reload();
  await expect(page.getByRole("heading", { name: "Ôn tập kiểm thử" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "Lịch sử làm bài" })).toBeVisible();
  await page.getByRole("button", { name: "Đăng xuất" }).click();
  await expect(page).toHaveURL(/\/login$/);
  await page.goto("/courses");
  await expect(page).toHaveURL(/\/login$/);
});

test("mobile learner can reach profile and sign out", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/register");
  await page.getByLabel("Email").fill(`mobile-${Date.now()}@example.test`);
  await page.getByLabel("Mật khẩu", { exact: true }).fill("safe-password-123");
  await page.getByLabel("Xác nhận mật khẩu").fill("safe-password-123");
  await page.getByRole("button", { name: "Tạo tài khoản" }).click();
  await expect(page.getByRole("heading", { name: "Hôm nay học gì?" })).toBeVisible();
  await page.getByRole("navigation", { name: "Điều hướng di động" }).getByRole("link", { name: "Hồ sơ" }).click();
  await expect(page.getByRole("heading", { name: "Hồ sơ cá nhân" })).toBeVisible();
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  await page.getByRole("button", { name: "Đăng xuất" }).click();
  await expect(page).toHaveURL(/\/login$/);
});

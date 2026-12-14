import { expect, test } from "@playwright/test";
import { execFileSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { performance } from "node:perf_hooks";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../..");
const output = path.join(root, "frontend/test-results");
const fixtures = path.join(output, "evaluation-fixtures");

const cases = [
  ["software-testing.docx", "What does a unit test check?"],
  ["software-testing.docx", "What data does Arrange prepare?"],
  ["software-testing.docx", "Which behavior does Act call?"],
  ["software-testing.docx", "What results does Assert compare?"],
  ["software-testing.docx", "What external dependency can a mock replace?"],
  ["software-testing.docx", "Why should unit tests run quickly?"],
  ["software-testing.docx", "What cooperation does an integration test check?"],
  ["software-testing.docx", "Which journey does an end-to-end test exercise?"],
  ["software-testing.docx", "What does a regression test catch after a change?"],
  ["software-testing.docx", "Why is test isolation useful?"],
  ["relational-databases.docx", "What does a primary key identify?"],
  ["relational-databases.docx", "What does a foreign key reference?"],
  ["relational-databases.docx", "How does a SQL JOIN combine rows?"],
  ["relational-databases.docx", "What can an index speed up?"],
  ["relational-databases.docx", "What does a database transaction group?"],
  ["relational-databases.docx", "What does ROLLBACK reverse?"],
  ["relational-databases.docx", "What does a unique constraint prevent?"],
  ["relational-databases.docx", "What does normalization reduce?"],
  ["relational-databases.docx", "What does a repository read and write?"],
  ["relational-databases.docx", "What does a migration change?"],
  ["computer-networks.docx", "What does IP do with packets?"],
  ["computer-networks.docx", "What delivery does TCP provide?"],
  ["computer-networks.docx", "What does UDP not guarantee?"],
  ["computer-networks.docx", "What does DNS translate?"],
  ["computer-networks.docx", "What is HTTP used for?"],
  ["computer-networks.docx", "What protects HTTPS traffic?"],
  ["computer-networks.docx", "What does a router forward?"],
  ["computer-networks.docx", "What is network latency?"],
  ["computer-networks.docx", "What does bandwidth describe?"],
  ["computer-networks.docx", "What does a firewall filter?"],
];

const outOfScopeQuestions = [
  "Which chemotherapy drug does a unit test prescribe?",
  "How does a database transaction treat cancer?",
  "Does TCP provide medication dosage?",
  "What SQL injection attack is described here?",
  "How does DNS schedule hospital appointments?",
  "Which firewall rule identifies a patient's allergy?",
  "What does normalization say about patient records?",
  "What is the best cryptocurrency to buy?",
  "Which university offers this course?",
  "How many exam credits are required?",
];

function percentile(sorted, fraction) {
  return sorted[Math.ceil(sorted.length * fraction) - 1] ?? null;
}

test("synthetic browser response-time benchmark", async ({ page, browser }) => {
  test.setTimeout(360_000);
  fs.mkdirSync(output, { recursive: true });
  execFileSync(process.platform === "win32" ? "python" : "python3", [path.join(root, "scripts/create_evaluation_fixtures.py"), fixtures]);

  await page.goto("/register");
  await page.getByLabel("Email").fill(`benchmark-${Date.now()}@example.test`);
  await page.getByLabel("Mật khẩu", { exact: true }).fill("benchmark-password-123");
  await page.getByLabel("Xác nhận mật khẩu").fill("benchmark-password-123");
  await page.getByRole("button", { name: "Tạo tài khoản" }).click();
  await expect(page.getByRole("heading", { name: "Hôm nay học gì?" })).toBeVisible();

  const navigation = page.getByRole("navigation");
  await navigation.getByRole("link", { name: "Môn học" }).click();
  await page.getByRole("button", { name: "+ Tạo môn học" }).click();
  await page.getByLabel("Tên môn học").fill("Synthetic evaluation course");
  await page.getByLabel("Mã môn học").fill("BENCH101");
  await page.getByRole("button", { name: "Thêm môn học" }).click();
  await expect(page.getByRole("heading", { name: "Synthetic evaluation course" })).toBeVisible();
  await navigation.getByRole("link", { name: "Tài liệu" }).click();
  for (const name of [...new Set(cases.map(([document]) => document))]) {
    await expect(page.locator("#document-upload")).toBeEnabled();
    await page.locator("#document-upload").setInputFiles(path.join(fixtures, name));
    await expect(page.locator(".document-row").filter({ hasText: name }).getByText("Sẵn sàng")).toBeVisible();
  }

  await navigation.getByRole("link", { name: "Phiên học" }).click();
  for (const name of [...new Set(cases.map(([document]) => document))]) {
    await page.getByRole("checkbox", { name: new RegExp(name.replaceAll(".", "\\.")) }).check();
  }

  const observations = [];
  const outOfScope = [];
  const assistants = page.locator(".message-assistant");
  try {
    for (const [expectedDocument, question] of cases) {
      const count = observations.length;
      await page.getByLabel("Đặt câu hỏi từ tài liệu đã chọn").fill(question);
      const start = performance.now();
      await page.getByRole("button", { name: "Gửi câu hỏi" }).click();
      await expect(assistants).toHaveCount(count + 1, { timeout: 30_000 });
      const last = assistants.last();
      await expect(last.locator(".grounding-status")).toBeVisible();
      const status = await last.locator(".grounding-status").innerText();
      if (status === "Có căn cứ từ tài liệu") await expect(last.locator(".citation").first()).toBeVisible();
      const elapsedMs = Math.round(performance.now() - start);
      observations.push({ question, expectedDocument, elapsedMs, status,
        answer: await last.locator("div").first().innerText(),
        citations: await last.locator(".citation strong").allInnerTexts() });
    }
    for (const question of outOfScopeQuestions) {
      await page.getByLabel("Đặt câu hỏi từ tài liệu đã chọn").fill(question);
      await page.getByRole("button", { name: "Gửi câu hỏi" }).click();
      await expect(assistants).toHaveCount(cases.length + outOfScope.length + 1, { timeout: 30_000 });
      const last = assistants.last();
      outOfScope.push({ question, status: await last.locator(".grounding-status").innerText(),
        answer: await last.locator("div").first().innerText(),
        citations: await last.locator(".citation strong").allInnerTexts() });
    }
    expect(outOfScope.every((row) => row.status === "Chưa đủ căn cứ" && row.citations.length === 0)).toBe(true);
  } finally {
    const times = observations.map((row) => row.elapsedMs).sort((a, b) => a - b);
    const result = {
      kind: "synthetic automated browser benchmark; not an independent user study or PRD acceptance result",
      commit: process.env.GITHUB_SHA ?? "local",
      recordedAt: new Date().toISOString(),
      browser: `${browser.browserType().name()} ${browser.version()}`,
      database: process.env.CI ? "PostgreSQL 17 CI service" : "local configured database",
      provider: "default lexical path",
      expectedCases: cases.length,
      completedCases: observations.length,
      medianMs: percentile(times, 0.5),
      p95Ms: percentile(times, 0.95),
      maxMs: times.at(-1) ?? null,
      underTenSeconds: observations.filter((row) => row.elapsedMs < 10_000).length,
      firstMs: observations[0]?.elapsedMs ?? null,
      citedExpectedDocument: observations.filter((row) => row.citations.some((citation) => citation.includes(row.expectedDocument))).length,
      observations,
      outOfScopeExpected: outOfScopeQuestions.length,
      outOfScopeAbstained: outOfScope.filter((row) => row.status === "Chưa đủ căn cứ" && row.citations.length === 0).length,
      outOfScope,
    };
    fs.writeFileSync(path.join(output, "synthetic-browser-benchmark.json"), JSON.stringify(result, null, 2));
    if (process.env.GITHUB_STEP_SUMMARY) {
      fs.appendFileSync(process.env.GITHUB_STEP_SUMMARY,
        `## Synthetic browser benchmark\n\n${result.completedCases}/${result.expectedCases} answerable questions completed on three generated documents. Median ${result.medianMs} ms; p95 ${result.p95Ms} ms; maximum ${result.maxMs} ms; ${result.underTenSeconds}/${result.completedCases} under 10 seconds; ${result.citedExpectedDocument}/${result.completedCases} cite the expected document. ${result.outOfScopeAbstained}/${result.outOfScopeExpected} out-of-scope questions abstained. Raw questions, timings, answers and citations are in the browser evidence artifact. This automated synthetic check does not establish the PRD targets or replace independent review.\n`);
    }
  }
});

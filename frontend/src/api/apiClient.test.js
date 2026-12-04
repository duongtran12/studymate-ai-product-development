import { afterEach, describe, expect, it, vi } from "vitest";
import { apiRequest, clearSessionToken, saveSessionToken } from "./apiClient";

afterEach(() => {
  clearSessionToken();
  vi.unstubAllGlobals();
});

describe("API identity headers", () => {
  it("never substitutes a user ID when there is no session", async () => {
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => [] });
    vi.stubGlobal("fetch", fetchMock);

    await apiRequest("/api/v1/courses");

    expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty("X-User-Id");
    expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty("Authorization");
  });

  it("sends the signed-in session token", async () => {
    saveSessionToken("test-session");
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => [] });
    vi.stubGlobal("fetch", fetchMock);

    await apiRequest("/api/v1/courses");

    expect(fetchMock.mock.calls[0][1].headers).toHaveProperty("Authorization", "Bearer test-session");
    expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty("X-User-Id");
  });
});

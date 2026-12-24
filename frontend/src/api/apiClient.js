const BASE_URL = "/api";

export async function apiFetch(path, options = {}) {
  const token = sessionStorage.getItem("accessToken");
  const headers = new Headers(options.headers);

  if (!headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  if (token && !headers.has("Authorization")) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  const response = await fetch(`${BASE_URL}${path}`, { ...options, headers });
  const text = await response.text();

  if (!response.ok) {
    throw new Error(text || `HTTP ${response.status}`);
  }

  if (!text.trim()) {
    return null;
  }

  const contentType = response.headers.get("Content-Type") || "";
  return contentType.includes("json") ? JSON.parse(text) : text;
}
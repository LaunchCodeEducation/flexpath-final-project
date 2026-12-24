import { apiFetch } from "./apiClient";

beforeEach(() => {
  Object.defineProperty(globalThis, "sessionStorage", {
    configurable: true,
    value: { getItem: jest.fn().mockReturnValue(null) },
  });
});

afterEach(() => {
  jest.restoreAllMocks();
  delete globalThis.sessionStorage;
});

test("reads reviews through the /api proxy", async () => {
  const reviews = [{ id: 2, restaurantName: "Bluebonnet Smokehouse & BBQ" }];
  const fetchMock = jest.spyOn(globalThis, "fetch").mockResolvedValue(
    new Response(JSON.stringify(reviews), {
      headers: { "Content-Type": "application/json" },
    })
  );

  await expect(apiFetch("/reviews")).resolves.toEqual(reviews);
  expect(fetchMock).toHaveBeenCalledWith("/api/reviews", expect.any(Object));
});

test("sends the signed-in token and handles an empty response", async () => {
  sessionStorage.getItem.mockReturnValue("sample-token");
  const fetchMock = jest.spyOn(globalThis, "fetch").mockResolvedValue(
    new Response(null, { status: 204 })
  );

  await expect(apiFetch("/reviews/2", { method: "DELETE" })).resolves.toBeNull();

  const [, options] = fetchMock.mock.calls[0];
  expect(options.method).toBe("DELETE");
  expect(options.headers.get("Authorization")).toBe("Bearer sample-token");
});
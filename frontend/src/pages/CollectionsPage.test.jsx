import { act, create } from "react-test-renderer";

jest.mock("../api/apiClient", () => ({
  apiFetch: jest.fn(),
}));

const { apiFetch } = require("../api/apiClient");
const CollectionsPage = require("./CollectionsPage").default;

const owner = { username: "alice", isAdmin: false };
const sampleReview = {
  id: 2,
  restaurantName: "Pecan Street Smokehouse",
  city: "Austin, TX",
  cuisine: "BBQ",
  rating: 5,
  ownerUsername: "alice",
  public: true,
};

let page;
let collections;

function textOf(node) {
  if (typeof node === "string") return node;
  return (node?.children ?? []).map(textOf).join("");
}

function findButton(label) {
  return page.root
    .findAllByType("button")
    .find((button) => textOf(button).trim() === label);
}

async function renderPage(currentUser) {
  await act(async () => {
    page = create(<CollectionsPage currentUser={currentUser} />);
  });
}

beforeEach(() => {
  collections = [{
    id: 7,
    name: "Austin Favorites",
    description: "BBQ spots",
    ownerUsername: "alice",
    public: true,
    reviews: [sampleReview],
  }];

  apiFetch.mockReset();
  apiFetch.mockImplementation(async (path, options = {}) => {
    if (path.startsWith("/collections?")) return collections;
    if (path === "/reviews") return [sampleReview];

    if (path === "/collections/7" && options.method === "PUT") {
      const updated = { ...collections[0], ...JSON.parse(options.body) };
      collections = [updated];
      return updated;
    }

    if (path === "/collections" && options.method === "POST") {
      const created = {
        id: 8,
        ...JSON.parse(options.body),
        ownerUsername: "alice",
        reviews: [],
      };
      collections = [...collections, created];
      return created;
    }

    throw new Error(`Unexpected API request: ${path}`);
  });
});

afterEach(() => {
  if (page) {
    act(() => page.unmount());
    page = null;
  }
});

test("a guest sees the public collection and its review", async () => {
  await renderPage(null);

  const text = textOf(page.toJSON());
  expect(text).toContain("Austin Favorites");
  expect(text).toContain("Pecan Street Smokehouse");
  expect(findButton("Edit Collection")).toBeUndefined();
  expect(findButton("Delete Collection")).toBeUndefined();
});

test("the owner edits a collection and keeps its review", async () => {
  await renderPage(owner);

  act(() => findButton("Edit Collection").props.onClick());

  const nameInput = page.root
    .findAllByType("input")
    .find((input) => input.props.value === "Austin Favorites");

  act(() => {
    nameInput.props.onChange({ target: { value: "Austin BBQ Favorites" } });
  });

  const editForm = page.root.findAllByType("form")[1];
  await act(async () => {
    await editForm.props.onSubmit({ preventDefault: jest.fn() });
  });

  expect(apiFetch).toHaveBeenCalledWith("/collections/7", {
    method: "PUT",
    body: JSON.stringify({
      name: "Austin BBQ Favorites",
      description: "BBQ spots",
      public: true,
    }),
  });

  const text = textOf(page.toJSON());
  expect(text).toContain("Austin BBQ Favorites");
  expect(text).toContain("Pecan Street Smokehouse");
});

test("the owner can cancel an edit without saving", async () => {
  await renderPage(owner);

  act(() => findButton("Edit Collection").props.onClick());
  expect(findButton("Save Changes")).toBeDefined();

  act(() => findButton("Cancel").props.onClick());

  expect(findButton("Save Changes")).toBeUndefined();
  expect(textOf(page.toJSON())).toContain("Austin Favorites");
  expect(apiFetch.mock.calls.some(([, options]) => options?.method === "PUT"))
    .toBe(false);
});

test("the owner can create a collection", async () => {
  await renderPage(owner);

  const nameInput = page.root.findByProps({ placeholder: "Collection Name" });
  act(() => {
    nameInput.props.onChange({ target: { value: "Weekend Lunches" } });
  });

  const createForm = page.root.findByType("form");
  await act(async () => {
    await createForm.props.onSubmit({ preventDefault: jest.fn() });
  });

  expect(apiFetch).toHaveBeenCalledWith("/collections", {
    method: "POST",
    body: JSON.stringify({
      name: "Weekend Lunches",
      description: "",
      public: true,
    }),
  });
  expect(textOf(page.toJSON())).toContain("Weekend Lunches");
});
import { act, create } from "react-test-renderer";

jest.mock("../api/apiClient", () => ({
  apiFetch: jest.fn(),
}));

const { apiFetch } = require("../api/apiClient");
const ReviewsPage = require("./ReviewsPage").default;
const SearchSortBar = require("../components/SearchSortBar").default;

const owner = { username: "alice", isAdmin: false };
const sampleReview = {
  id: 2,
  restaurantName: "Bluebonnet Smokehouse & BBQ",
  city: "Austin, TX",
  cuisine: "BBQ",
  rating: 5,
  reviewText: "Great brisket.",
  ownerUsername: "alice",
  public: true,
};

let page;
let reviews;

function textOf(node) {
  if (typeof node === "string") return node;
  return (node?.children ?? []).map(textOf).join("");
}

async function renderPage(currentUser) {
  await act(async () => {
    page = create(<ReviewsPage currentUser={currentUser} />);
  });
}

function changeField(placeholder, value) {
  act(() => {
    page.root.findByProps({ placeholder }).props.onChange({
      target: { value },
    });
  });
}

async function submitReview() {
  await act(async () => {
    await page.root.findByType("form").props.onSubmit({
      preventDefault: jest.fn(),
    });
  });
}

beforeEach(() => {
  reviews = [{ ...sampleReview }];
  apiFetch.mockReset();

  apiFetch.mockImplementation(async (path, options = {}) => {
    if (path.startsWith("/reviews?")) return reviews;

    if (path === "/reviews" && options.method === "POST") {
      const created = {
        ...JSON.parse(options.body),
        id: 3,
        ownerUsername: "alice",
      };
      reviews = [...reviews, created];
      return created;
    }

    if (path === "/reviews/2" && options.method === "PUT") {
      const updated = { ...reviews[0], ...JSON.parse(options.body) };
      reviews = [updated];
      return updated;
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

test("a guest sees reviews and can search without seeing the add form", async () => {
  await renderPage(null);

  expect(textOf(page.toJSON())).toContain("Bluebonnet Smokehouse & BBQ");
  expect(page.root.findAllByType("form")).toHaveLength(0);

  await act(async () => {
    page.root.findByType(SearchSortBar).props.onPrimaryChange("brisket");
  });

  expect(apiFetch).toHaveBeenCalledWith(
    "/reviews?keyword=brisket&cuisine=&sortBy=restaurant_name&sortDir=ASC"
  );
});

test("a signed-in user can create a review with a numeric rating", async () => {
  await renderPage(owner);

  changeField("Restaurant Name", "Pecan Street Smokehouse");
  changeField("Rating (1-5)", "5");
  await submitReview();

  const [, options] = apiFetch.mock.calls.find(
    ([path, request]) => path === "/reviews" && request?.method === "POST"
  );

  expect(JSON.parse(options.body)).toMatchObject({
    restaurantName: "Pecan Street Smokehouse",
    rating: 5,
  });
  expect(textOf(page.toJSON())).toContain("Pecan Street Smokehouse");
});

test("the owner can edit an existing review", async () => {
  await renderPage(owner);

  const editButton = page.root
    .findAllByType("button")
    .find((button) => /edit/i.test(textOf(button)));

  expect(editButton).toBeDefined();
  act(() => editButton.props.onClick());

  changeField("Restaurant Name", "Bluebonnet BBQ");
  await submitReview();

  const [, options] = apiFetch.mock.calls.find(
    ([path, request]) => path === "/reviews/2" && request?.method === "PUT"
  );

  expect(JSON.parse(options.body)).toMatchObject({
    restaurantName: "Bluebonnet BBQ",
    rating: 5,
  });
  expect(textOf(page.toJSON())).toContain("Bluebonnet BBQ");
});
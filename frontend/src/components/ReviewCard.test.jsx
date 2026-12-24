import { act, create } from "react-test-renderer";
import ReviewCard from "./ReviewCard";

const sample = {
  id: 2,
  restaurantName: "Bluebonnet Smokehouse & BBQ",
  city: "Austin, TX",
  cuisine: "BBQ",
  rating: 5,
  reviewText: "Great brisket.",
  ownerUsername: "alice",
  public: true,
};

function textOf(node) {
  if (typeof node === "string") return node;
  return (node?.children ?? []).map(textOf).join("");
}

test("shows the restaurant, city, and rating and handles Delete", () => {
  const onDelete = jest.fn();
  const confirm = jest.fn(() => true);
  const originalWindow = globalThis.window;
  globalThis.window = { confirm };

  let card;

  try {
    act(() => {
      card = create(
        <ReviewCard review={sample} canModify={true} onDelete={onDelete} />
      );
    });

    const text = textOf(card.toJSON());
    expect(text).toContain("Bluebonnet Smokehouse & BBQ");
    expect(text).toContain("Austin, TX");
    expect(text).toContain("5/5");

    const deleteButton = card.root
      .findAllByType("button")
      .find((button) => /delete/i.test(textOf(button)));

    expect(deleteButton).toBeDefined();

    act(() => {
      deleteButton.props.onClick();
    });

    expect(onDelete).toHaveBeenCalledWith(2);
  } finally {
    if (card) act(() => card.unmount());
    if (originalWindow === undefined) delete globalThis.window;
    else globalThis.window = originalWindow;
  }
});
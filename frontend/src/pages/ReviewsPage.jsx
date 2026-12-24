import { useEffect, useState } from "react";
import { apiFetch } from "../api/apiClient";
import SearchSortBar from "../components/SearchSortBar";
import ReviewCard from "../components/ReviewCard";

export default function ReviewsPage({ currentUser }) {
  const [reviews, setReviews] = useState([]);
  const [keyword, setKeyword] = useState("");
  const [cuisine, setCuisine] = useState("");
  const [sortBy, setSortBy] = useState("restaurant_name");
  const [sortDir, setSortDir] = useState("ASC");

  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState({
    restaurantName: "",
    city: "",
    rating: "",
    cuisine: "",
    reviewText: "",
    public: true,
  });

  const loadReviews = () => {
    const params = new URLSearchParams({ keyword, cuisine, sortBy, sortDir });
    apiFetch(`/reviews?${params.toString()}`).then(setReviews).catch(console.error);
  };

  useEffect(() => {
    loadReviews();
  }, [keyword, cuisine, sortBy, sortDir]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const payload = {
      ...form,
      rating: form.rating === "" ? null : Number(form.rating),
    };
    if (editingId) {
      await apiFetch(`/reviews/${editingId}`, { method: "PUT", body: JSON.stringify(payload) });
    } else {
      await apiFetch("/reviews", { method: "POST", body: JSON.stringify(payload) });
    }
    setEditingId(null);
    setForm({ restaurantName: "", city: "", rating: "", cuisine: "", reviewText: "", public: true });
    loadReviews();
  };

  const startEdit = (review) => {
    setEditingId(review.id);
    setForm({
      restaurantName: review.restaurantName,
      city: review.city || "",
      rating: review.rating ?? "",
      cuisine: review.cuisine || "",
      reviewText: review.reviewText || "",
      public: review.public,
    });
  };

  const handleDelete = async (id) => {
    await apiFetch(`/reviews/${id}`, { method: "DELETE" });
    loadReviews();
  };

  const isAdmin = Boolean(currentUser?.isAdmin);

  return (
    <div>
      <h2>Restaurant Reviews</h2>

      <SearchSortBar
        primaryLabel="Search keyword..."
        primaryValue={keyword}
        onPrimaryChange={setKeyword}
        secondaryLabel="Filter by cuisine..."
        secondaryValue={cuisine}
        onSecondaryChange={setCuisine}
        sortBy={sortBy}
        onSortByChange={setSortBy}
        sortDir={sortDir}
        onSortDirChange={setSortDir}
        sortOptions={[
          { value: "restaurant_name", label: "Restaurant Name" },
          { value: "rating", label: "Rating" },
          { value: "city", label: "City" },
        ]}
      />

      {currentUser && (
        <form onSubmit={handleSubmit} style={{ marginBottom: "1.5rem", display: "grid", gap: "0.5rem", maxWidth: "500px" }}>
          <h3>{editingId ? "Edit Review" : "Add a Review"}</h3>
          <input required placeholder="Restaurant Name" value={form.restaurantName} onChange={(e) => setForm({ ...form, restaurantName: e.target.value })} />
          <input placeholder="City (e.g. Austin, TX)" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
          <input placeholder="Cuisine (e.g. BBQ, Italian)" value={form.cuisine} onChange={(e) => setForm({ ...form, cuisine: e.target.value })} />
          <input type="number" min="1" max="5" placeholder="Rating (1-5)" value={form.rating} onChange={(e) => setForm({ ...form, rating: e.target.value })} />
          <textarea placeholder="Write your review..." value={form.reviewText} onChange={(e) => setForm({ ...form, reviewText: e.target.value })} />
          <label>
            <input type="checkbox" checked={form.public} onChange={(e) => setForm({ ...form, public: e.target.checked })} /> Public Review
          </label>
          <button type="submit">{editingId ? "Save Changes" : "Create Review"}</button>
        </form>
      )}

      {reviews.map((r) => (
        <ReviewCard
          key={r.id}
          review={r}
          canModify={currentUser && (r.ownerUsername === currentUser.username || isAdmin)}
          onEdit={startEdit}
          onDelete={handleDelete}
        />
      ))}
    </div>
  );
}
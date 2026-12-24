import { useEffect, useState } from "react";
import { apiFetch } from "../api/apiClient";
import SearchSortBar from "../components/SearchSortBar";
import ReviewCard from "../components/ReviewCard";

export default function CollectionsPage({ currentUser }) {
  const [collections, setCollections] = useState([]);
  const [allReviews, setAllReviews] = useState([]);
  const [nameQuery, setNameQuery] = useState("");
  const [ownerQuery, setOwnerQuery] = useState("");
  const [sortBy, setSortBy] = useState("name");
  const [sortDir, setSortDir] = useState("ASC");
  const [newCol, setNewCol] = useState({ name: "", description: "", public: true });
  const [selectedReviewByCol, setSelectedReviewByCol] = useState({});
  const [editingCol, setEditingCol] = useState(null);
  const [editError, setEditError] = useState("");
  const [savingEdit, setSavingEdit] = useState(false);

  const loadData = () => {
    const params = new URLSearchParams({
      name: nameQuery,
      owner: ownerQuery,
      sortBy,
      sortDir,
    });

    apiFetch(`/collections?${params.toString()}`)
      .then(setCollections)
      .catch(console.error);

    apiFetch("/reviews").then(setAllReviews).catch(console.error);
  };

  useEffect(() => {
    loadData();
  }, [nameQuery, ownerQuery, sortBy, sortDir]);

  const handleCreate = async (event) => {
    event.preventDefault();
    await apiFetch("/collections", {
      method: "POST",
      body: JSON.stringify(newCol),
    });
    setNewCol({ name: "", description: "", public: true });
    loadData();
  };

  const startEdit = (collection) => {
    setEditError("");
    setEditingCol({
      id: collection.id,
      name: collection.name,
      description: collection.description ?? "",
      public: collection.public,
    });
  };

  const cancelEdit = () => {
    setEditingCol(null);
    setEditError("");
  };

  const handleSaveEdit = async (event) => {
    event.preventDefault();
    if (!editingCol || savingEdit) return;

    const name = editingCol.name.trim();
    if (!name) {
      setEditError("Enter a collection name.");
      return;
    }

    setSavingEdit(true);
    setEditError("");

    try {
      await apiFetch(`/collections/${editingCol.id}`, {
        method: "PUT",
        body: JSON.stringify({
          name,
          description: editingCol.description,
          public: editingCol.public,
        }),
      });

      setEditingCol(null);
      loadData();
    } catch (error) {
      setEditError(error.message || "Could not save the collection.");
    } finally {
      setSavingEdit(false);
    }
  };

  const handleAddReview = async (collectionId) => {
    const reviewId = selectedReviewByCol[collectionId];
    if (!reviewId) return;

    await apiFetch(`/collections/${collectionId}/reviews/${reviewId}`, {
      method: "POST",
    });
    loadData();
  };

  const handleRemoveReview = async (collectionId, reviewId) => {
    await apiFetch(`/collections/${collectionId}/reviews/${reviewId}`, {
      method: "DELETE",
    });
    loadData();
  };

  const handleDeleteCollection = async (collectionId) => {
    await apiFetch(`/collections/${collectionId}`, { method: "DELETE" });
    if (editingCol?.id === collectionId) cancelEdit();
    loadData();
  };

  const isAdmin = Boolean(currentUser?.isAdmin);

  return (
    <div>
      <h2>Collections</h2>

      <SearchSortBar
        primaryLabel="Search collection name..."
        primaryValue={nameQuery}
        onPrimaryChange={setNameQuery}
        secondaryLabel="Search owner username..."
        secondaryValue={ownerQuery}
        onSecondaryChange={setOwnerQuery}
        sortBy={sortBy}
        onSortByChange={setSortBy}
        sortDir={sortDir}
        onSortDirChange={setSortDir}
        sortOptions={[
          { value: "name", label: "Collection Name" },
          { value: "owner_username", label: "Owner" },
        ]}
      />

      {currentUser && (
        <form
          onSubmit={handleCreate}
          style={{
            marginBottom: "1.5rem",
            display: "grid",
            gap: "0.5rem",
            maxWidth: "500px",
          }}
        >
          <h3>Create Collection</h3>
          <input
            required
            placeholder="Collection Name"
            value={newCol.name}
            onChange={(event) => setNewCol({ ...newCol, name: event.target.value })}
          />
          <input
            placeholder="Description"
            value={newCol.description}
            onChange={(event) =>
              setNewCol({ ...newCol, description: event.target.value })
            }
          />
          <label>
            <input
              type="checkbox"
              checked={newCol.public}
              onChange={(event) => setNewCol({ ...newCol, public: event.target.checked })}
            />{" "}
            Public Collection
          </label>
          <button type="submit">Create Collection</button>
        </form>
      )}

      {collections.map((col) => {
        const canEdit = currentUser && (col.ownerUsername === currentUser.username || isAdmin);
        const isEditing = canEdit && editingCol?.id === col.id;

        return (
          <div
            key={col.id}
            style={{
              border: "2px solid #888",
              borderRadius: "8px",
              padding: "1rem",
              marginBottom: "1rem",
            }}
          >
            <h3>
              {col.name} ({col.public ? "Public" : "Private"}) — by {col.ownerUsername}
            </h3>
            <p>{col.description}</p>

            {isEditing && (
              <form
                onSubmit={handleSaveEdit}
                style={{
                  display: "grid",
                  gap: "0.5rem",
                  maxWidth: "500px",
                  marginBottom: "0.75rem",
                }}
              >
                <label>
                  Collection Name{" "}
                  <input
                    required
                    maxLength={120}
                    value={editingCol.name}
                    onChange={(event) =>
                      setEditingCol({ ...editingCol, name: event.target.value })
                    }
                  />
                </label>
                <label>
                  Description{" "}
                  <input
                    maxLength={500}
                    value={editingCol.description}
                    onChange={(event) =>
                      setEditingCol({ ...editingCol, description: event.target.value })
                    }
                  />
                </label>
                <label>
                  <input
                    type="checkbox"
                    checked={editingCol.public}
                    onChange={(event) =>
                      setEditingCol({ ...editingCol, public: event.target.checked })
                    }
                  />{" "}
                  Public Collection
                </label>
                {editError && <p role="alert">{editError}</p>}
                <div style={{ display: "flex", gap: "0.5rem" }}>
                  <button type="submit" disabled={savingEdit}>
                    {savingEdit ? "Saving..." : "Save Changes"}
                  </button>
                  <button type="button" disabled={savingEdit} onClick={cancelEdit}>
                    Cancel
                  </button>
                </div>
              </form>
            )}

            {canEdit && (
              <div
                style={{
                  marginBottom: "0.75rem",
                  display: "flex",
                  flexWrap: "wrap",
                  gap: "0.5rem",
                }}
              >
                <select
                  value={selectedReviewByCol[col.id] || ""}
                  onChange={(event) =>
                    setSelectedReviewByCol({
                      ...selectedReviewByCol,
                      [col.id]: event.target.value,
                    })
                  }
                >
                  <option value="">-- Select review to add --</option>
                  {allReviews.map((review) => (
                    <option key={review.id} value={review.id}>
                      {review.restaurantName} ({review.public ? "Public" : "Private"})
                    </option>
                  ))}
                </select>
                <button type="button" onClick={() => handleAddReview(col.id)}>
                  Add Review
                </button>
                {!isEditing && (
                  <button type="button" disabled={savingEdit} onClick={() => startEdit(col)}>
                    Edit Collection
                  </button>
                )}
                <button
                  type="button"
                  disabled={savingEdit}
                  onClick={() => handleDeleteCollection(col.id)}
                >
                  Delete Collection
                </button>
              </div>
            )}

            {col.reviews?.map((review) => (
              <ReviewCard
                key={review.id}
                review={review}
                canModify={false}
                onRemoveFromCollection={
                  canEdit ? (reviewId) => handleRemoveReview(col.id, reviewId) : null
                }
              />
            ))}
          </div>
        );
      })}
    </div>
  );
}
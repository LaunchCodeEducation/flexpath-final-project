export default function ReviewCard({ review, canModify, onEdit, onDelete, onRemoveFromCollection }) {
  return (
    <div style={{ border: "1px solid #ccc", borderRadius: "8px", padding: "1rem", marginBottom: "0.75rem" }}>
      <div style={{ display: "flex", justifyContent: "space-between" }}>
        <h3>
          {review.restaurantName} {review.rating ? `— ★ ${review.rating}/5` : ""}
        </h3>
        <span>{review.public ? "🌐 Public" : "🔒 Private"}</span>
      </div>
      <p>
        <strong>City:</strong> {review.city || "N/A"} | <strong>Cuisine:</strong> {review.cuisine || "N/A"} |{" "}
        <strong>By:</strong> {review.ownerUsername}
      </p>
      {review.reviewText && <p>{review.reviewText}</p>}
      <div style={{ display: "flex", gap: "0.5rem" }}>
        {canModify && onEdit && <button onClick={() => onEdit(review)}>Edit</button>}
        {canModify && onDelete && <button onClick={() => onDelete(review.id)}>Delete</button>}
        {onRemoveFromCollection && (
          <button onClick={() => onRemoveFromCollection(review.id)}>Remove from Collection</button>
        )}
      </div>
    </div>
  );
}
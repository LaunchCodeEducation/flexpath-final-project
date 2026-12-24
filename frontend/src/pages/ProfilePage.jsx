import { useEffect, useState } from "react";
import { apiFetch } from "../api/apiClient";
import ReviewCard from "../components/ReviewCard";

export default function ProfilePage({ currentUser }) {
  const [myReviews, setMyReviews] = useState([]);
  const [myCollections, setMyCollections] = useState([]);

  useEffect(() => {
    if (!currentUser) return;
    apiFetch("/reviews").then((data) => {
      setMyReviews(data.filter((r) => r.ownerUsername === currentUser.username));
    });
    apiFetch(`/collections?owner=${encodeURIComponent(currentUser.username)}`).then(setMyCollections);
  }, [currentUser]);

  if (!currentUser) return <p>Please sign in to view your profile.</p>;

  return (
    <div>
      <h2>My Profile: {currentUser.username}</h2>
      <p>Roles: {currentUser.roles?.join(", ") || "USER"}</p>

      <h3>My Reviews ({myReviews.length})</h3>
      {myReviews.map((r) => (
        <ReviewCard key={r.id} review={r} canModify={false} />
      ))}

      <h3>My Collections ({myCollections.length})</h3>
      <ul>
        {myCollections.map((c) => (
          <li key={c.id}>
            <strong>{c.name}</strong> ({c.public ? "Public" : "Private"}) — {c.reviews?.length || 0} reviews
          </li>
        ))}
      </ul>
    </div>
  );
}
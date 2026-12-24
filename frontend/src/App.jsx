import { useState, useEffect } from "react";
import { BrowserRouter, Routes, Route, Link } from "react-router-dom";
import { apiFetch } from "./api/apiClient";
import ReviewsPage from "./pages/ReviewsPage";
import CollectionsPage from "./pages/CollectionsPage";
import ProfilePage from "./pages/ProfilePage";

export default function App() {
  const [currentUser, setCurrentUser] = useState(null);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [authError, setAuthError] = useState("");

  useEffect(() => {
    localStorage.removeItem("basicAuth");
    localStorage.removeItem("user");

    const savedUser = sessionStorage.getItem("user");
    const token = sessionStorage.getItem("accessToken");

    if (savedUser && token) {
      try {
        setCurrentUser(JSON.parse(savedUser));
      } catch {
        sessionStorage.removeItem("user");
        sessionStorage.removeItem("accessToken");
      }
    }
  }, []);

  const handleLogin = async (event) => {
    event?.preventDefault();
    setAuthError("");

    try {
      const response = await fetch("/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username, password }),
      });

      if (response.status === 401) {
        throw new Error("Invalid username or password.");
      }

      if (!response.ok) {
        throw new Error(`Sign-in failed (HTTP ${response.status}).`);
      }

      const data = await response.json();
      const token = data.accessToken?.token;

      if (!token) {
        throw new Error("The server did not return a sign-in token.");
      }

      sessionStorage.setItem("accessToken", token);

      const profile = await apiFetch("/profile");
      const roles = (await apiFetch("/profile/roles")) || [];

      const user = {
        id: profile.id,
        username: profile.username,
        roles,
        isAdmin: roles.includes("ADMIN"),
      };

      sessionStorage.setItem("user", JSON.stringify(user));
      setCurrentUser(user);
      setUsername("");
      setPassword("");
    } catch (error) {
      sessionStorage.removeItem("accessToken");
      sessionStorage.removeItem("user");
      setCurrentUser(null);
      setAuthError(error.message);
    }
  };

  const handleRegister = async () => {
    setAuthError("");

    if (!username || !password) {
      setAuthError("Enter a username and password first.");
      return;
    }

    try {
      await apiFetch("/users", {
        method: "POST",
        body: JSON.stringify({ username, password }),
      });
    } catch {
      setAuthError("Registration failed. If you already registered, try signing in.");
      return;
    }

    await handleLogin();
  };

  const handleLogout = () => {
    sessionStorage.removeItem("accessToken");
    sessionStorage.removeItem("user");
    setCurrentUser(null);
    setAuthError("");
  };

  const viewerKey = currentUser?.username ?? "guest";

  return (
    <BrowserRouter>
      <div
        style={{
          maxWidth: "900px",
          margin: "0 auto",
          padding: "1rem",
          fontFamily: "sans-serif",
        }}
      >
        <header
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            borderBottom: "2px solid #333",
            paddingBottom: "0.75rem",
            marginBottom: "1rem",
            flexWrap: "wrap",
            gap: "1rem",
          }}
        >
          <div>
            <h1 style={{ margin: 0 }}>Dine Diary</h1>
            <nav style={{ display: "flex", gap: "1rem", marginTop: "0.5rem" }}>
              <Link to="/">Reviews</Link>
              <Link to="/collections">Collections</Link>
              <Link to="/profile">My Profile</Link>
            </nav>
          </div>

          <div>
            {currentUser ? (
              <div style={{ display: "flex", alignItems: "center", gap: "0.75rem" }}>
                <span>
                  Signed in as <strong>{currentUser.username}</strong>{" "}
                  ({currentUser.roles.join(", ") || "USER"})
                </span>
                <button type="button" onClick={handleLogout}>
                  Sign Out
                </button>
              </div>
            ) : (
              <form
                onSubmit={handleLogin}
                style={{ display: "flex", gap: "0.5rem", alignItems: "center" }}
              >
                <input
                  type="text"
                  placeholder="Username"
                  aria-label="Username"
                  autoComplete="username"
                  value={username}
                  onChange={(event) => setUsername(event.target.value)}
                  required
                />
                <input
                  type="password"
                  placeholder="Password"
                  aria-label="Password"
                  autoComplete="current-password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  required
                />
                <button type="submit">Sign In</button>
                <button type="button" onClick={handleRegister}>
                  Register
                </button>
              </form>
            )}
            {authError && (
              <p role="alert" style={{ color: "red", margin: "0.25rem 0 0" }}>
                {authError}
              </p>
            )}
          </div>
        </header>

        <main>
          <Routes>
            <Route
              path="/"
              element={<ReviewsPage key={viewerKey} currentUser={currentUser} />}
            />
            <Route
              path="/collections"
              element={<CollectionsPage key={viewerKey} currentUser={currentUser} />}
            />
            <Route path="/profile" element={<ProfilePage currentUser={currentUser} />} />
          </Routes>
        </main>
      </div>
    </BrowserRouter>
  );
}
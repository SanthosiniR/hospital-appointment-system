import { useState } from "react";
import { useAuth } from "../AuthContext.jsx";

export default function Account() {
  const { user, request } = useAuth();
  const [oldPassword, setOldPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  async function handleSubmit(e) {
    e.preventDefault();
    setError("");
    setMessage("");
    if (newPassword !== confirm) {
      setError("New password and confirm password do not match");
      return;
    }
    try {
      await request("/users/me/password", { method: "PUT", body: { oldPassword, newPassword } });
      setOldPassword("");
      setNewPassword("");
      setConfirm("");
      setMessage("Password changed");
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="card form-card">
      <h2>Change Password</h2>
      <p className="muted">Logged in as {user.name}</p>
      {message && <p className="success">{message}</p>}
      {error && <p className="error">{error}</p>}
      <form onSubmit={handleSubmit}>
        <label>Current password</label>
        <input type="password" value={oldPassword} onChange={(e) => setOldPassword(e.target.value)} required />
        <label>New password (at least 6 characters)</label>
        <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required />
        <label>Confirm new password</label>
        <input type="password" value={confirm} onChange={(e) => setConfirm(e.target.value)} required />
        <button className="btn" type="submit">Change password</button>
      </form>
    </div>
  );
}

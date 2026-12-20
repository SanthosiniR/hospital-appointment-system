import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext.jsx";

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate("/login");
  }

  return (
    <nav className="navbar">
      <span className="brand">Hospital Appointments</span>
      <div className="nav-links">
        {user && user.role === "PATIENT" && <Link to="/doctors">Find Doctors</Link>}
        {user && user.role === "ADMIN" && <Link to="/admin">Manage</Link>}
        {user && <Link to="/appointments">{user.role === "PATIENT" ? "My Appointments" : "Appointments"}</Link>}
        {!user && <Link to="/login">Login</Link>}
        {!user && <Link to="/register">Register</Link>}
        {user && <Link to="/account">Change Password</Link>}
        {user && (
          <>
            <span className="user-tag">{user.name} ({user.role.toLowerCase()})</span>
            <button className="btn small secondary" onClick={handleLogout}>Logout</button>
          </>
        )}
      </div>
    </nav>
  );
}

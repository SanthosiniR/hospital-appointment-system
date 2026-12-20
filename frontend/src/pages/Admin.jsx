import { useEffect, useState } from "react";
import { useAuth } from "../AuthContext.jsx";

export default function Admin() {
  const { request } = useAuth();
  const [departments, setDepartments] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [stats, setStats] = useState(null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const [deptName, setDeptName] = useState("");
  const [docName, setDocName] = useState("");
  const [docEmail, setDocEmail] = useState("");
  const [docPassword, setDocPassword] = useState("");
  const [docDept, setDocDept] = useState("");

  function load() {
    request("/departments").then(setDepartments).catch((e) => setError(e.message));
    request("/doctors").then(setDoctors).catch((e) => setError(e.message));
    request("/admin/stats").then(setStats).catch((e) => setError(e.message));
  }

  useEffect(load, []);

  async function addDepartment(e) {
    e.preventDefault();
    setError("");
    setMessage("");
    try {
      await request("/departments", { method: "POST", body: { name: deptName } });
      setDeptName("");
      setMessage("Department added");
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function addDoctor(e) {
    e.preventDefault();
    setError("");
    setMessage("");
    try {
      await request("/doctors", {
        method: "POST",
        body: { name: docName, email: docEmail, password: docPassword, departmentId: Number(docDept) },
      });
      setDocName("");
      setDocEmail("");
      setDocPassword("");
      setDocDept("");
      setMessage("Doctor added");
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  // Mark a doctor available / not available (for example on leave)
  async function toggleActive(doctor) {
    setError("");
    setMessage("");
    try {
      await request("/doctors/" + doctor.id + "/active?value=" + !doctor.active, { method: "PUT" });
      setMessage(doctor.name + (doctor.active ? " is now marked not available" : " is now available"));
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  async function removeDoctor(doctor) {
    if (!window.confirm("Delete " + doctor.name + "? This cannot be undone.")) return;
    setError("");
    setMessage("");
    try {
      await request("/doctors/" + doctor.id, { method: "DELETE" });
      setMessage(doctor.name + " deleted");
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div>
      <h2>Manage Hospital</h2>
      {message && <p className="success">{message}</p>}
      {error && <p className="error">{error}</p>}

      {stats && (
        <div className="stats">
          <div className="stat"><strong>{stats.availableDoctors} / {stats.totalDoctors}</strong><span>Doctors available</span></div>
          <div className="stat"><strong>{stats.totalPatients}</strong><span>Patients</span></div>
          <div className="stat"><strong>{stats.upcomingAppointments}</strong><span>Upcoming appointments</span></div>
          <div className="stat"><strong>{stats.todaysAppointments}</strong><span>Today</span></div>
        </div>
      )}

      <div className="grid two">
        <div className="card">
          <h3>Add department</h3>
          <form onSubmit={addDepartment}>
            <label>Department name</label>
            <input value={deptName} onChange={(e) => setDeptName(e.target.value)} required />
            <button className="btn" type="submit">Add department</button>
          </form>
        </div>

        <div className="card">
          <h3>Add doctor</h3>
          <form onSubmit={addDoctor}>
            <label>Name</label>
            <input value={docName} onChange={(e) => setDocName(e.target.value)} required />
            <label>Email (used to login)</label>
            <input type="email" autoComplete="off" value={docEmail} onChange={(e) => setDocEmail(e.target.value)} required />
            <label>Password</label>
            <input type="password" autoComplete="new-password" value={docPassword} onChange={(e) => setDocPassword(e.target.value)} required />
            <label>Department</label>
            <select value={docDept} onChange={(e) => setDocDept(e.target.value)} required>
              <option value="">Select department</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>{d.name}</option>
              ))}
            </select>
            <button className="btn" type="submit">Add doctor</button>
          </form>
        </div>
      </div>

      <h3>Doctors</h3>
      <p className="hint">
        Doctors marked "Not available" are hidden from patients and cannot be booked.
        A doctor who already has appointment records cannot be deleted, mark them not available instead.
      </p>
      <table>
        <thead>
          <tr><th>Name</th><th>Email</th><th>Department</th><th>Status</th><th>Action</th></tr>
        </thead>
        <tbody>
          {doctors.map((d) => (
            <tr key={d.id}>
              <td>{d.name}</td>
              <td>{d.email}</td>
              <td>{d.departmentName}</td>
              <td>
                <span className={"status " + (d.active ? "completed" : "cancelled")}>
                  {d.active ? "Available" : "Not available"}
                </span>
              </td>
              <td>
                <button className="btn small" onClick={() => toggleActive(d)}>
                  {d.active ? "Mark not available" : "Mark available"}
                </button>{" "}
                <button className="btn small danger" onClick={() => removeDoctor(d)}>Delete</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

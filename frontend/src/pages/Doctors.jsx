import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../AuthContext.jsx";

export default function Doctors() {
  const { request } = useAuth();
  const [departments, setDepartments] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [departmentId, setDepartmentId] = useState("");
  const [error, setError] = useState("");

  // Load departments once
  useEffect(() => {
    request("/departments").then(setDepartments).catch((e) => setError(e.message));
  }, []);

  // Load doctors again whenever the selected department changes
  useEffect(() => {
    const query = departmentId ? "?departmentId=" + departmentId : "";
    request("/doctors" + query).then(setDoctors).catch((e) => setError(e.message));
  }, [departmentId]);

  return (
    <div>
      <h2>Find a Doctor</h2>
      {error && <p className="error">{error}</p>}

      <label>Department</label>
      <select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)}>
        <option value="">All departments</option>
        {departments.map((d) => (
          <option key={d.id} value={d.id}>{d.name}</option>
        ))}
      </select>

      <div className="grid">
        {doctors.map((d) => (
          <div className="card" key={d.id}>
            <h3>{d.name}</h3>
            <p className="muted">{d.departmentName}</p>
            <Link className="btn" to={"/book/" + d.id}>Book appointment</Link>
          </div>
        ))}
        {doctors.length === 0 && <p className="muted">No doctors found.</p>}
      </div>
    </div>
  );
}

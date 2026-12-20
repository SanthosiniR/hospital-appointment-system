import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext.jsx";

const CANCEL_BEFORE_HOURS = 2; // same rule as the backend

function startOf(a) {
  return new Date(a.date + "T" + a.time + ":00");
}

export default function Appointments() {
  const { user, request } = useAuth();
  const navigate = useNavigate();
  const [tab, setTab] = useState("upcoming"); // "upcoming" or "history"
  const [appointments, setAppointments] = useState([]);
  const [error, setError] = useState("");

  function load() {
    setError("");
    const path = tab === "upcoming" ? "/appointments/my" : "/appointments/history";
    request(path).then(setAppointments).catch((e) => setError(e.message));
  }

  useEffect(load, [tab]);

  async function change(id, action) {
    setError("");
    try {
      await request("/appointments/" + id + "/" + action, { method: "PUT" });
      load();
    } catch (err) {
      setError(err.message);
    }
  }

  const showPatient = user.role !== "PATIENT";

  // Which buttons to show for one appointment
  function actions(a) {
    if (a.status !== "BOOKED") return null;
    const hoursLeft = (startOf(a) - new Date()) / 36e5;
    const started = hoursLeft <= 0;

    if (user.role === "PATIENT") {
      if (hoursLeft >= CANCEL_BEFORE_HOURS) {
        return (
          <>
            <button className="btn small" onClick={() => navigate("/reschedule/" + a.id, { state: { appointment: a } })}>
              Reschedule
            </button>{" "}
            <button className="btn small danger" onClick={() => change(a.id, "cancel")}>Cancel</button>
          </>
        );
      }
      return started ? null : <span className="muted">Call the hospital to change</span>;
    }

    return (
      <>
        {user.role === "DOCTOR" && started && (
          <button className="btn small" onClick={() => change(a.id, "complete")}>Complete</button>
        )}{" "}
        {!started && (
          <button className="btn small danger" onClick={() => change(a.id, "cancel")}>Cancel</button>
        )}
      </>
    );
  }

  return (
    <div>
      <h2>{user.role === "PATIENT" ? "My Appointments" : "Appointments"}</h2>

      <div className="tabs">
        <button className={"tab" + (tab === "upcoming" ? " active" : "")} onClick={() => setTab("upcoming")}>
          Upcoming
        </button>
        <button className={"tab" + (tab === "history" ? " active" : "")} onClick={() => setTab("history")}>
          History
        </button>
      </div>

      {error && <p className="error">{error}</p>}

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              {showPatient && <th>Patient</th>}
              {showPatient && <th>Phone</th>}
              <th>Doctor</th>
              <th>Department</th>
              <th>Date</th>
              <th>Time</th>
              <th>Reason</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {appointments.map((a) => {
              // A past appointment that was never marked completed
              const notMarked = tab === "history" && a.status === "BOOKED";
              return (
                <tr key={a.id}>
                  {showPatient && <td>{a.patientName}</td>}
                  {showPatient && <td>{a.patientPhone || "-"}</td>}
                  <td>{a.doctorName}</td>
                  <td>{a.department}</td>
                  <td>{a.date}</td>
                  <td>{a.time}</td>
                  <td>{a.reason || "-"}</td>
                  <td>
                    <span className={"status " + (notMarked ? "past" : a.status.toLowerCase())}>
                      {notMarked ? "NOT COMPLETED" : a.status}
                    </span>
                  </td>
                  <td>{actions(a)}</td>
                </tr>
              );
            })}
            {appointments.length === 0 && (
              <tr>
                <td colSpan="9" className="muted">
                  {tab === "upcoming" ? "No upcoming appointments." : "No past appointments."}
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
      <p className="hint">
        An appointment moves to History once it is over or cancelled. Patients can cancel or reschedule
        up to {CANCEL_BEFORE_HOURS} hours before the time. Doctors can mark an appointment completed once it has started.
      </p>
    </div>
  );
}

import { useState } from "react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext.jsx";
import SlotPicker, { today } from "../components/SlotPicker.jsx";

export default function Reschedule() {
  const { request } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  // The appointment is passed from the Appointments page
  const appointment = location.state ? location.state.appointment : null;

  const [date, setDate] = useState(today());
  const [time, setTime] = useState("");
  const [error, setError] = useState("");

  if (!appointment) {
    return <Navigate to="/appointments" replace />;
  }

  async function handleReschedule() {
    setError("");
    try {
      await request("/appointments/" + appointment.id + "/reschedule", {
        method: "PUT",
        body: { date, time },
      });
      navigate("/appointments");
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="card form-card">
      <h2>Reschedule Appointment</h2>
      <p><strong>{appointment.doctorName}</strong> <span className="muted">({appointment.department})</span></p>
      <p className="muted">Current: {appointment.date} at {appointment.time}</p>
      {error && <p className="error">{error}</p>}

      <SlotPicker
        doctorId={appointment.doctorId}
        date={date}
        setDate={setDate}
        time={time}
        setTime={setTime}
        onError={setError}
      />

      <button className="btn" disabled={!time} onClick={handleReschedule}>Confirm new time</button>
    </div>
  );
}

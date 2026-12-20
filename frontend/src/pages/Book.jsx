import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { useAuth } from "../AuthContext.jsx";
import SlotPicker, { today } from "../components/SlotPicker.jsx";

export default function Book() {
  const { doctorId } = useParams();
  const { request } = useAuth();
  const navigate = useNavigate();

  const [doctor, setDoctor] = useState(null);
  const [date, setDate] = useState(today());
  const [time, setTime] = useState("");
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    request("/doctors/" + doctorId).then(setDoctor).catch((e) => setError(e.message));
  }, [doctorId]);

  async function handleBook() {
    setError("");
    try {
      await request("/appointments", {
        method: "POST",
        body: { doctorId: Number(doctorId), date, time, reason },
      });
      navigate("/appointments");
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="card form-card">
      <h2>Book Appointment</h2>
      {doctor && (
        <p><strong>{doctor.name}</strong> <span className="muted">({doctor.departmentName})</span></p>
      )}
      {error && <p className="error">{error}</p>}

      <SlotPicker
        doctorId={doctorId}
        date={date}
        setDate={setDate}
        time={time}
        setTime={setTime}
        onError={setError}
      />

      <label>Reason for visit (optional)</label>
      <textarea
        rows="3"
        maxLength="255"
        placeholder="For example: fever for 3 days, routine check-up"
        value={reason}
        onChange={(e) => setReason(e.target.value)}
      />

      <button className="btn" disabled={!time} onClick={handleBook}>Confirm booking</button>
    </div>
  );
}

import { useEffect, useState } from "react";
import { useAuth } from "../AuthContext.jsx";

// Today's date as YYYY-MM-DD in local time
export function today() {
  return new Date().toLocaleDateString("en-CA");
}

// The date N days from today as YYYY-MM-DD
export function dateAfter(days) {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toLocaleDateString("en-CA");
}

// Date picker + time slot buttons, used by the Book and Reschedule pages
export default function SlotPicker({ doctorId, date, setDate, time, setTime, onError }) {
  const { request } = useAuth();
  const [slots, setSlots] = useState([]);

  // Load the free/taken slots whenever the date changes
  useEffect(() => {
    if (!date) return;
    setTime("");
    onError("");
    request("/doctors/" + doctorId + "/slots?date=" + date)
      .then(setSlots)
      .catch((e) => onError(e.message));
  }, [doctorId, date]);

  return (
    <>
      <label>Choose a date</label>
      <input type="date" value={date} min={today()} max={dateAfter(7)} onChange={(e) => setDate(e.target.value)} />
      <p className="hint">You can book from today up to 7 days ahead.</p>

      <label>Choose a time</label>
      <div className="slots">
        {slots.map((s) => (
          <button
            key={s.time}
            type="button"
            disabled={!s.available}
            className={"slot" + (time === s.time ? " selected" : "")}
            onClick={() => setTime(s.time)}
          >
            {s.time}
          </button>
        ))}
      </div>
      <p className="hint">Greyed out slots are already booked or the time has passed.</p>
    </>
  );
}

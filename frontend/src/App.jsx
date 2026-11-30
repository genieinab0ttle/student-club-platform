import { useState } from "react";
import "./App.css";

const API = "http://localhost:8080/api";

const EMPTY_MEETING = {
  title: "",
  date: "",
  time: "",
  location: "",
  endTime: "",
};

function basicHeader(email, password) {
  const bytes = new TextEncoder().encode(`${email}:${password}`);
  const binary = Array.from(
    bytes,
    (byte) => String.fromCharCode(byte)
  ).join("");

  return `Basic ${btoa(binary)}`;
}

async function errorMessage(response) {
  const text = await response.text();

  try {
    const data = JSON.parse(text);
    return data.message || data.detail || data.error || "Request failed.";
  } catch {
    return text || "Request failed.";
  }
}

function App() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [authorization, setAuthorization] = useState("");
  const [account, setAccount] = useState(null);

  const [meeting, setMeeting] = useState({ ...EMPTY_MEETING });
  const [meetings, setMeetings] = useState([]);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [filterDate, setFilterDate] = useState("");
  const [rooms, setRooms] = useState([]);
  const [roomRequests, setRoomRequests] = useState([]);
  const [selectedRooms, setSelectedRooms] = useState({});

  async function loadMeetings(header) {
    const response = await fetch(`${API}/meetings`, {
      headers: { Authorization: header },
    });

    if (!response.ok) {
      throw new Error(await errorMessage(response));
    }

    setMeetings(await response.json());
  }

  async function signIn(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setNotice("");

    const header = basicHeader(email.trim(), password);

    try {
      const response = await fetch(`${API}/auth/me`, {
        headers: { Authorization: header },
      });

      if (!response.ok) {
        throw new Error(await errorMessage(response));
      }

      const user = await response.json();

      if (user.role !== "ROOM_COORDINATOR") {
        await loadMeetings(header);
      } else {
        setMeetings([]);
      }

      await loadRoomData(header);
      setAuthorization(header);
      setAccount(user);
      setPassword("");
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  function signOut() {
    setEditingId(null);
    setRooms([]); setRoomRequests([]); setSelectedRooms({});
    setFilterDate("");
    setAuthorization("");
    setAccount(null);
    setEmail("");
    setPassword("");
    setMeetings([]);
    setMeeting({ ...EMPTY_MEETING });
    setError("");
    setNotice("");
  }

  function handleChange(event) {
    setMeeting((current) => ({
      ...current,
      [event.target.name]: event.target.value,
    }));
  }

  async function createMeeting(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setNotice("");

    try {
      const response = await fetch(editingId ? `${API}/meetings/${editingId}` : `${API}/meetings`, {
        method: editingId ? "PUT" : "POST",
        headers: {
          Authorization: authorization,
          "Content-Type": "application/json",
        },
        body: JSON.stringify(meeting),
      });

      if (!response.ok) {
        throw new Error(await errorMessage(response));
      }

      const saved = await response.json();

      setMeetings((current) => editingId
        ? current.map((item) => item.id === saved.id ? saved : item)
        : [...current, saved]);
      setMeeting({ ...EMPTY_MEETING });
      setNotice(`Meeting "${saved.title}" ${editingId ? "updated" : "created"} successfully.`);
      setEditingId(null);
      await refreshRoomsAfterSave();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  function editMeeting(item) {
    setEditingId(item.id);
    setMeeting({ title: item.title, date: item.date,
      time: item.time?.slice(0, 5) || "", endTime: item.endTime?.slice(0, 5) || "",
      location: item.location });
    setError(""); setNotice(""); window.scrollTo(0, 0);
  }

  async function cancelMeeting(item) {
    if (!window.confirm(`Cancel meeting "${item.title}"?`)) return;
    setBusy(true); setError(""); setNotice("");
    try {
      const response = await fetch(`${API}/meetings/${item.id}/cancel`, {
        method: "POST", headers: { Authorization: authorization },
      });
      if (!response.ok) throw new Error(await errorMessage(response));
      const saved = await response.json();
      setMeetings(current => current.map(m => m.id === saved.id ? saved : m));
      if (editingId === saved.id) { setEditingId(null); setMeeting({...EMPTY_MEETING}); }
      setNotice("Meeting cancelled.");
      await refreshRoomsAfterSave();
    } catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }

  async function loadRoomData(header) {
    const responses = await Promise.all([
      fetch(`${API}/rooms`, {headers: {Authorization: header}}),
      fetch(`${API}/room-requests`, {headers: {Authorization: header}}),
    ]);
    for (const response of responses) {
      if (!response.ok) throw new Error(await errorMessage(response));
    }
    const [roomData, requestData] = await Promise.all(responses.map(r => r.json()));
    setRooms(roomData); setRoomRequests(requestData);
  }

  async function refreshRoomsAfterSave() {
    try { await loadRoomData(authorization); }
    catch { setError("Saved successfully, but room status could not refresh. Click Refresh Room Requests."); }
  }

  async function roomAction(path, body, message) {
    setBusy(true); setError(""); setNotice("");
    try {
      const response = await fetch(`${API}${path}`, {
        method: "POST",
        headers: {Authorization: authorization, "Content-Type": "application/json"},
        ...(body ? {body: JSON.stringify(body)} : {}),
      });
      if (!response.ok) throw new Error(await errorMessage(response));
      setNotice(message);
      await refreshRoomsAfterSave();
    } catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }

  if (!account) {
    return (
      <main className="container">
        <h1>Student Club Management</h1>
        <h2>Sign in</h2>
        <p>Use your approved SDU account.</p>

        <form onSubmit={signIn}>
          <label htmlFor="email">Email</label>
          <input
            id="email"
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            autoComplete="username"
            required
          />

          <label htmlFor="password">Password</label>
          <input
            id="password"
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            autoComplete="current-password"
            required
          />

          <button disabled={busy} type="submit">
            {busy ? "Signing in..." : "Sign in"}
          </button>
        </form>

        {error && <p role="alert">{error}</p>}
      </main>
    );
  }

  return (
    <main className="container">
      <h1>Student Club Management</h1>

      <section>
        <h2>{account.displayName}</h2>
        <p>{account.email}</p>
        <p>Role: {account.role.replaceAll("_", " ")}</p>
        {account.clubCode && <p>Club: {account.clubCode}</p>}
        <button onClick={signOut}>Sign out</button>
      </section>

      {error && <p role="alert">{error}</p>}
      {notice && <p role="status">{notice}</p>}

      {account.role === "CLUB_HEAD" && (
        <section>
          <h2>{editingId ? "Edit Meeting" : "Create a Club Meeting"}</h2>

          <form onSubmit={createMeeting}>
            <label htmlFor="title">Meeting title</label>
            <input
              id="title"
              name="title"
              value={meeting.title}
              onChange={handleChange}
              required
            />

            <label htmlFor="date">Date</label>
            <input
              id="date"
              name="date"
              type="date"
              value={meeting.date}
              onChange={handleChange}
              required
            />

            <label htmlFor="time">Time</label>
            <input
              id="time"
              name="time"
              type="time"
              value={meeting.time}
              onChange={handleChange}
              required
            />

            <label htmlFor="endTime">End time</label>
            <input id="endTime" name="endTime" type="time"
              value={meeting.endTime} onChange={handleChange} required />

            <label htmlFor="location">Location (not a confirmed room booking)</label>
            <input
              id="location"
              name="location"
              value={meeting.location}
              onChange={handleChange}
              required
            />

            <button disabled={busy} type="submit">
              {busy ? "Saving..." : editingId ? "Save Changes" : "Create Meeting"}
            </button>
          </form>
          {editingId && <button onClick={() => {
            setEditingId(null); setMeeting({...EMPTY_MEETING});
          }}>Stop Editing</button>}
        </section>
      )}

      {account.role === "ROOM_COORDINATOR" ? (
        <section>
          <h2>Room Coordinator</h2>
          <p>Review pending requests below. Only approved requests reserve a room.</p>
        </section>
      ) : (
        <section>
          <h2>Club Meetings</h2>
          <label htmlFor="filterDate">Schedule for date</label>
          <input id="filterDate" type="date" value={filterDate}
            onChange={event => setFilterDate(event.target.value)} />
          <button onClick={() => setFilterDate("")}>Show All Dates</button>
          <button disabled={busy} onClick={() => loadMeetings(authorization)
            .catch(err => setError(err.message))}>Refresh Meetings</button>

          {meetings.filter(m => !filterDate || m.date === filterDate).length === 0 && <p>No meetings for this selection.</p>}

          {meetings.filter(m => !filterDate || m.date === filterDate).map((item) => (
            <article key={item.id}>
              <h3>{item.title}</h3>
              <p>{item.date}: {item.time} – {item.endTime || "End time not set"}</p>
              <p>Status: {item.status || "ACTIVE"}</p>
              <p>{item.location}</p>
              {account.role === "CLUB_HEAD" && item.status !== "CANCELLED" && (
                <div>
                  <button disabled={busy} onClick={() => editMeeting(item)}>Edit</button>
                  <button disabled={busy} onClick={() => cancelMeeting(item)}>Cancel Meeting</button>
                  <label htmlFor={`room-${item.id}`}>Request a room</label>
                  <select id={`room-${item.id}`} value={selectedRooms[item.id] || ""}
                    onChange={e => setSelectedRooms(current => ({...current, [item.id]: e.target.value}))}>
                    <option value="">Choose room</option>
                    {rooms.map(room => <option key={room.id} value={room.id}>{room.name}</option>)}
                  </select>
                  <button disabled={busy || !selectedRooms[item.id] || roomRequests.some(r =>
                    r.meetingId === item.id && ["PENDING", "APPROVED"].includes(r.status))}
                    onClick={() => roomAction("/room-requests", {
                      meetingId: item.id, roomId: Number(selectedRooms[item.id]),
                    }, "Room request submitted. Waiting for coordinator approval.")}>
                    Submit Room Request
                  </button>
                </div>
              )}
            </article>
          ))}
        </section>
      )}
      <section>
        <h2>{account.role === "ROOM_COORDINATOR" ? "All Room Requests" : "Club Room Requests"}</h2>
        <p>A location entered in the meeting form is a preference. The room below is reserved only when APPROVED.</p>
        <button disabled={busy} onClick={() => loadRoomData(authorization).catch(err => setError(err.message))}>
          Refresh Room Requests
        </button>
        {roomRequests.length === 0 && <p>No room requests yet.</p>}
        {roomRequests.map(request => (
          <article key={request.id}>
            <h3>{request.meetingTitle} — {request.roomName}</h3>
            <p>Club: {request.clubCode} | Request #{request.id}</p>
            <p>{request.date}: {request.startTime} – {request.endTime}</p>
            <p><strong>Status: {request.status}</strong></p>
            {account.role === "ROOM_COORDINATOR" && request.status === "PENDING" && (
              <div>
                <button disabled={busy} onClick={() => roomAction(`/room-requests/${request.id}/approve`, null, "Room request approved.")}>Approve</button>
                <button disabled={busy} onClick={() => roomAction(`/room-requests/${request.id}/reject`, null, "Room request rejected.")}>Reject</button>
              </div>
            )}
          </article>
        ))}
      </section>
    </main>
  );
}

export default App;

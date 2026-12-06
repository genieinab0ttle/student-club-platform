import { useEffect, useState } from "react";
import "./App.css";

const API = import.meta.env.VITE_API_URL || "/api";
const emptyData = {
  clubs: [],
  meetings: [],
  rooms: [],
  requests: [],
  announcements: [],
  interviews: [],
  budget: null,
  events: [],
  tickets: [],
};
const roleNames = {
  CLUB_HEAD: "Club head",
  MEMBER: "Club member",
  ROOM_COORDINATOR: "Room coordinator",
  CANDIDATE: "Candidate",
  FINANCE_STAFF: "Finance staff",
  STUDENT: "Student",
};
const pages = {
  CLUB_HEAD: ["Meetings", "Announcements", "Interviews", "Budget"],
  MEMBER: ["Events", "Meetings", "Announcements"],
  ROOM_COORDINATOR: ["Room requests"],
  CANDIDATE: ["Events", "Interviews"],
  STUDENT: ["Events"],
  FINANCE_STAFF: ["Budget"],
};
function today() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}
const time = (value) => value?.slice(0, 5) || "—";
const money = (value) =>
  new Intl.NumberFormat("en-US", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(value || 0));

async function request(path, header, method = "GET", body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: {
      Authorization: header,
      ...(body !== undefined ? { "Content-Type": "application/json" } : {}),
    },
    ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
  });
  if (!response.ok) {
    let error;
    try {
      error = await response.json();
    } catch {
      error = {};
    }
    throw new Error(
      error.message ||
        (response.status === 401
          ? "Check your email and password."
          : `Request failed (${response.status}). Please try again.`),
    );
  }
  return response.status === 204 ? null : response.json();
}
function Field({ label, name, type = "text", value, min, step, maxLength }) {
  return (
    <label>
      {label}
      <input
        name={name}
        type={type}
        defaultValue={value}
        min={min}
        step={step}
        maxLength={maxLength}
        required
      />
    </label>
  );
}
function Status({ value }) {
  return (
    <span className={`status status-${value.toLowerCase()}`}>
      {value.replaceAll("_", " ").toLowerCase()}
    </span>
  );
}
function Empty({ children }) {
  return <p className="empty">{children}</p>;
}

function App() {
  const [session, setSession] = useState(null);
  const [page, setPage] = useState("Meetings");
  const [data, setData] = useState(emptyData);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [refresh, setRefresh] = useState(0);
  const [form, setForm] = useState("");
  const [editing, setEditing] = useState(null);
  const [date, setDate] = useState("");
  const [club, setClub] = useState("WINX");
  const [eventClub, setEventClub] = useState("");
  const [roster, setRoster] = useState(null);
  const role = session?.user.role;
  const isHead = role === "CLUB_HEAD";
  const isFinance = role === "FINANCE_STAFF";

  useEffect(() => {
    if (!session) return;
    let active = true;
    async function load() {
      setLoading(true);
      setError("");
      try {
        const user = session.user,
          header = session.header;
        const member = ["CLUB_HEAD", "MEMBER"].includes(user.role);
        const roomAccess = member || user.role === "ROOM_COORDINATOR";
        const interviewAccess = ["CLUB_HEAD", "CANDIDATE"].includes(user.role);
        const financialAccess = ["CLUB_HEAD", "FINANCE_STAFF"].includes(
          user.role,
        );
        const eventAccess = [
          "STUDENT",
          "MEMBER",
          "CANDIDATE",
          "CLUB_HEAD",
        ].includes(user.role);
        const [
          events,
          tickets,
          clubs,
          meetings,
          rooms,
          requests,
          announcements,
          interviews,
          budget,
        ] = await Promise.all([
          eventAccess ? request("/events", header) : [],
          eventAccess ? request("/events/my-reservations", header) : [],
          request("/clubs", header),
          member ? request("/meetings", header) : [],
          roomAccess ? request("/rooms", header) : [],
          roomAccess ? request("/room-requests", header) : [],
          member ? request("/announcements", header) : [],
          interviewAccess ? request("/interviews", header) : [],
          financialAccess
            ? request(
                `/budgets/${user.role === "CLUB_HEAD" ? user.clubCode : club}`,
                header,
              )
            : null,
        ]);
        if (active)
          setData({
            events,
            tickets,
            clubs,
            meetings,
            rooms,
            requests,
            announcements,
            interviews,
            budget,
          });
      } catch (e) {
        if (active) setError(e.message);
      } finally {
        if (active) setLoading(false);
      }
    }
    load();
    return () => {
      active = false;
    };
  }, [session, club, refresh]);

  async function login(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    const values = new FormData(event.currentTarget);
    const bytes = new TextEncoder().encode(
      `${values.get("email").trim()}:${values.get("password")}`,
    );
    const header = `Basic ${btoa(Array.from(bytes, (byte) => String.fromCharCode(byte)).join(""))}`;
    try {
      const user = await request("/auth/me", header);
      setData(emptyData);
      setForm("");
      setEditing(null);
      setDate("");
      setEventClub("");
      setRoster(null);
      setNotice("");
      setPage(pages[user.role][0]);
      setClub(user.clubCode || "WINX");
      setSession({ user, header });
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  function navigate(nextPage) {
    setPage(nextPage);
    setRoster(null);
    setForm("");
    setEditing(null);
    setError("");
    setNotice("");
  }
  function logout() {
    setSession(null);
    setRoster(null);
    setData(emptyData);
    setError("");
    setNotice("");
    setForm("");
    setEditing(null);
  }
  async function act(path, method, body, message) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const result = await request(path, session.header, method, body);
      setRoster(null);
      setNotice(typeof message === "function" ? message(result) : message);
      setForm("");
      setEditing(null);
      setRefresh((value) => value + 1);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  function submit(
    event,
    path,
    method,
    message,
    transform = (values) => values,
  ) {
    event.preventDefault();
    act(
      path,
      method,
      transform(Object.fromEntries(new FormData(event.currentTarget))),
      message,
    );
  }
  function toggleForm(name) {
    setForm((current) => (current === name ? "" : name));
    setEditing(null);
  }

  if (!session)
    return (
      <main className="login-page">
        <h1>Student Club Management</h1>
        <section className="login-box">
          <h2>Sign in</h2>
          <p>Use your approved SDU account.</p>
          <form onSubmit={login}>
            <Field label="Email" name="email" type="email" />
            <Field label="Password" name="password" type="password" />
            {error && (
              <p className="message error" role="alert">
                {error}
              </p>
            )}
            <button disabled={busy}>{busy ? "Signing in…" : "Sign in"}</button>
          </form>
        </section>
      </main>
    );

  const user = session.user;
  const ownClub = data.clubs.find((item) => item.code === user.clubCode);
  const bookingFor = (id) =>
    data.requests.find(
      (item) =>
        item.meetingId === id && ["APPROVED", "PENDING"].includes(item.status),
    ) || data.requests.find((item) => item.meetingId === id);
  async function participants(meeting) {
    setBusy(true);
    setError("");
    try {
      const rows = await request(
        `/events/${meeting.id}/participants`,
        session.header,
      );
      setRoster({ title: meeting.title, rows });
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  const shownMeetings = data.meetings.filter(
    (item) => !date || item.date === date,
  );
  const shownBudget =
    data.budget?.clubCode === (isHead ? user.clubCode : club)
      ? data.budget
      : null;
  const showRooms = (isHead && page === "Meetings") || page === "Room requests";

  return (
    <div className="app">
      <header className="site-header">
        <div>
          <h1>Student Club Management</h1>
          <p>{ownClub?.name || user.clubCode || "SDU University"}</p>
        </div>
        <div className="account">
          <span>
            {user.displayName}
            <small>{roleNames[role]}</small>
          </span>
          <button className="secondary" onClick={logout} disabled={busy}>
            Sign out
          </button>
        </div>
      </header>
      <nav className="tabs" aria-label="Main navigation">
        {pages[role].map((name) => (
          <button
            key={name}
            aria-current={page === name ? "page" : undefined}
            className={page === name ? "selected" : ""}
            onClick={() => navigate(name)}
          >
            {name}
          </button>
        ))}
      </nav>
      <main>
        {error && (
          <p className="message error" role="alert">
            {error}
          </p>
        )}
        {notice && (
          <p className="message success" role="status">
            {notice}
          </p>
        )}
        {loading && (
          <p className="loading" role="status">
            Loading…
          </p>
        )}
        {!loading && (
          <>
            {page === "Meetings" && (
              <section className="section">
                <div className="section-title">
                  <h2>
                    {isHead
                      ? "Club meetings and events"
                      : "Approved club meetings"}
                  </h2>
                  {isHead && (
                    <button
                      disabled={busy}
                      onClick={() => toggleForm("meeting")}
                    >
                      {form === "meeting"
                        ? "Close form"
                        : "Create meeting / event"}
                    </button>
                  )}
                </div>
                {form === "meeting" && (
                  <form
                    className="entry-form"
                    key={editing?.id || "new-meeting"}
                    onSubmit={(event) =>
                      submit(
                        event,
                        editing
                          ? `/room-requests/meetings/${editing.id}`
                          : "/room-requests/meetings",
                        editing ? "PUT" : "POST",
                        editing
                          ? "Saved. Changed room or schedule requires approval again."
                          : "Saved and sent to the coordinator. Hidden from students until approved.",
                        (values) => ({
                          ...values,
                          roomId: Number(values.roomId),
                          capacity: Number(values.capacity),
                        }),
                      )
                    }
                  >
                    <h3>
                      {editing ? "Edit meeting / event" : "New meeting / event"}
                    </h3>
                    <div className="form-grid">
                      <Field
                        label="Title"
                        name="title"
                        value={editing?.title}
                        maxLength={150}
                      />
                      <Field
                        label="Date"
                        name="date"
                        type="date"
                        value={editing?.date}
                        min={today()}
                      />
                      <Field
                        label="Start time"
                        name="time"
                        type="time"
                        value={
                          time(editing?.time) === "—" ? "" : time(editing.time)
                        }
                      />
                      <Field
                        label="End time"
                        name="endTime"
                        type="time"
                        value={
                          time(editing?.endTime) === "—"
                            ? ""
                            : time(editing.endTime)
                        }
                      />
                      <label>
                        Who can attend?
                        <select
                          name="audience"
                          defaultValue={editing?.audience || "CLUB_ONLY"}
                          required
                        >
                          <option value="CLUB_ONLY">Club members only</option>
                          <option value="PUBLIC">All SDU students</option>
                        </select>
                      </label>
                      <Field
                        label="Number of places"
                        name="capacity"
                        type="number"
                        min="1"
                        step="1"
                        value={editing?.capacity || 20}
                      />
                      <label>
                        Room to request
                        <select
                          name="roomId"
                          required
                          defaultValue={bookingFor(editing?.id)?.roomId || ""}
                        >
                          <option value="" disabled>
                            Select a room
                          </option>
                          {data.rooms.map((room) => (
                            <option key={room.id} value={room.id}>
                              {room.name} — {room.capacity} seats
                            </option>
                          ))}
                        </select>
                      </label>
                    </div>
                    <p className="hint">
                      The room is not booked yet. Save sends a request to
                      university staff. Students can see this meeting only after
                      approval. Changing the date, time or room cancels existing
                      event reservations.
                    </p>
                    <button disabled={busy}>Save and request approval</button>
                  </form>
                )}
                <div className="filter-row">
                  <label>
                    Filter by date
                    <input
                      aria-label="Filter by date"
                      type="date"
                      value={date}
                      onChange={(event) => setDate(event.target.value)}
                    />
                  </label>
                  {date && (
                    <button className="secondary" onClick={() => setDate("")}>
                      Show all
                    </button>
                  )}
                </div>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Title</th>
                        <th>Date</th>
                        <th>Time</th>
                        <th>Audience / places</th>
                        <th>Confirmed room</th>
                        <th>Room approval</th>
                        {isHead && <th>Actions</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {shownMeetings.map((item) => (
                        <tr key={item.id}>
                          <td>{item.title}</td>
                          <td>{item.date}</td>
                          <td className="nowrap">
                            {time(item.time)}–{time(item.endTime)}
                          </td>
                          <td>
                            {item.audience === "PUBLIC"
                              ? "All students"
                              : "Club members"}
                            <small className="reservation-owner">
                              {item.capacity} places
                            </small>
                          </td>
                          <td>
                            {item.status !== "CANCELLED" &&
                            bookingFor(item.id)?.status === "APPROVED"
                              ? bookingFor(item.id).roomName
                              : "Not approved"}
                          </td>
                          <td>
                            <Status
                              value={
                                item.status === "CANCELLED"
                                  ? "CANCELLED"
                                  : bookingFor(item.id)?.status || "DRAFT"
                              }
                            />
                            {bookingFor(item.id)?.status === "PENDING" && (
                              <small className="reservation-owner">
                                Requested: {bookingFor(item.id).roomName}
                              </small>
                            )}
                          </td>
                          {isHead && (
                            <td>
                              {item.status !== "CANCELLED" && (
                                <div className="actions">
                                  <button
                                    className="secondary"
                                    disabled={busy}
                                    onClick={() => {
                                      setEditing(item);
                                      setForm("meeting");
                                    }}
                                  >
                                    Edit
                                  </button>
                                  <button
                                    className="danger"
                                    disabled={busy}
                                    onClick={() => {
                                      if (
                                        window.confirm(
                                          "Cancel this meeting? Its room reservation will be released.",
                                        )
                                      )
                                        act(
                                          `/meetings/${item.id}/cancel`,
                                          "POST",
                                          undefined,
                                          "Meeting cancelled.",
                                        );
                                    }}
                                  >
                                    Cancel
                                  </button>
                                  <button
                                    className="secondary"
                                    disabled={busy}
                                    onClick={() => participants(item)}
                                  >
                                    Participants
                                  </button>
                                </div>
                              )}
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                {!shownMeetings.length && (
                  <Empty>No approved meetings to show.</Empty>
                )}
                {roster && (
                  <div className="entry-form">
                    <div className="section-title">
                      <h3>Participants: {roster.title}</h3>
                      <button
                        className="secondary"
                        onClick={() => setRoster(null)}
                      >
                        Close
                      </button>
                    </div>
                    <div className="table-wrap">
                      <table>
                        <thead>
                          <tr>
                            <th>Name</th>
                            <th>Email</th>
                            <th>Status</th>
                            <th>Waiting position</th>
                          </tr>
                        </thead>
                        <tbody>
                          {roster.rows.map((row) => (
                            <tr key={row.email}>
                              <td>{row.name}</td>
                              <td>{row.email}</td>
                              <td>
                                <Status value={row.status} />
                              </td>
                              <td>{row.waitingPosition || "—"}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                    {!roster.rows.length && <Empty>No reservations yet.</Empty>}
                  </div>
                )}
              </section>
            )}

            {showRooms && (
              <section className="section">
                <h2>Room requests</h2>
                <p className="hint">
                  A room is reserved only after the coordinator approves the
                  request.
                </p>
                {isHead && (
                  <p className="hint">
                    Requests are sent from the meeting form above. To retry a
                    rejected request, edit the meeting and save it again.
                  </p>
                )}
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Meeting</th>
                        {role === "ROOM_COORDINATOR" && <th>Club</th>}
                        <th>Room</th>
                        <th>Date</th>
                        <th>Time</th>
                        <th>Status</th>
                        {role === "ROOM_COORDINATOR" && <th>Decision</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {data.requests.map((item) => (
                        <tr key={item.id}>
                          <td>{item.meetingTitle}</td>
                          {role === "ROOM_COORDINATOR" && (
                            <td>{item.clubCode}</td>
                          )}
                          <td>{item.roomName}</td>
                          <td>{item.date}</td>
                          <td className="nowrap">
                            {time(item.startTime)}–{time(item.endTime)}
                          </td>
                          <td>
                            <Status value={item.status} />
                          </td>
                          {role === "ROOM_COORDINATOR" && (
                            <td>
                              {item.status === "PENDING" ? (
                                <div className="actions">
                                  <button
                                    disabled={busy}
                                    onClick={() =>
                                      act(
                                        `/room-requests/${item.id}/approve`,
                                        "POST",
                                        undefined,
                                        "Room request approved.",
                                      )
                                    }
                                  >
                                    Approve
                                  </button>
                                  <button
                                    className="secondary"
                                    disabled={busy}
                                    onClick={() =>
                                      act(
                                        `/room-requests/${item.id}/reject`,
                                        "POST",
                                        undefined,
                                        "Room request rejected.",
                                      )
                                    }
                                  >
                                    Reject
                                  </button>
                                </div>
                              ) : (
                                "—"
                              )}
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                {!data.requests.length && <Empty>No room requests yet.</Empty>}
              </section>
            )}

            {page === "Events" && (
              <>
                <section className="section">
                  <div className="section-title">
                    <h2>Available events</h2>
                    <button
                      className="secondary"
                      disabled={busy}
                      onClick={() => setRefresh((value) => value + 1)}
                    >
                      Refresh
                    </button>
                  </div>
                  <p className="hint">
                    Only approved upcoming events are shown. Club-only meetings
                    are visible to members of that club.
                  </p>
                  <label className="club-select">
                    Filter by club
                    <select
                      value={eventClub}
                      onChange={(event) => setEventClub(event.target.value)}
                    >
                      <option value="">All clubs</option>
                      {data.clubs.map((item) => (
                        <option key={item.code} value={item.code}>
                          {item.name}
                        </option>
                      ))}
                    </select>
                  </label>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Event</th>
                          <th>Club</th>
                          <th>Date / time</th>
                          <th>Confirmed room</th>
                          <th>Places</th>
                          <th>Reservation</th>
                        </tr>
                      </thead>
                      <tbody>
                        {data.events
                          .filter(
                            (item) => !eventClub || item.clubCode === eventClub,
                          )
                          .map((item) => (
                            <tr key={item.id}>
                              <td>
                                {item.title}
                                <small className="reservation-owner">
                                  {item.audience === "PUBLIC"
                                    ? "All SDU students"
                                    : "Club members only"}
                                </small>
                              </td>
                              <td>
                                {data.clubs.find(
                                  (c) => c.code === item.clubCode,
                                )?.name || item.clubCode}
                              </td>
                              <td>
                                {item.date}
                                <small className="reservation-owner nowrap">
                                  {time(item.time)}–{time(item.endTime)}
                                </small>
                              </td>
                              <td>{item.confirmedRoom}</td>
                              <td>
                                {item.availableSeats} of {item.capacity} free
                                <small className="reservation-owner">
                                  {item.waitingCount} waiting
                                </small>
                              </td>
                              <td>
                                {["CONFIRMED", "WAITLISTED"].includes(
                                  item.myStatus,
                                ) ? (
                                  <>
                                    <Status value={item.myStatus} />
                                    {item.waitingPosition > 0 && (
                                      <small className="reservation-owner">
                                        Position {item.waitingPosition}
                                      </small>
                                    )}
                                  </>
                                ) : (
                                  <button
                                    disabled={busy}
                                    onClick={() =>
                                      act(
                                        `/events/${item.id}/reserve`,
                                        "POST",
                                        undefined,
                                        (result) =>
                                          result.status === "CONFIRMED"
                                            ? "Your place is reserved. Your ticket is below."
                                            : "Added to the waiting list. This is not a confirmed place.",
                                      )
                                    }
                                  >
                                    {item.availableSeats > 0
                                      ? "Reserve a place"
                                      : "Join waiting list"}
                                  </button>
                                )}
                              </td>
                            </tr>
                          ))}
                      </tbody>
                    </table>
                  </div>
                  {!data.events.filter(
                    (item) => !eventClub || item.clubCode === eventClub,
                  ).length && (
                    <Empty>No approved upcoming events available.</Empty>
                  )}
                </section>
                <section className="section">
                  <h2>My reservations</h2>
                  <p className="hint">
                    A waiting-list entry is not a ticket. If a place becomes
                    free, the first waiting student is confirmed automatically.
                    Press Refresh to see changes. Rescheduled or cancelled
                    events require a new reservation.
                  </p>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Event</th>
                          <th>Date / time</th>
                          <th>Room</th>
                          <th>Status</th>
                          <th>Ticket / waiting position</th>
                          <th>Action</th>
                        </tr>
                      </thead>
                      <tbody>
                        {data.tickets.map((item) => (
                          <tr key={item.eventId}>
                            <td>{item.title}</td>
                            <td>
                              {item.date}
                              <small className="reservation-owner nowrap">
                                {time(item.time)}–{time(item.endTime)}
                              </small>
                            </td>
                            <td>{item.confirmedRoom}</td>
                            <td>
                              <Status value={item.status} />
                            </td>
                            <td>
                              {item.status === "CONFIRMED" ? (
                                <code className="ticket-code">
                                  {item.ticketCode}
                                </code>
                              ) : item.status === "WAITLISTED" ? (
                                `Waiting position: ${item.waitingPosition}`
                              ) : (
                                "No valid ticket"
                              )}
                            </td>
                            <td>
                              {["CONFIRMED", "WAITLISTED"].includes(
                                item.status,
                              ) && (
                                <button
                                  className="secondary"
                                  disabled={busy}
                                  onClick={() =>
                                    act(
                                      `/events/${item.eventId}/cancel`,
                                      "POST",
                                      undefined,
                                      "Your reservation was cancelled.",
                                    )
                                  }
                                >
                                  Cancel reservation
                                </button>
                              )}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  {!data.tickets.length && (
                    <Empty>You have no reservations.</Empty>
                  )}
                </section>
              </>
            )}

            {page === "Announcements" && (
              <section className="section">
                <div className="section-title">
                  <h2>Club announcements</h2>
                  {isHead && (
                    <button
                      disabled={busy}
                      onClick={() => toggleForm("announcement")}
                    >
                      {form === "announcement"
                        ? "Close form"
                        : "Add announcement"}
                    </button>
                  )}
                </div>
                {form === "announcement" && (
                  <form
                    className="entry-form"
                    onSubmit={(event) =>
                      submit(
                        event,
                        "/announcements",
                        "POST",
                        "Announcement published.",
                      )
                    }
                  >
                    <Field label="Title" name="title" maxLength={150} />
                    <label>
                      Message
                      <textarea
                        name="body"
                        rows={4}
                        maxLength={4000}
                        required
                      />
                    </label>
                    <button disabled={busy}>Publish</button>
                  </form>
                )}
                {data.announcements.map((item) => (
                  <article className="announcement" key={item.id}>
                    <h3>{item.title}</h3>
                    <p className="announcement-body">{item.body}</p>
                    <p className="hint">
                      {item.author} ·{" "}
                      {new Date(item.createdAt).toLocaleString("en-GB")}
                    </p>
                  </article>
                ))}
                {!data.announcements.length && (
                  <Empty>No announcements yet.</Empty>
                )}
              </section>
            )}

            {page === "Interviews" && (
              <section className="section">
                <div className="section-title">
                  <h2>Interview slots</h2>
                  {isHead && (
                    <button
                      disabled={busy}
                      onClick={() => toggleForm("interview")}
                    >
                      {form === "interview" ? "Close form" : "Add slot"}
                    </button>
                  )}
                </div>
                {form === "interview" && (
                  <form
                    className="entry-form"
                    onSubmit={(event) =>
                      submit(
                        event,
                        "/interviews",
                        "POST",
                        "Interview slot created.",
                        ({ venue, ...values }) => ({
                          ...values,
                          location:
                            venue === "online" ? "Online" : "Approved room",
                          meetingId: venue === "online" ? null : Number(venue),
                        }),
                      )
                    }
                  >
                    <div className="form-grid">
                      <Field label="Title" name="title" maxLength={150} />
                      <Field
                        label="Date"
                        name="date"
                        type="date"
                        min={today()}
                      />
                      <Field label="Start time" name="startTime" type="time" />
                      <Field label="End time" name="endTime" type="time" />
                      <label>
                        Interview location
                        <select name="venue" defaultValue="online" required>
                          <option value="online">
                            Online — no university room
                          </option>
                          {data.meetings
                            .filter(
                              (m) =>
                                m.status === "ACTIVE" &&
                                bookingFor(m.id)?.status === "APPROVED",
                            )
                            .map((m) => (
                              <option key={m.id} value={m.id}>
                                {m.title} · {m.date} ·{" "}
                                {bookingFor(m.id).roomName} · {time(m.time)}–
                                {time(m.endTime)}
                              </option>
                            ))}
                        </select>
                      </label>
                      <p className="hint">
                        For an on-campus interview, choose an approved meeting
                        booking and keep the slot within its date and time.
                      </p>
                    </div>
                    <button disabled={busy}>Save slot</button>
                  </form>
                )}
                {role === "CANDIDATE" && (
                  <p className="hint">
                    Choose an available slot. You can cancel your own
                    reservation.
                  </p>
                )}
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Title</th>
                        <th>Club</th>
                        <th>Date</th>
                        <th>Time</th>
                        <th>Location</th>
                        <th>Status</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {data.interviews.map((item) => (
                        <tr key={item.id}>
                          <td>{item.title}</td>
                          <td>
                            {data.clubs.find((c) => c.code === item.clubCode)
                              ?.name || item.clubCode}
                          </td>
                          <td>{item.date}</td>
                          <td className="nowrap">
                            {time(item.startTime)}–{time(item.endTime)}
                          </td>
                          <td>{item.location}</td>
                          <td>
                            <Status
                              value={
                                item.cancelled
                                  ? "CANCELLED"
                                  : item.mine
                                    ? "YOUR_RESERVATION"
                                    : item.available
                                      ? "AVAILABLE"
                                      : "UNAVAILABLE"
                              }
                            />
                            {isHead && item.candidateEmail && (
                              <small className="reservation-owner">
                                {item.candidateEmail}
                              </small>
                            )}
                          </td>
                          <td>
                            {role === "CANDIDATE" && item.available && (
                              <button
                                disabled={busy}
                                onClick={() =>
                                  act(
                                    `/interviews/${item.id}/reserve`,
                                    "POST",
                                    undefined,
                                    "Interview reserved.",
                                  )
                                }
                              >
                                Reserve
                              </button>
                            )}
                            {role === "CANDIDATE" && item.mine && (
                              <button
                                className="secondary"
                                disabled={busy}
                                onClick={() =>
                                  act(
                                    `/interviews/${item.id}/release`,
                                    "POST",
                                    undefined,
                                    "Reservation cancelled.",
                                  )
                                }
                              >
                                Cancel reservation
                              </button>
                            )}
                            {isHead && !item.cancelled && (
                              <button
                                className="danger"
                                disabled={busy}
                                onClick={() => {
                                  if (
                                    window.confirm(
                                      "Cancel this interview slot?",
                                    )
                                  )
                                    act(
                                      `/interviews/${item.id}/cancel`,
                                      "POST",
                                      undefined,
                                      "Interview slot cancelled.",
                                    );
                                }}
                              >
                                Cancel slot
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                {!data.interviews.length && (
                  <Empty>No interview slots yet.</Empty>
                )}
              </section>
            )}

            {page === "Budget" && (
              <section className="section">
                <h2>Club budget</h2>
                {isFinance && (
                  <label className="club-select">
                    Club
                    <select
                      value={club}
                      onChange={(event) => setClub(event.target.value)}
                    >
                      {data.clubs.map((item) => (
                        <option key={item.code} value={item.code}>
                          {item.name}
                        </option>
                      ))}
                    </select>
                  </label>
                )}
                {shownBudget && (
                  <>
                    <dl className="budget-summary">
                      <div>
                        <dt>Allocated</dt>
                        <dd>{money(shownBudget.allocated)} ₸</dd>
                      </div>
                      <div>
                        <dt>Expenses</dt>
                        <dd>{money(shownBudget.spent)} ₸</dd>
                      </div>
                      <div>
                        <dt>Remaining</dt>
                        <dd>{money(shownBudget.remaining)} ₸</dd>
                      </div>
                    </dl>
                    {Number(shownBudget.remaining) < 0 && (
                      <p className="message error">
                        Expenses exceed the allocated budget.
                      </p>
                    )}
                    {isFinance && (
                      <form
                        className="entry-form"
                        onSubmit={(event) =>
                          submit(
                            event,
                            `/budgets/${club}`,
                            "PUT",
                            "Budget updated.",
                          )
                        }
                      >
                        <Field
                          label="Total allocation (KZT)"
                          name="amount"
                          type="number"
                          min="0"
                          step="0.01"
                        />
                        <p className="hint">
                          This replaces the total allocation.
                        </p>
                        <button disabled={busy}>Set budget</button>
                      </form>
                    )}
                    <div className="section-title">
                      <h3>Expense records</h3>
                      {isHead && (
                        <button
                          disabled={busy}
                          onClick={() => toggleForm("expense")}
                        >
                          {form === "expense" ? "Close form" : "Add expense"}
                        </button>
                      )}
                    </div>
                    {form === "expense" && (
                      <form
                        className="entry-form"
                        onSubmit={(event) =>
                          submit(
                            event,
                            `/budgets/${user.clubCode}/expenses`,
                            "POST",
                            "Expense recorded.",
                          )
                        }
                      >
                        <div className="form-grid two-fields">
                          <Field
                            label="Amount (KZT)"
                            name="amount"
                            type="number"
                            min="0.01"
                            step="0.01"
                          />
                          <Field
                            label="Date"
                            name="date"
                            type="date"
                            value={today()}
                          />
                          <Field
                            label="Description"
                            name="description"
                            maxLength={500}
                          />
                          <Field
                            label="Receipt reference"
                            name="receiptReference"
                            maxLength={200}
                          />
                        </div>
                        <button disabled={busy}>Save expense</button>
                      </form>
                    )}
                    <div className="table-wrap">
                      <table>
                        <thead>
                          <tr>
                            <th>Description</th>
                            <th>Date</th>
                            <th>Receipt reference</th>
                            <th className="number">Amount (KZT)</th>
                          </tr>
                        </thead>
                        <tbody>
                          {shownBudget.expenses.map((item) => (
                            <tr key={item.id}>
                              <td>{item.description}</td>
                              <td>{item.expenseDate}</td>
                              <td>{item.receiptReference}</td>
                              <td className="number">{money(item.amount)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                    {!shownBudget.expenses.length && (
                      <Empty>No expenses recorded.</Empty>
                    )}
                  </>
                )}
                <p className="hint">
                  Financial records only. No money transfers or receipt uploads.
                </p>
              </section>
            )}
          </>
        )}
      </main>
      <footer>Team Winx · SDU University</footer>
    </div>
  );
}
export default App;

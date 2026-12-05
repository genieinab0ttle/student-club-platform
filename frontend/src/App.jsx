import { useEffect, useState } from "react";
import "./App.css";
const API = import.meta.env.VITE_API_URL || "/api";
const money = (n) =>
  new Intl.NumberFormat("en-US", { maximumFractionDigits: 2 }).format(
    Number(n || 0),
  );
const today = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
};
const roleNames = {
  CLUB_HEAD: "Club head",
  MEMBER: "Club member",
  ROOM_COORDINATOR: "Room coordinator",
  CANDIDATE: "Club candidate",
  FINANCE_STAFF: "Finance staff",
};
const navByRole = {
  CLUB_HEAD: [
    "overview",
    "meetings",
    "rooms",
    "announcements",
    "interviews",
    "budget",
    "clubs",
  ],
  MEMBER: ["overview", "meetings", "rooms", "announcements", "clubs"],
  ROOM_COORDINATOR: ["overview", "rooms", "clubs"],
  CANDIDATE: ["overview", "interviews", "clubs"],
  FINANCE_STAFF: ["overview", "budget", "clubs"],
};
const titles = {
  overview: "Your campus, connected.",
  meetings: "Make time for your club.",
  rooms: "A space for every idea.",
  announcements: "Keep everyone in the loop.",
  interviews: "Your next chapter starts here.",
  budget: "Know where your club stands.",
  clubs: "Find your people.",
};
const labels = {
  overview: "Overview",
  meetings: "Meetings",
  rooms: "Room requests",
  announcements: "Announcements",
  interviews: "Interviews",
  budget: "Budget & expenses",
  clubs: "Club directory",
};
function Icon({ name, size = 20 }) {
  const paths = {
    overview: "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z",
    meetings: "M4 5h16v16H4z M8 3v4 M16 3v4 M4 11h16",
    rooms: "M4 21V3h12v18 M2 21h20 M12 12h.01 M16 7h4v14",
    announcements: "M3 10v4h4l11 5V5L7 10H3z M7 14l2 7",
    interviews:
      "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 3a4 4 0 1 0 0 8a4 4 0 1 0 0-8 M20 8v6 M17 11h6",
    budget: "M3 6h18v15H3z M3 6V3h15v3 M16 11h5v5h-5z",
    clubs: "M8 21v-6h8v6 M3 10l9-7 9 7v11H3z",
    arrow: "M5 12h14 M13 6l6 6-6 6",
    logout: "M9 4H4v16h5 M10 12h11 M17 8l4 4-4 4",
    plus: "M12 5v14 M5 12h14",
    check: "M5 12l4 4L19 6",
  };
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.6"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d={paths[name] || paths.clubs} />
    </svg>
  );
}
async function request(path, header, method = "GET", body) {
  const res = await fetch(`${API}${path}`, {
    method,
    headers: {
      ...(header ? { Authorization: header } : {}),
      ...(body ? { "Content-Type": "application/json" } : {}),
    },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  if (!res.ok) {
    let error;
    try {
      error = await res.json();
    } catch {
      error = {};
    }
    throw new Error(
      error.message ||
        (res.status === 401
          ? "Please check your email and password."
          : `Request failed (${res.status}). Please try again.`),
    );
  }
  return res.status === 204 ? null : res.json();
}
function Status({ value }) {
  return (
    <span className={`status ${String(value).toLowerCase()}`}>
      {String(value).replaceAll("_", " ")}
    </span>
  );
}
function Empty({ title, detail }) {
  return (
    <div className="empty">
      <span className="empty-icon">
        <Icon name="clubs" size={27} />
      </span>
      <h3>{title}</h3>
      <p>{detail}</p>
    </div>
  );
}
function Field({
  label,
  name,
  type = "text",
  required = true,
  defaultValue,
  min,
  step,
  placeholder,
}) {
  return (
    <label className="field">
      {label}
      <input
        name={name}
        type={type}
        required={required}
        defaultValue={defaultValue}
        min={min}
        step={step}
        placeholder={placeholder}
      />
    </label>
  );
}
function SectionTitle({ eyebrow, title, children }) {
  return (
    <div className="section-heading">
      <div>
        <span className="eyebrow">{eyebrow}</span>
        <h2>{title}</h2>
      </div>
      {children}
    </div>
  );
}
function Calendar({ selected, onSelect }) {
  const [offset, setOffset] = useState(0);
  const current = new Date();
  const month = new Date(current.getFullYear(), current.getMonth() + offset, 1);
  const start = (month.getDay() + 6) % 7;
  const days = new Date(month.getFullYear(), month.getMonth() + 1, 0).getDate();
  return (
    <div className="calendar">
      <div className="calendar-top">
        <strong>
          {month.toLocaleDateString("en-US", {
            month: "long",
            year: "numeric",
          })}
        </strong>
        <div>
          <button
            aria-label="Previous month"
            onClick={() => setOffset((o) => o - 1)}
          >
            ‹
          </button>
          <button
            aria-label="Next month"
            onClick={() => setOffset((o) => o + 1)}
          >
            ›
          </button>
        </div>
      </div>
      <div className="calendar-grid">
        {["M", "T", "W", "T", "F", "S", "S"].map((d, i) => (
          <span key={i}>{d}</span>
        ))}
        {Array.from({ length: start }, (_, i) => (
          <span key={`b${i}`} />
        ))}
        {Array.from({ length: days }, (_, i) => {
          const date = `${month.getFullYear()}-${String(month.getMonth() + 1).padStart(2, "0")}-${String(i + 1).padStart(2, "0")}`;
          return (
            <button
              key={date}
              className={`${date === selected ? "selected" : ""} ${date === today() ? "today" : ""}`}
              onClick={() => onSelect(selected === date ? "" : date)}
            >
              {i + 1}
            </button>
          );
        })}
      </div>
    </div>
  );
}
function App() {
  const [session, setSession] = useState(null),
    [view, setView] = useState("overview"),
    [data, setData] = useState({
      clubs: [],
      meetings: [],
      rooms: [],
      requests: [],
      announcements: [],
      interviews: [],
      budget: null,
    });
  const [loading, setLoading] = useState(false),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(""),
    [notice, setNotice] = useState(""),
    [refresh, setRefresh] = useState(0),
    [club, setClub] = useState("WINX"),
    [date, setDate] = useState(""),
    [editing, setEditing] = useState(null),
    [form, setForm] = useState(false),
    [mobile, setMobile] = useState(false);
  const role = session?.user.role;
  const isHead = role === "CLUB_HEAD";
  const isFinance = role === "FINANCE_STAFF";
  useEffect(() => {
    if (!session) return;
    let live = true;
    async function load() {
      setLoading(true);
      setError("");
      try {
        const u = session.user,
          headMember = ["CLUB_HEAD", "MEMBER"].includes(u.role),
          roomRole = ["CLUB_HEAD", "MEMBER", "ROOM_COORDINATOR"].includes(
            u.role,
          ),
          interviewRole = ["CLUB_HEAD", "CANDIDATE"].includes(u.role);
        const h = session.header;
        const [
          clubs,
          meetings,
          rooms,
          requests,
          announcements,
          interviews,
          budget,
        ] = await Promise.all([
          request("/clubs", h),
          headMember ? request("/meetings", h) : [],
          roomRole ? request("/rooms", h) : [],
          roomRole ? request("/room-requests", h) : [],
          headMember ? request("/announcements", h) : [],
          interviewRole ? request("/interviews", h) : [],
          ["CLUB_HEAD", "FINANCE_STAFF"].includes(u.role)
            ? request(
                `/budgets/${u.role === "CLUB_HEAD" ? u.clubCode : club}`,
                h,
              )
            : null,
        ]);
        if (live)
          setData({
            clubs,
            meetings,
            rooms,
            requests,
            announcements,
            interviews,
            budget,
          });
      } catch (e) {
        if (live) setError(e.message);
      } finally {
        if (live) setLoading(false);
      }
    }
    load();
    return () => {
      live = false;
    };
  }, [session, club, refresh]);
  async function login(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    const fields = new FormData(e.currentTarget);
    const bytes = new TextEncoder().encode(
      `${fields.get("email").trim()}:${fields.get("password")}`,
    );
    const header = `Basic ${btoa(Array.from(bytes, (b) => String.fromCharCode(b)).join(""))}`;
    try {
      const user = await request("/auth/me", header);
      setSession({ user, header });
      setClub(user.clubCode || "WINX");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function act(path, method, body, message) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await request(path, session.header, method, body);
      setNotice(message);
      setForm(false);
      setEditing(null);
      setRefresh((n) => n + 1);
      return true;
    } catch (e) {
      setError(e.message);
      return false;
    } finally {
      setBusy(false);
    }
  }
  function navigate(v) {
    setView(v);
    setForm(false);
    setEditing(null);
    setError("");
    setNotice("");
    setMobile(false);
  }
  function submit(e, path, method, message, transform = (x) => x) {
    e.preventDefault();
    const values = Object.fromEntries(new FormData(e.currentTarget));
    return act(path, method, transform(values), message);
  }
  const clubInfo = data.clubs.find(
    (c) => c.code === (session?.user.clubCode || club),
  );
  const activeMeetings = data.meetings.filter((m) => m.status !== "CANCELLED");
  const pending = data.requests.filter((r) => r.status === "PENDING");
  const slots = data.interviews.filter((s) => s.available);
  const upcoming = activeMeetings
    .filter((m) => m.date >= today())
    .sort((a, b) => `${a.date}${a.time}`.localeCompare(`${b.date}${b.time}`));
  if (!session)
    return (
      <div className="login-layout">
        <section className="login-story">
          <a className="brand" href="#">
            <span className="brand-mark">w.</span>
            <span>
              winx<span className="brand-sub">SDU CLUB PLATFORM</span>
            </span>
          </a>
          <div className="login-copy">
            <span className="eyebrow light">BUILT AROUND YOUR PEOPLE</span>
            <h1>
              Good things
              <br />
              happen
              <br />
              <em>together.</em>
            </h1>
            <p>
              Your meetings, your next club, your biggest ideas.
              <br />
              One place to bring campus life together.
            </p>
          </div>
          <div className="orbit orbit-one" />
          <div className="orbit orbit-two" />
          <span className="story-footer">Student-led. Campus-connected.</span>
        </section>
        <section className="login-side">
          <div className="login-panel">
            <span className="eyebrow">WELCOME TO YOUR CLUB SPACE</span>
            <h2>
              Make yourself
              <br />
              at home.
            </h2>
            <p className="muted">Sign in with your approved SDU account.</p>
            <form onSubmit={login}>
              <Field
                label="University email"
                name="email"
                type="email"
                placeholder="Your approved email"
              />
              <Field
                label="Password"
                name="password"
                type="password"
                placeholder="Enter your password"
              />
              {error && (
                <div role="alert" className="alert error">
                  {error}
                </div>
              )}
              <button className="button primary full" disabled={busy}>
                {busy ? "Signing in…" : "Sign in"}
                <Icon name="arrow" />
              </button>
            </form>
            <p className="login-note">
              Accounts and club roles are assigned in advance.
              <br />
              Need access? Contact your club representative.
            </p>
          </div>
          <p className="login-foot">Team Winx · SDU University</p>
        </section>
      </div>
    );
  const user = session.user;
  const meetingForm = (
    <form
      className="editor"
      key={editing?.id || "new"}
      onSubmit={(e) =>
        submit(
          e,
          editing ? `/meetings/${editing.id}` : "/meetings",
          editing ? "PUT" : "POST",
          editing
            ? "Meeting updated. Previous room approval is released if its schedule changes."
            : "Meeting created. You can now request a room.",
        )
      }
    >
      <div className="editor-title">
        <h3>{editing ? "Edit meeting" : "Plan a meeting"}</h3>
        <button
          type="button"
          className="text-button"
          onClick={() => {
            setForm(false);
            setEditing(null);
          }}
        >
          Close
        </button>
      </div>
      <div className="form-grid">
        <Field
          label="Meeting title"
          name="title"
          defaultValue={editing?.title}
        />
        <Field
          label="Date"
          name="date"
          type="date"
          min={today()}
          defaultValue={editing?.date}
        />
        <Field
          label="Start time"
          name="time"
          type="time"
          defaultValue={editing?.time?.slice(0, 5)}
        />
        <Field
          label="End time"
          name="endTime"
          type="time"
          defaultValue={editing?.endTime?.slice(0, 5)}
        />
        <Field
          label="Preferred location"
          name="location"
          defaultValue={editing?.location}
          placeholder="A room preference, not a booking"
        />
      </div>
      <button className="button primary" disabled={busy}>
        Save meeting
        <Icon name="check" />
      </button>
    </form>
  );
  return (
    <div className="app-shell">
      <button
        className="mobile-toggle"
        onClick={() => setMobile(!mobile)}
        aria-label="Toggle navigation"
      >
        ☰
      </button>
      <aside className={`sidebar ${mobile ? "open" : ""}`}>
        <a className="brand" href="#" onClick={() => navigate("overview")}>
          <span className="brand-mark">w.</span>
          <span>
            winx<span className="brand-sub">SDU CLUB PLATFORM</span>
          </span>
        </a>
        <div className="workspace-chip">
          <span className="club-dot" />
          <div>
            <strong>
              {user.clubCode
                ? clubInfo?.name || user.clubCode
                : "Campus workspace"}
            </strong>
            <small>{roleNames[role]}</small>
          </div>
        </div>
        <p className="nav-label">YOUR WORKSPACE</p>
        <nav>
          {navByRole[role].map((v) => (
            <button
              key={v}
              className={view === v ? "active" : ""}
              onClick={() => navigate(v)}
            >
              <Icon name={v} />
              <span>{labels[v]}</span>
              {v === "rooms" && pending.length > 0 && <b>{pending.length}</b>}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="semester-card">
            <span className="eyebrow">FALL SEMESTER</span>
            <strong>
              Small plans.
              <br />
              Big campus energy.
            </strong>
            <span>Make your next meeting count.</span>
          </div>
          <div className="account">
            <span className="avatar">{user.displayName.slice(0, 1)}</span>
            <div>
              <strong>{user.displayName}</strong>
              <small>{roleNames[role]}</small>
            </div>
            <button
              aria-label="Sign out"
              title="Sign out"
              onClick={() => {
                setSession(null);
                setData({
                  clubs: [],
                  meetings: [],
                  rooms: [],
                  requests: [],
                  announcements: [],
                  interviews: [],
                  budget: null,
                });
                setView("overview");
                setNotice("");
                setError("");
              }}
            >
              <Icon name="logout" />
            </button>
          </div>
        </div>
      </aside>
      <main className="main-area">
        <header className="topbar">
          <span>
            Workspace <span className="slash">/</span>{" "}
            <strong>{labels[view]}</strong>
          </span>
          <span className="top-date">
            {new Date().toLocaleDateString("en-US", {
              weekday: "short",
              month: "short",
              day: "numeric",
            })}
            <span className="live-dot" /> Local workspace
          </span>
        </header>
        <div className="page">
          <div className="page-heading">
            <div>
              <span className="eyebrow">
                {user.clubCode || "SDU UNIVERSITY"} ·{" "}
                {labels[view].toUpperCase()}
              </span>
              <h1>{titles[view]}</h1>
              <p className="muted">
                {view === "overview"
                  ? `Welcome back, ${user.displayName.split(" ")[0]}. Here’s what’s happening in your workspace.`
                  : "Everything you need, with the right access for your role."}
              </p>
            </div>
            <button
              className="button secondary"
              onClick={() => setRefresh((n) => n + 1)}
              disabled={loading || busy}
            >
              {loading ? "Refreshing…" : "Refresh"}
            </button>
          </div>
          {error && (
            <div role="alert" className="alert error">
              {error}
            </div>
          )}
          {notice && (
            <div role="status" className="alert success">
              {notice}
              <button onClick={() => setNotice("")} aria-label="Dismiss">
                ×
              </button>
            </div>
          )}
          {loading && <div className="loading-bar" aria-label="Loading data" />}
          {view === "overview" && (
            <>
              <section className="welcome-banner">
                <div>
                  <span className="eyebrow light">
                    A LITTLE STRUCTURE. A LOT OF POSSIBILITY.
                  </span>
                  <h2>
                    {role === "CANDIDATE"
                      ? "Your people are out there."
                      : role === "FINANCE_STAFF"
                        ? "Support the next big idea."
                        : role === "ROOM_COORDINATOR"
                          ? "Make room for campus life."
                          : "Turn an idea into a gathering."}
                  </h2>
                  <p>
                    {role === "CANDIDATE"
                      ? "Explore clubs and reserve a recruitment interview."
                      : role === "FINANCE_STAFF"
                        ? "Allocate budgets and review the records behind every club."
                        : "From a first meeting to a full calendar, keep your community moving."}
                  </p>
                  <button
                    className="button lime"
                    onClick={() =>
                      navigate(
                        role === "CANDIDATE"
                          ? "interviews"
                          : role === "FINANCE_STAFF"
                            ? "budget"
                            : role === "ROOM_COORDINATOR"
                              ? "rooms"
                              : "meetings",
                      )
                    }
                  >
                    Open{" "}
                    {role === "CANDIDATE"
                      ? "interviews"
                      : role === "FINANCE_STAFF"
                        ? "budgets"
                        : role === "ROOM_COORDINATOR"
                          ? "room requests"
                          : "meetings"}
                    <Icon name="arrow" />
                  </button>
                </div>
                <div className="banner-art" aria-hidden="true">
                  <div className="art-ring" />
                  <div className="art-star">✳</div>
                  <span className="art-tag">Ideas meet people.</span>
                </div>
              </section>
              <div className="stat-grid">
                {(role === "CANDIDATE"
                  ? [
                      [
                        "Available interviews",
                        slots.length,
                        "Find your next opportunity",
                        "interviews",
                      ],
                      [
                        "Your reservations",
                        data.interviews.filter((s) => s.mine).length,
                        "Keep your calendar clear",
                        "interviews",
                      ],
                      [
                        "Campus clubs",
                        data.clubs.length,
                        "Different interests, shared campus",
                        "clubs",
                      ],
                    ]
                  : role === "FINANCE_STAFF"
                    ? [
                        [
                          "Allocated budget",
                          `${money(data.budget?.allocated)} ₸`,
                          "For the selected club",
                          "budget",
                        ],
                        [
                          "Recorded expenses",
                          `${money(data.budget?.spent)} ₸`,
                          "Manual records, no payments",
                          "budget",
                        ],
                        [
                          "Campus clubs",
                          data.clubs.length,
                          "Explore the club directory",
                          "clubs",
                        ],
                      ]
                    : [
                        [
                          "Upcoming meetings",
                          upcoming.length,
                          "The next things to look forward to",
                          "meetings",
                        ],
                        [
                          "Pending room requests",
                          pending.length,
                          "Waiting for a coordinator decision",
                          "rooms",
                        ],
                        [
                          "Approved reservations",
                          data.requests.filter((r) => r.status === "APPROVED")
                            .length,
                          "A confirmed space to meet",
                          "rooms",
                        ],
                      ]
                ).map(([title, value, sub, target]) => (
                  <button
                    className="stat-card"
                    key={title}
                    onClick={() =>
                      navigate(
                        navByRole[role].includes(target) ? target : "clubs",
                      )
                    }
                  >
                    <span>
                      {title}
                      <Icon name={target} />
                    </span>
                    <strong>{value}</strong>
                    <small>{sub}</small>
                  </button>
                ))}
              </div>
              <div className="two-column">
                <section className="panel">
                  <SectionTitle
                    eyebrow="UP NEXT"
                    title={
                      role === "CANDIDATE"
                        ? "Open interview slots"
                        : role === "FINANCE_STAFF"
                          ? "Club directory"
                          : "On the calendar"
                    }
                  >
                    <button
                      className="text-button"
                      onClick={() =>
                        navigate(
                          role === "CANDIDATE"
                            ? "interviews"
                            : role === "FINANCE_STAFF"
                              ? "clubs"
                              : role === "ROOM_COORDINATOR"
                                ? "rooms"
                                : "meetings",
                        )
                      }
                    >
                      View all →
                    </button>
                  </SectionTitle>
                  {role === "FINANCE_STAFF"
                    ? data.clubs.map((c) => (
                        <div className="list-row" key={c.code}>
                          <span className="list-icon">
                            <Icon name="clubs" />
                          </span>
                          <div>
                            <strong>{c.name}</strong>
                            <small>{c.description}</small>
                          </div>
                        </div>
                      ))
                    : (role === "CANDIDATE" ? slots : upcoming)
                        .slice(0, 4)
                        .map((m) => (
                          <div className="list-row" key={m.id}>
                            <div className="date-tile">
                              <small>
                                {new Date(
                                  m.date + "T12:00:00",
                                ).toLocaleDateString("en-US", {
                                  month: "short",
                                })}
                              </small>
                              <strong>{m.date.slice(-2)}</strong>
                            </div>
                            <div>
                              <strong>{m.title}</strong>
                              <small>
                                {(m.time || m.startTime)?.slice(0, 5)} –{" "}
                                {m.endTime?.slice(0, 5)} · {m.location}
                              </small>
                            </div>
                            <Icon name="arrow" />
                          </div>
                        ))}
                  {((role !== "FINANCE_STAFF" &&
                    role !== "CANDIDATE" &&
                    upcoming.length === 0) ||
                    (role === "CANDIDATE" && slots.length === 0)) && (
                    <Empty
                      title="A little space for something new"
                      detail="Your next activity will appear here."
                    />
                  )}
                </section>
                <section className="panel note-panel">
                  <span className="eyebrow">GOOD TO KNOW</span>
                  <h2>
                    One club.
                    <br />
                    Many possibilities.
                  </h2>
                  <p>
                    A room preference is not a reservation. Submit a request and
                    wait for approval before making plans around a room.
                  </p>
                  <div className="note-rule" />
                  <p>
                    Schedules change. Cancelling a meeting releases its room,
                    and changing its schedule means requesting approval again.
                  </p>
                  <span className="mini-brand">w.</span>
                </section>
              </div>
            </>
          )}
          {view === "meetings" && (
            <>
              <div className="content-toolbar">
                <div className="pill-tabs">
                  <button
                    className={!date ? "selected" : ""}
                    onClick={() => setDate("")}
                  >
                    All dates
                  </button>
                  <label>
                    Choose a day{" "}
                    <input
                      type="date"
                      value={date}
                      onChange={(e) => setDate(e.target.value)}
                    />
                  </label>
                </div>
                {isHead && (
                  <button
                    className="button primary"
                    onClick={() => {
                      setEditing(null);
                      setForm(!form);
                    }}
                  >
                    <Icon name="plus" />
                    New meeting
                  </button>
                )}
              </div>
              {(form || editing) && meetingForm}
              <div className="schedule-layout">
                <section className="panel">
                  <SectionTitle
                    eyebrow="YOUR CLUB’S SCHEDULE"
                    title={
                      date
                        ? new Date(date + "T12:00:00").toLocaleDateString(
                            "en-US",
                            { month: "long", day: "numeric" },
                          )
                        : "All meetings"
                    }
                  />
                  {data.meetings
                    .filter((m) => !date || m.date === date)
                    .map((m) => (
                      <article className="meeting-card" key={m.id}>
                        <div className="meeting-top">
                          <span className="eyebrow">
                            {m.date} · {m.time?.slice(0, 5)}–
                            {m.endTime?.slice(0, 5)}
                          </span>
                          <Status value={m.status || "ACTIVE"} />
                        </div>
                        <h3>{m.title}</h3>
                        <p className="muted">
                          Preferred location: {m.location}
                        </p>
                        {isHead && m.status !== "CANCELLED" && (
                          <div className="card-actions">
                            <button
                              className="button small secondary"
                              onClick={() => {
                                setForm(false);
                                setEditing(m);
                                window.scrollTo({ top: 0, behavior: "smooth" });
                              }}
                            >
                              Edit meeting
                            </button>
                            <button
                              className="text-button danger"
                              disabled={busy}
                              onClick={() => {
                                if (
                                  confirm(
                                    "Cancel this meeting and release its room?",
                                  )
                                )
                                  act(
                                    `/meetings/${m.id}/cancel`,
                                    "POST",
                                    null,
                                    "Meeting cancelled. Its room reservation has been released.",
                                  );
                              }}
                            >
                              Cancel meeting
                            </button>
                          </div>
                        )}
                      </article>
                    ))}
                  {!data.meetings.some((m) => !date || m.date === date) && (
                    <Empty
                      title="Nothing on the calendar yet"
                      detail="New club meetings will appear here."
                    />
                  )}
                </section>
                <aside className="panel calendar-panel">
                  <Calendar selected={date} onSelect={setDate} />
                  <p className="small muted">
                    Select a day to focus your schedule. Cancelled meetings stay
                    visible as history.
                  </p>
                </aside>
              </div>
            </>
          )}
          {view === "rooms" && (
            <>
              <SectionTitle
                eyebrow="SPACE TO GET TOGETHER"
                title="Room requests"
              />
              {isHead && (
                <form
                  className="editor inline-editor"
                  onSubmit={(e) =>
                    submit(
                      e,
                      "/room-requests",
                      "POST",
                      "Room request sent for approval.",
                      (v) => ({
                        meetingId: Number(v.meetingId),
                        roomId: Number(v.roomId),
                      }),
                    )
                  }
                >
                  <label className="field">
                    Meeting
                    <select name="meetingId" required>
                      <option value="">Select an active meeting</option>
                      {activeMeetings.map((m) => (
                        <option key={m.id} value={m.id}>
                          {m.title} · {m.date}
                        </option>
                      ))}
                    </select>
                  </label>
                  <label className="field">
                    Room
                    <select name="roomId" required>
                      <option value="">Choose a room</option>
                      {data.rooms.map((r) => (
                        <option key={r.id} value={r.id}>
                          {r.name}
                        </option>
                      ))}
                    </select>
                  </label>
                  <button className="button primary" disabled={busy}>
                    Request room
                    <Icon name="arrow" />
                  </button>
                </form>
              )}
              <section className="panel table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Meeting / club</th>
                      <th>Room</th>
                      <th>Date & time</th>
                      <th>Status</th>
                      {role === "ROOM_COORDINATOR" && <th>Decision</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {data.requests.map((r) => (
                      <tr key={r.id}>
                        <td>
                          <strong>{r.meetingTitle}</strong>
                          <small>
                            {r.clubCode} · Request #{r.id}
                          </small>
                        </td>
                        <td>
                          <span className="room-tag">{r.roomName}</span>
                        </td>
                        <td>
                          {r.date}
                          <small>
                            {r.startTime?.slice(0, 5)} –{" "}
                            {r.endTime?.slice(0, 5)}
                          </small>
                        </td>
                        <td>
                          <Status value={r.status} />
                        </td>
                        {role === "ROOM_COORDINATOR" && (
                          <td>
                            {r.status === "PENDING" ? (
                              <div className="card-actions">
                                <button
                                  disabled={busy}
                                  className="button small primary"
                                  onClick={() =>
                                    act(
                                      `/room-requests/${r.id}/approve`,
                                      "POST",
                                      null,
                                      "Room request approved.",
                                    )
                                  }
                                >
                                  Approve
                                </button>
                                <button
                                  disabled={busy}
                                  className="text-button danger"
                                  onClick={() =>
                                    act(
                                      `/room-requests/${r.id}/reject`,
                                      "POST",
                                      null,
                                      "Room request rejected.",
                                    )
                                  }
                                >
                                  Reject
                                </button>
                              </div>
                            ) : (
                              <span className="muted small">
                                Decision recorded
                              </span>
                            )}
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
                {!data.requests.length && (
                  <Empty
                    title="No room requests yet"
                    detail={
                      isHead
                        ? "Choose a meeting and a room to get started."
                        : "New requests will appear here."
                    }
                  />
                )}
              </section>
              <p className="small muted">
                Only approved requests reserve a room. Adjacent time slots are
                allowed; overlapping approvals are blocked.
              </p>
            </>
          )}
          {view === "announcements" && (
            <>
              <SectionTitle
                eyebrow="THE CLUB NOTICEBOARD"
                title="Announcements"
              >
                {isHead && (
                  <button
                    className="button primary"
                    onClick={() => setForm(!form)}
                  >
                    <Icon name="plus" />
                    Write announcement
                  </button>
                )}
              </SectionTitle>
              {form && (
                <form
                  className="editor"
                  onSubmit={(e) =>
                    submit(
                      e,
                      "/announcements",
                      "POST",
                      "Announcement published to your club.",
                    )
                  }
                >
                  <Field label="Title" name="title" />
                  <label className="field">
                    Message
                    <textarea name="body" required rows={5} maxLength={4000} />
                  </label>
                  <button className="button primary" disabled={busy}>
                    Publish announcement
                  </button>
                </form>
              )}
              <div className="announcement-grid">
                {data.announcements.map((a, i) => (
                  <article
                    className={`panel announcement-card ${i === 0 ? "featured" : ""}`}
                    key={a.id}
                  >
                    <span className="eyebrow">
                      {a.clubCode} ·{" "}
                      {new Date(a.createdAt).toLocaleDateString("en-US", {
                        month: "short",
                        day: "numeric",
                      })}
                    </span>
                    <h2>{a.title}</h2>
                    <p className="pre-wrap">{a.body}</p>
                    <div className="announcement-author">
                      <span className="avatar small-avatar">{a.author[0]}</span>
                      <span>{a.author}</span>
                    </div>
                  </article>
                ))}
              </div>
              {!data.announcements.length && (
                <section className="panel">
                  <Empty
                    title="Your noticeboard is ready"
                    detail="Club announcements will appear here."
                  />
                </section>
              )}
            </>
          )}
          {view === "interviews" && (
            <>
              <SectionTitle
                eyebrow="MEET YOUR NEXT COMMUNITY"
                title={
                  isHead ? "Recruitment interviews" : "Find an interview slot"
                }
              >
                {isHead && (
                  <button
                    className="button primary"
                    onClick={() => setForm(!form)}
                  >
                    <Icon name="plus" />
                    Create slot
                  </button>
                )}
              </SectionTitle>
              {form && (
                <form
                  className="editor"
                  onSubmit={(e) =>
                    submit(e, "/interviews", "POST", "Interview slot created.")
                  }
                >
                  <div className="form-grid">
                    <Field label="Session title" name="title" />
                    <Field label="Date" type="date" name="date" min={today()} />
                    <Field label="Start time" type="time" name="startTime" />
                    <Field label="End time" type="time" name="endTime" />
                    <Field label="Location" name="location" />
                  </div>
                  <button className="button primary" disabled={busy}>
                    Create interview slot
                  </button>
                </form>
              )}
              <div className="slot-grid">
                {data.interviews.map((s) => (
                  <article className="panel slot-card" key={s.id}>
                    <div className="meeting-top">
                      <span className="eyebrow">
                        {data.clubs.find((c) => c.code === s.clubCode)?.name ||
                          s.clubCode}
                      </span>
                      <Status
                        value={
                          s.cancelled
                            ? "CANCELLED"
                            : s.mine
                              ? "YOUR RESERVATION"
                              : s.available
                                ? "AVAILABLE"
                                : "UNAVAILABLE"
                        }
                      />
                    </div>
                    <h3>{s.title}</h3>
                    <p>{s.date}</p>
                    <div className="slot-time">
                      {s.startTime?.slice(0, 5)} <span>→</span>{" "}
                      {s.endTime?.slice(0, 5)}
                    </div>
                    <p className="muted">{s.location}</p>
                    {s.candidateEmail && (
                      <p className="small">Reserved by {s.candidateEmail}</p>
                    )}
                    <div className="card-actions">
                      {role === "CANDIDATE" && s.available && (
                        <button
                          className="button primary"
                          disabled={busy}
                          onClick={() =>
                            act(
                              `/interviews/${s.id}/reserve`,
                              "POST",
                              null,
                              "Interview reserved. We look forward to meeting you.",
                            )
                          }
                        >
                          Reserve this slot
                          <Icon name="arrow" />
                        </button>
                      )}
                      {role === "CANDIDATE" && s.mine && (
                        <button
                          className="button secondary"
                          disabled={busy}
                          onClick={() =>
                            act(
                              `/interviews/${s.id}/release`,
                              "POST",
                              null,
                              "Reservation cancelled. The slot is available again.",
                            )
                          }
                        >
                          Cancel reservation
                        </button>
                      )}
                      {isHead && !s.cancelled && (
                        <button
                          className="text-button danger"
                          disabled={busy}
                          onClick={() => {
                            if (confirm("Cancel this interview slot?"))
                              act(
                                `/interviews/${s.id}/cancel`,
                                "POST",
                                null,
                                "Interview slot cancelled.",
                              );
                          }}
                        >
                          Cancel slot
                        </button>
                      )}
                    </div>
                  </article>
                ))}
              </div>
              {!data.interviews.length && (
                <section className="panel">
                  <Empty
                    title="Good conversations start here"
                    detail={
                      isHead
                        ? "Create your first recruitment interview slot."
                        : "No interview slots have been published yet. Check back soon."
                    }
                  />
                </section>
              )}
            </>
          )}
          {view === "budget" && (
            <>
              {isFinance && (
                <div className="content-toolbar">
                  <label className="field compact">
                    Club
                    <select
                      value={club}
                      onChange={(e) => setClub(e.target.value)}
                    >
                      {data.clubs.map((c) => (
                        <option key={c.code} value={c.code}>
                          {c.name}
                        </option>
                      ))}
                    </select>
                  </label>
                  <span className="muted small">
                    All amounts in Kazakhstani tenge (KZT)
                  </span>
                </div>
              )}
              <div className="stat-grid">
                <div className="stat-card">
                  <span>
                    Allocated budget
                    <Icon name="budget" />
                  </span>
                  <strong>
                    {money(data.budget?.allocated)} <small>₸</small>
                  </strong>
                  <small>Assigned by finance staff</small>
                </div>
                <div className="stat-card">
                  <span>
                    Recorded expenses
                    <Icon name="budget" />
                  </span>
                  <strong>
                    {money(data.budget?.spent)} <small>₸</small>
                  </strong>
                  <small>Total of recorded expenses</small>
                </div>
                <div
                  className={`stat-card balance ${Number(data.budget?.remaining) < 0 ? "over-budget" : ""}`}
                >
                  <span>
                    Remaining balance
                    <Icon name="budget" />
                  </span>
                  <strong>
                    {money(data.budget?.remaining)} <small>₸</small>
                  </strong>
                  <small>
                    {Number(data.budget?.remaining) < 0
                      ? "Expenses exceed the allocated budget"
                      : "Allocated budget minus expenses"}
                  </small>
                </div>
              </div>
              {isFinance ? (
                <form
                  className="editor inline-editor"
                  onSubmit={(e) =>
                    submit(
                      e,
                      `/budgets/${club}`,
                      "PUT",
                      "Budget allocation updated.",
                    )
                  }
                >
                  <Field
                    label="Total budget allocation (KZT)"
                    name="amount"
                    type="number"
                    min="0"
                    step="0.01"
                  />
                  <button className="button primary" disabled={busy}>
                    Set allocation
                  </button>
                  <p className="small muted">
                    This replaces the total allocation. It does not add to it.
                  </p>
                </form>
              ) : (
                <>
                  <SectionTitle
                    eyebrow="KEEP A CLEAR RECORD"
                    title="Expense history"
                  >
                    <button
                      className="button primary"
                      onClick={() => setForm(!form)}
                    >
                      <Icon name="plus" />
                      Record expense
                    </button>
                  </SectionTitle>
                  {form && (
                    <form
                      className="editor"
                      onSubmit={(e) =>
                        submit(
                          e,
                          `/budgets/${user.clubCode}/expenses`,
                          "POST",
                          "Expense recorded.",
                        )
                      }
                    >
                      <div className="form-grid">
                        <Field
                          label="Amount (KZT)"
                          name="amount"
                          type="number"
                          min="0.01"
                          step="0.01"
                        />
                        <Field
                          label="Expense date"
                          name="date"
                          type="date"
                          defaultValue={today()}
                        />
                        <Field label="Description" name="description" />
                        <Field
                          label="Receipt reference"
                          name="receiptReference"
                          placeholder="e.g. RECEIPT-042 (text only)"
                        />
                      </div>
                      <button className="button primary" disabled={busy}>
                        Save expense
                      </button>
                    </form>
                  )}
                </>
              )}
              <section className="panel table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Description</th>
                      <th>Date</th>
                      <th>Receipt reference</th>
                      <th className="number">Amount · KZT</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.budget?.expenses.map((e) => (
                      <tr key={e.id}>
                        <td>
                          <strong>{e.description}</strong>
                        </td>
                        <td>{e.expenseDate}</td>
                        <td>
                          <code>{e.receiptReference}</code>
                        </td>
                        <td className="number">
                          <strong>{money(e.amount)} ₸</strong>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {!data.budget?.expenses.length && (
                  <Empty
                    title="A clean start"
                    detail="Recorded club expenses will appear here."
                  />
                )}
              </section>
              <p className="small muted">
                Financial record keeping only. This platform does not transfer
                money or process payments.
              </p>
            </>
          )}
          {view === "clubs" && (
            <>
              <SectionTitle
                eyebrow="YOUR CAMPUS COMMUNITY"
                title="A place to belong"
              />
              <div className="club-grid">
                {data.clubs.map((c, i) => (
                  <article className="panel club-card" key={c.code}>
                    <div className={`club-cover cover-${i % 3}`}>
                      <span>{c.code.slice(0, 1)}</span>
                      <Icon name="clubs" size={46} />
                    </div>
                    <div className="club-content">
                      <span className="eyebrow">SDU UNIVERSITY · {c.code}</span>
                      <h2>{c.name}</h2>
                      <p className="muted">{c.description}</p>
                      {user.clubCode === c.code ? (
                        <span className="membership">✓ Your club</span>
                      ) : role === "CANDIDATE" ? (
                        <button
                          className="text-button"
                          onClick={() => navigate("interviews")}
                        >
                          Explore interviews →
                        </button>
                      ) : (
                        <span className="small muted">Campus club</span>
                      )}
                    </div>
                  </article>
                ))}
              </div>
            </>
          )}
          <footer className="page-footer">
            <span>Winx · Student Club Management</span>
            <span>Built for campus life. Made to bring people together.</span>
          </footer>
        </div>
      </main>
    </div>
  );
}
export default App;

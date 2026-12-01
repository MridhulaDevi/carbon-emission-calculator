import { useState, useEffect, useCallback } from "react";

import {
  Headphones,
  Ticket,
  Clock,
  RefreshCw,
  CheckCircle2,
  AlertCircle,
  Search,
  Paperclip,
  MessageSquare,
  ShieldCheck,
  Mail,
  Save,
  X,
  UserRound,
  Inbox,
  CalendarDays,
  ChevronDown
} from "lucide-react";

import "./Support.css";
import "./AdminSupport.css";

const API = "/api/admin/support";

const statuses = {
  OPEN: "Open",
  IN_PROGRESS: "In Progress",
  RESOLVED: "Resolved",
  REJECTED: "Rejected"
};

const categories = {
  TECHNICAL: "Technical issue",
  ACCOUNT: "Login / Account issue",
  EMISSION: "Incorrect emission calculation",
  FEATURE_REQUEST: "Feature request",
  OTHER: "Other"
};

const formatDate = (date) =>
  date ? new Date(date).toLocaleString() : "—";

async function readResponse(response) {
  const text = await response.text();

  let data;

  try {
    data = JSON.parse(text);
  } catch {
    data = text;
  }

  if (!response.ok) {
    throw new Error(
      data?.message ||
      (typeof data === "string" && !data.startsWith("<")
        ? data
        : `Request failed (${response.status})`)
    );
  }

  return data;
}

function AdminSupport({ token }) {

  const authToken = token || localStorage.getItem("token");

  const [tickets, setTickets] = useState([]);
  const [loading, setLoading] = useState(true);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [priorityFilter, setPriorityFilter] = useState("ALL");
  const [dateFilter, setDateFilter] = useState("");
  const [sort, setSort] = useState("NEWEST");

  const [expanded, setExpanded] = useState(null);
  const [drafts, setDrafts] = useState({});
  const [saving, setSaving] = useState(null);

  const [imageUrl, setImageUrl] = useState("");
  const [openingImage, setOpeningImage] = useState(null);

  const [lastRefresh, setLastRefresh] = useState(null);

  const loadTickets = useCallback(async () => {

    try {
      const response = await fetch(API, {
        headers: {
          Authorization: `Bearer ${authToken}`
        },
        cache: "no-store"
      });

      const data = await readResponse(response);

      if (!Array.isArray(data)) {
        throw new Error("Invalid support ticket response.");
      }

      setTickets(data);
      setLastRefresh(new Date());

    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }

  }, [authToken]);

  useEffect(() => {

    loadTickets();

    const interval = setInterval(loadTickets, 15000);

    window.addEventListener("focus", loadTickets);

    return () => {
      clearInterval(interval);
      window.removeEventListener("focus", loadTickets);
    };

  }, [loadTickets]);

  useEffect(() => {
    return () => {
      if (imageUrl) URL.revokeObjectURL(imageUrl);
    };
  }, [imageUrl]);

  useEffect(() => {
    const close = (event) => {
      if (event.key === "Escape") setImageUrl("");
    };

    window.addEventListener("keydown", close);

    return () => window.removeEventListener("keydown", close);
  }, []);

  const getDraft = (ticket) =>
    drafts[ticket.id] || {
      status: ticket.status,
      adminResponse: ticket.adminResponse || ""
    };

  const updateDraft = (ticket, field, value) => {

    setDrafts((old) => ({
      ...old,

      [ticket.id]: {
        ...(old[ticket.id] || {
          status: ticket.status,
          adminResponse: ticket.adminResponse || ""
        }),

        [field]: value
      }
    }));

  };

  const saveTicket = async (ticket) => {

    if (saving !== null) return;

    const draft = getDraft(ticket);

    setError("");
    setSuccess("");

    if (
      draft.status === "RESOLVED" &&
      !draft.adminResponse.trim()
    ) {
      setError("Enter a resolution message before resolving the ticket.");
      return;
    }

    setSaving(ticket.id);

    try {

      const response = await fetch(`${API}/${ticket.id}`, {

        method: "PUT",

        headers: {
          Authorization: `Bearer ${authToken}`,
          "Content-Type": "application/json"
        },

        body: JSON.stringify({
          status: draft.status,
          adminResponse: draft.adminResponse.trim()
        })

      });

      const updated = await readResponse(response);

      setTickets((old) =>
        old.map((item) =>
          item.id === updated.id ? updated : item
        )
      );

      setDrafts((old) => {
        const next = { ...old };
        delete next[ticket.id];
        return next;
      });

      if (
        updated.status === "RESOLVED" &&
        ticket.status !== "RESOLVED"
      ) {
        setSuccess(
          `${updated.ticketNumber} resolved successfully. A resolution email has been requested.`
        );
      } else {
        setSuccess(
          `${updated.ticketNumber} updated successfully.`
        );
      }

      await loadTickets();

    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(null);
    }

  };

  const viewAttachment = async (id) => {

    setOpeningImage(id);
    setError("");

    try {

      const response = await fetch(
        `${API}/${id}/attachment`,
        {
          headers: {
            Authorization: `Bearer ${authToken}`
          },
          cache: "no-store"
        }
      );

      if (!response.ok) {
        throw new Error("Unable to retrieve screenshot.");
      }

      const blob = await response.blob();

      setImageUrl(URL.createObjectURL(blob));

    } catch (err) {
      setError(err.message);
    } finally {
      setOpeningImage(null);
    }

  };

  const open = tickets.filter(
    (ticket) => ticket.status === "OPEN"
  ).length;

  const progress = tickets.filter(
    (ticket) => ticket.status === "IN_PROGRESS"
  ).length;

  const resolved = tickets.filter(
    (ticket) => ticket.status === "RESOLVED"
  ).length;

  const critical = tickets.filter(
    (ticket) =>
      ticket.priority === "CRITICAL" &&
      ["OPEN", "IN_PROGRESS"].includes(ticket.status)
  ).length;

  const resolutionRate = tickets.length
    ? Math.round((resolved / tickets.length) * 100)
    : 0;

  const priorities = {
    CRITICAL: 4,
    HIGH: 3,
    MEDIUM: 2,
    LOW: 1
  };

  const filteredTickets = tickets
    .filter((ticket) => {

      const query = search.trim().toLowerCase();

      const matchesSearch = [
        ticket.title,
        ticket.message,
        ticket.userName,
        ticket.userEmail,
        ticket.ticketNumber
      ].some((value) =>
        String(value || "").toLowerCase().includes(query)
      );

      const matchesStatus =
        statusFilter === "ALL" ||
        ticket.status === statusFilter;

      const matchesPriority =
        priorityFilter === "ALL" ||
        ticket.priority === priorityFilter;

      const matchesDate =
        !dateFilter ||
        String(ticket.createdAt || "").slice(0, 10) === dateFilter;

      return (
        matchesSearch &&
        matchesStatus &&
        matchesPriority &&
        matchesDate
      );

    })
    .sort((a, b) => {

      if (sort === "PRIORITY") {
        return (
          (priorities[b.priority] || 0) -
          (priorities[a.priority] || 0) ||
          new Date(b.createdAt) - new Date(a.createdAt)
        );
      }

      if (sort === "OLDEST") {
        return new Date(a.createdAt) - new Date(b.createdAt);
      }

      return new Date(b.createdAt) - new Date(a.createdAt);

    });

  const stats = [
    {
      label: "Total requests",
      value: tickets.length,
      icon: Ticket,
      color: "green"
    },
    {
      label: "New tickets",
      value: open,
      icon: Inbox,
      color: "amber"
    },
    {
      label: "In progress",
      value: progress,
      icon: Clock,
      color: "purple"
    },
    {
      label: "Resolved",
      value: resolved,
      icon: CheckCircle2,
      color: "mint"
    }
  ];

  const resetFilters = () => {
    setSearch("");
    setStatusFilter("ALL");
    setPriorityFilter("ALL");
    setDateFilter("");
    setSort("NEWEST");
  };

  return (

    <div className="cd-support-page cd-admin-support">

      <header className="cd-support-hero">

        <div className="cd-support-hero-content">

          <span className="cd-support-eyebrow">
            <ShieldCheck size={16} />
            ADMINISTRATION / SUPPORT
          </span>

          <h1>Support Management</h1>

          <p>
            Manage user concerns, prioritize critical issues
            and deliver a better CarbonDown experience.
          </p>

          <div className="cd-support-hero-tags">

            <span>
              <i className="cd-admin-live-dot" />
              Auto-refresh every 15 seconds
            </span>

            <span>
              <Mail size={15} />
              Automated email notifications
            </span>

          </div>

        </div>

        <div className="cd-support-hero-art">
          <div className="cd-support-orbit orbit-one" />
          <div className="cd-support-orbit orbit-two" />
          <Headphones size={70} strokeWidth={1.3} />
        </div>

      </header>

      <div className="cd-support-stats">

        {stats.map(({ label, value, icon: Icon, color }) => (

          <button
            type="button"
            key={label}
            className={`cd-support-stat ${color}`}
            onClick={() => {

              const mapping = {
                "Total requests": "ALL",
                "New tickets": "OPEN",
                "In progress": "IN_PROGRESS",
                "Resolved": "RESOLVED"
              };

              setStatusFilter(mapping[label]);

            }}
          >

            <div className="cd-support-stat-icon">
              <Icon size={22} />
            </div>

            <div>
              <span>{label}</span>
              <h2>{loading ? "—" : value}</h2>
            </div>

          </button>

        ))}

      </div>

      <div className="cd-admin-support-overview">

        <div className="cd-admin-resolution-card">

          <div>
            <span>Overall resolution rate</span>
            <h2>{resolutionRate}%</h2>
            <small>
              {resolved} of {tickets.length} tickets resolved
            </small>
          </div>

          <div
            className="cd-admin-resolution-ring"
            style={{
              background: `conic-gradient(
                #388c65 ${resolutionRate}%,
                #e4eee7 ${resolutionRate}% 100%
              )`
            }}
          >
            <div>
              <CheckCircle2 size={27} />
            </div>
          </div>

        </div>

        <div className="cd-admin-critical-card">

          <div className="cd-admin-critical-icon">
            <AlertCircle size={25} />
          </div>

          <div>
            <span>Unresolved critical issues</span>
            <h2>{critical}</h2>

            <button
              type="button"
              onClick={() => {
                resetFilters();
                setPriorityFilter("CRITICAL");
                setSort("PRIORITY");
              }}
            >
              Review critical tickets →
            </button>
          </div>

        </div>

      </div>

      {success && (

        <div className="cd-support-alert success" role="status">

          <CheckCircle2 size={19} />
          <span>{success}</span>

          <button
            type="button"
            aria-label="Dismiss message"
            onClick={() => setSuccess("")}
          >
            <X size={17} />
          </button>

        </div>

      )}

      {error && (

        <div className="cd-support-alert error" role="alert">

          <AlertCircle size={19} />
          <span>{error}</span>

          <button
            type="button"
            aria-label="Dismiss error"
            onClick={() => setError("")}
          >
            <X size={17} />
          </button>

        </div>

      )}

      <section className="cd-support-card">

        <div className="cd-support-history-header">

          <div>
            <h2>Incoming support requests</h2>

            <p>
              {filteredTickets.length} tickets found
              {lastRefresh &&
                ` · Updated ${lastRefresh.toLocaleTimeString()}`}
            </p>
          </div>

          <button
            type="button"
            className="cd-support-secondary"
            onClick={() => {
              setError("");
              loadTickets();
            }}
          >
            <RefreshCw size={16} />
            Refresh
          </button>

        </div>

        <div className="cd-admin-support-filters">

          <div className="cd-support-search">
            <Search size={18} />

            <input
              placeholder="Search user, email, issue or ticket ID..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>

          <select
            aria-label="Filter by status"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
          >
            <option value="ALL">All statuses</option>

            {Object.entries(statuses).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by priority"
            value={priorityFilter}
            onChange={(e) => setPriorityFilter(e.target.value)}
          >
            <option value="ALL">All priorities</option>
            <option value="CRITICAL">Critical</option>
            <option value="HIGH">High</option>
            <option value="MEDIUM">Medium</option>
            <option value="LOW">Low</option>
          </select>

          <input
            type="date"
            aria-label="Filter by submission date"
            value={dateFilter}
            onChange={(e) => setDateFilter(e.target.value)}
          />

          <select
            aria-label="Sort tickets"
            value={sort}
            onChange={(e) => setSort(e.target.value)}
          >
            <option value="NEWEST">Newest first</option>
            <option value="OLDEST">Oldest first</option>
            <option value="PRIORITY">Highest priority</option>
          </select>

          <button
            type="button"
            className="cd-support-secondary"
            onClick={resetFilters}
          >
            Reset filters
          </button>

        </div>

        {loading ? (

          <div className="cd-support-empty">
            <RefreshCw size={30} className="cd-support-spin" />
            <p>Loading support requests...</p>
          </div>

        ) : filteredTickets.length === 0 ? (

          <div className="cd-support-empty">
            <Inbox size={45} strokeWidth={1.3} />
            <h3>No matching tickets</h3>
            <p>New support requests will appear here.</p>
          </div>

        ) : (

          <div className="cd-support-ticket-list">

            {filteredTickets.map((ticket) => {

              const draft = getDraft(ticket);

              return (

                <article
                  key={ticket.id}
                  className={`cd-support-ticket cd-admin-ticket ${
                    ticket.priority === "CRITICAL" &&
                    ticket.status !== "RESOLVED" &&
                    ticket.status !== "REJECTED"
                      ? "critical-ticket"
                      : ""
                  }`}
                >

                  <button
                    type="button"
                    className="cd-support-ticket-summary"
                    aria-expanded={expanded === ticket.id}
                    onClick={() =>
                      setExpanded(
                        expanded === ticket.id
                          ? null
                          : ticket.id
                      )
                    }
                  >

                    <div className="cd-admin-user-avatar">
                      {(ticket.userName || "U")
                        .charAt(0)
                        .toUpperCase()}
                    </div>

                    <div className="cd-support-ticket-info">

                      <small>
                        #{ticket.ticketNumber || ticket.id}
                      </small>

                      <h3>{ticket.title}</h3>

                      <p>
                        {ticket.userName || "User"} ·{" "}
                        {formatDate(ticket.createdAt)}
                      </p>

                    </div>

                    {ticket.status === "OPEN" && (
                      <span className="cd-admin-new-label">
                        <i />
                        NEW
                      </span>
                    )}

                    <div className="cd-support-ticket-labels">

                      <span
                        className={`cd-status ${ticket.status.toLowerCase()}`}
                      >
                        {statuses[ticket.status]}
                      </span>

                      <span
                        className={`cd-priority ${ticket.priority.toLowerCase()}`}
                      >
                        {ticket.priority}
                      </span>

                    </div>

                    <ChevronDown
                      size={19}
                      className={
                        expanded === ticket.id ? "rotated" : ""
                      }
                    />

                  </button>

                  {expanded === ticket.id && (

                    <div className="cd-support-ticket-details">

                      <div className="cd-admin-ticket-detail-grid">

                        <div className="cd-admin-ticket-user">

                          <span>
                            <UserRound size={15} />
                            Submitted by
                          </span>

                          <strong>
                            {ticket.userName || "User"}
                          </strong>

                          <small>
                            {ticket.userEmail}
                          </small>

                        </div>

                        <div className="cd-admin-ticket-user">

                          <span>
                            <CalendarDays size={15} />
                            Submitted on
                          </span>

                          <strong>
                            {formatDate(ticket.createdAt)}
                          </strong>

                          <small>
                            {categories[ticket.category] ||
                              ticket.category}
                          </small>

                        </div>

                      </div>

                      <h4>Reported issue</h4>

                      <p className="cd-support-message" data-no-translate>
                        {ticket.message}
                      </p>

                      {ticket.hasAttachment && (

                        <button
                          type="button"
                          className="cd-support-secondary"
                          disabled={openingImage === ticket.id}
                          onClick={() =>
                            viewAttachment(ticket.id)
                          }
                        >
                          <Paperclip size={17} />

                          {openingImage === ticket.id
                            ? "Opening..."
                            : "View user's screenshot"}
                        </button>

                      )}

                      <div className="cd-admin-update-panel">

                        <h3>
                          <MessageSquare size={19} />
                          Manage ticket
                        </h3>

                        <div className="cd-support-form">

                          <label>

                            Update status

                            <select
                              value={draft.status}
                              disabled={saving === ticket.id}
                              onChange={(e) =>
                                updateDraft(
                                  ticket,
                                  "status",
                                  e.target.value
                                )
                              }
                            >

                              {Object.entries(statuses).map(
                                ([value, label]) => (

                                  <option
                                    key={value}
                                    value={value}
                                  >
                                    {label}
                                  </option>

                                )
                              )}

                            </select>

                          </label>

                          <label>

                            Admin response / Resolution

                            <textarea
                              rows={5}
                              maxLength={5000}
                              disabled={saving === ticket.id}
                              value={draft.adminResponse}
                              placeholder="Explain the progress or provide a detailed resolution..."
                              onChange={(e) =>
                                updateDraft(
                                  ticket,
                                  "adminResponse",
                                  e.target.value
                                )
                              }
                            />

                            <small className="cd-support-character-count">
                              {draft.adminResponse.length}/5000
                            </small>

                          </label>

                          {draft.status === "RESOLVED" &&
                            ticket.status !== "RESOLVED" && (

                              <div className="cd-admin-email-notice">
                                <Mail size={19} />

                                <span>
                                  Saving as Resolved will trigger
                                  a resolution email to{" "}
                                  <strong>
                                    {ticket.userEmail}
                                  </strong>.
                                </span>
                              </div>

                            )}

                          <div className="cd-admin-update-actions">

                            <button
                              type="button"
                              className="cd-support-secondary"
                              disabled={saving === ticket.id}
                              onClick={() => {

                                setDrafts((old) => {
                                  const next = { ...old };
                                  delete next[ticket.id];
                                  return next;
                                });

                              }}
                            >
                              Discard changes
                            </button>

                            <button
                              type="button"
                              className="cd-support-primary"
                              disabled={
                                saving !== null ||
                                (
                                  draft.status === ticket.status &&
                                  draft.adminResponse ===
                                    (ticket.adminResponse || "")
                                )
                              }
                              onClick={() => saveTicket(ticket)}
                            >

                              {saving === ticket.id ? (
                                <RefreshCw
                                  size={17}
                                  className="cd-support-spin"
                                />
                              ) : (
                                <Save size={17} />
                              )}

                              {saving === ticket.id
                                ? "Saving..."
                                : "Save Ticket Update"}

                            </button>

                          </div>

                        </div>

                      </div>

                      <small className="cd-support-updated">
                        Last updated: {formatDate(ticket.updatedAt)}
                      </small>

                      {ticket.resolvedAt && (
                        <small className="cd-support-updated">
                          Resolved: {formatDate(ticket.resolvedAt)}
                        </small>
                      )}

                    </div>

                  )}

                </article>

              );

            })}

          </div>

        )}

      </section>

      {imageUrl && (

        <div
          className="cd-support-modal"
          role="dialog"
          aria-modal="true"
          aria-label="User screenshot"
          onClick={() => setImageUrl("")}
        >

          <div
            className="cd-support-modal-content"
            onClick={(e) => e.stopPropagation()}
          >

            <button
              type="button"
              aria-label="Close screenshot"
              onClick={() => setImageUrl("")}
            >
              <X size={24} />
            </button>

            <img
              src={imageUrl}
              alt="Screenshot submitted by user"
            />

          </div>

        </div>

      )}

    </div>

  );
}

export default AdminSupport;
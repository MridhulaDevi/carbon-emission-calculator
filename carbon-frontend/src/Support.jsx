import { useState, useEffect, useCallback, useRef } from "react";
import {
  Headphones,
  Send,
  UploadCloud,
  X,
  Clock,
  CheckCircle2,
  AlertCircle,
  Ticket,
  History,
  RefreshCw,
  Search,
  Paperclip,
  Mail,
  ShieldCheck,
  ChevronDown,
  MessageSquare,
  Plus
} from "lucide-react";

import "./Support.css";

const API = "/api/support";

const initialForm = {
  title: "",
  message: "",
  category: "TECHNICAL",
  priority: "MEDIUM"
};

const categories = {
  TECHNICAL: "Technical issue",
  ACCOUNT: "Login / Account issue",
  EMISSION: "Incorrect emission calculation",
  FEATURE_REQUEST: "Feature request",
  OTHER: "Other"
};

const statuses = {
  OPEN: "Open",
  IN_PROGRESS: "In Progress",
  RESOLVED: "Resolved",
  REJECTED: "Rejected"
};

const formatDate = (date) =>
  date
    ? new Date(date).toLocaleString()
    : "—";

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

function Support({ token }) {
  const authToken = token || localStorage.getItem("token");

  const [form, setForm] = useState(initialForm);
  const [attachment, setAttachment] = useState(null);
  const [preview, setPreview] = useState("");
  const [tickets, setTickets] = useState([]);
  const [tab, setTab] = useState("create");

  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [historyError, setHistoryError] = useState("");
  const [success, setSuccess] = useState("");

  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [expanded, setExpanded] = useState(null);

  const [imageUrl, setImageUrl] = useState("");
  const [openingImage, setOpeningImage] = useState(null);

  const fileRef = useRef(null);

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
        throw new Error("Invalid ticket response.");
      }

      setTickets(data);
      setHistoryError("");
    } catch (err) {
      setHistoryError(err.message);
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
    if (!attachment) {
      setPreview("");
      return;
    }

    const url = URL.createObjectURL(attachment);

    setPreview(url);

    return () => URL.revokeObjectURL(url);
  }, [attachment]);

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

  const updateForm = (field, value) => {
    setForm((old) => ({
      ...old,
      [field]: value
    }));
  };

  const selectFile = (file) => {
    if (!file) return;

    setError("");

    if (!["image/png", "image/jpeg"].includes(file.type)) {
      setError("Please select a PNG or JPEG screenshot.");
      if (fileRef.current) fileRef.current.value = "";
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      setError("Screenshot must not exceed 5 MB.");
      if (fileRef.current) fileRef.current.value = "";
      return;
    }

    setAttachment(file);
  };

  const removeAttachment = () => {
    setAttachment(null);

    if (fileRef.current) {
      fileRef.current.value = "";
    }
  };

  const submitTicket = async (event) => {
    event.preventDefault();

    if (submitting) return;

    setError("");
    setSuccess("");

    if (!form.title.trim() || !form.message.trim()) {
      setError("Please enter the issue title and description.");
      return;
    }

    setSubmitting(true);

    try {
      const body = new FormData();

      body.append("title", form.title.trim());
      body.append("message", form.message.trim());
      body.append("category", form.category);
      body.append("priority", form.priority);

      if (attachment) {
        body.append("attachment", attachment);
      }

      const response = await fetch(API, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${authToken}`
        },
        body
      });

      const data = await readResponse(response);

      setSuccess(
        `Ticket ${data.ticketNumber || `CD-${data.id}`} submitted successfully. A confirmation email has been requested.`
      );

      setForm(initialForm);
      removeAttachment();

      setTickets((old) => [
        data,
        ...old.filter((ticket) => ticket.id !== data.id)
      ]);

      setSearch("");
      setStatusFilter("ALL");
      setExpanded(data.id);
      setTab("history");

      await loadTickets();

    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const viewAttachment = async (id) => {
    setOpeningImage(id);
    setHistoryError("");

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
        throw new Error("Unable to open screenshot.");
      }

      const blob = await response.blob();

      setImageUrl(URL.createObjectURL(blob));

    } catch (err) {
      setHistoryError(err.message);
    } finally {
      setOpeningImage(null);
    }
  };

  const total = tickets.length;

  const open = tickets.filter(
    (ticket) => ticket.status === "OPEN"
  ).length;

  const progress = tickets.filter(
    (ticket) => ticket.status === "IN_PROGRESS"
  ).length;

  const resolved = tickets.filter(
    (ticket) => ticket.status === "RESOLVED"
  ).length;

  const filteredTickets = tickets.filter((ticket) => {
    const query = search.trim().toLowerCase();

    const matchesSearch = [
      ticket.title,
      ticket.message,
      ticket.ticketNumber,
      ticket.category
    ].some((value) =>
      String(value || "").toLowerCase().includes(query)
    );

    const matchesStatus =
      statusFilter === "ALL" ||
      ticket.status === statusFilter;

    return matchesSearch && matchesStatus;
  });

  const stats = [
    {
      label: "Total tickets",
      value: total,
      icon: Ticket,
      color: "green"
    },
    {
      label: "Awaiting review",
      value: open,
      icon: Clock,
      color: "amber"
    },
    {
      label: "In progress",
      value: progress,
      icon: RefreshCw,
      color: "purple"
    },
    {
      label: "Resolved",
      value: resolved,
      icon: CheckCircle2,
      color: "mint"
    }
  ];

  return (
    <div className="cd-support-page">

      <header className="cd-support-hero">

        <div className="cd-support-hero-content">

          <span className="cd-support-eyebrow">
            <Headphones size={15} />
            CARBONDOWN CARE
          </span>

          <h1>How can we help you?</h1>

          <p>
            Report an issue, share your feedback and track
            your support requests in one place.
          </p>

          <div className="cd-support-hero-tags">
            <span>
              <ShieldCheck size={15} />
              Secure support
            </span>

            <span>
              <Mail size={15} />
              Email notifications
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
          <div
            className={`cd-support-stat ${color}`}
            key={label}
          >
            <div className="cd-support-stat-icon">
              <Icon size={22} />
            </div>

            <div>
              <span>{label}</span>
              <h2>{loading ? "—" : value}</h2>
            </div>
          </div>
        ))}

      </div>

      <div className="cd-support-tabs">

        <button
          type="button"
          className={tab === "create" ? "active" : ""}
          onClick={() => setTab("create")}
        >
          <Plus size={18} />
          Raise a Ticket
        </button>

        <button
          type="button"
          className={tab === "history" ? "active" : ""}
          onClick={() => setTab("history")}
        >
          <History size={18} />
          Ticket History
          <span>{total}</span>
        </button>

      </div>

      {success && (
        <div className="cd-support-alert success" role="status">
          <CheckCircle2 size={20} />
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

      {tab === "create" && (

        <div className="cd-support-form-layout">

          <section className="cd-support-card">

            <div className="cd-support-card-heading">
              <div className="cd-support-heading-icon">
                <MessageSquare size={22} />
              </div>

              <div>
                <h2>Submit a support request</h2>
                <p>Tell us what went wrong.</p>
              </div>
            </div>

            {error && (
              <div className="cd-support-alert error" role="alert">
                <AlertCircle size={19} />
                {error}
              </div>
            )}

            <form
              className="cd-support-form"
              onSubmit={submitTicket}
            >

              <label>
                Issue title <em>*</em>

                <input
                  value={form.title}
                  maxLength={200}
                  placeholder="e.g. Unable to update my activity"
                  onChange={(e) =>
                    updateForm("title", e.target.value)
                  }
                  required
                />
              </label>

              <label>
                Issue category <em>*</em>

                <select
                  value={form.category}
                  onChange={(e) =>
                    updateForm("category", e.target.value)
                  }
                >
                  {Object.entries(categories).map(
                    ([value, label]) => (
                      <option key={value} value={value}>
                        {label}
                      </option>
                    )
                  )}
                </select>
              </label>

              <fieldset className="cd-support-priority-field">

                <legend>Severity / Priority</legend>

                <div className="cd-support-priorities">

                  {["LOW", "MEDIUM", "HIGH", "CRITICAL"].map(
                    (priority) => (
                      <button
                        key={priority}
                        type="button"
                        aria-pressed={form.priority === priority}
                        className={
                          `cd-priority-option ${priority.toLowerCase()} ${
                            form.priority === priority
                              ? "selected"
                              : ""
                          }`
                        }
                        onClick={() =>
                          updateForm("priority", priority)
                        }
                      >
                        <span />
                        {priority}
                      </button>
                    )
                  )}

                </div>

              </fieldset>

              <label>
                Describe your issue <em>*</em>

                <textarea
                  value={form.message}
                  maxLength={5000}
                  rows={6}
                  placeholder="Describe the issue, what you expected to happen and any error messages..."
                  onChange={(e) =>
                    updateForm("message", e.target.value)
                  }
                  required
                />

                <small className="cd-support-character-count">
                  {form.message.length}/5000
                </small>

              </label>

              <div className="cd-support-upload-field">

                <label htmlFor="cd-support-file">
                  Attach screenshot (optional)
                </label>

                <input
                  id="cd-support-file"
                  ref={fileRef}
                  type="file"
                  accept="image/png,image/jpeg"
                  hidden
                  onChange={(e) =>
                    selectFile(e.target.files?.[0])
                  }
                />

                {!attachment ? (

                  <button
                    type="button"
                    className="cd-support-upload"
                    onClick={() => fileRef.current?.click()}
                    onDragOver={(e) => e.preventDefault()}
                    onDrop={(e) => {
                      e.preventDefault();
                      selectFile(e.dataTransfer.files?.[0]);
                    }}
                  >
                    <UploadCloud size={30} />

                    <strong>Click to upload or drag and drop</strong>

                    <span>PNG or JPEG · Maximum 5 MB</span>
                  </button>

                ) : (

                  <div className="cd-support-file-preview">

                    <img src={preview} alt="Screenshot preview" />

                    <div>
                      <strong>{attachment.name}</strong>

                      <small>
                        {(attachment.size / 1024).toFixed(1)} KB
                      </small>
                    </div>

                    <button
                      type="button"
                      aria-label="Remove screenshot"
                      onClick={removeAttachment}
                    >
                      <X size={20} />
                    </button>

                  </div>

                )}

              </div>

              <button
                className="cd-support-primary"
                type="submit"
                disabled={submitting}
              >
                {submitting ? (
                  <RefreshCw
                    size={18}
                    className="cd-support-spin"
                  />
                ) : (
                  <Send size={18} />
                )}

                {submitting
                  ? "Submitting ticket..."
                  : "Submit Support Ticket"}

              </button>

            </form>

          </section>

          <aside className="cd-support-guide">

            <div className="cd-support-card">

              <h3>What happens next?</h3>

              <div className="cd-support-guide-step">
                <span>01</span>
                <div>
                  <strong>Ticket received</strong>
                  <p>
                    Your request is saved and a confirmation
                    email is attempted.
                  </p>
                </div>
              </div>

              <div className="cd-support-guide-step">
                <span>02</span>
                <div>
                  <strong>Under review</strong>
                  <p>
                    Our support team reviews your issue
                    and updates its status.
                  </p>
                </div>
              </div>

              <div className="cd-support-guide-step">
                <span>03</span>
                <div>
                  <strong>Issue resolved</strong>
                  <p>
                    View the resolution in your history.
                    A resolution email will also be attempted.
                  </p>
                </div>
              </div>

            </div>

            <div className="cd-support-privacy">
              <ShieldCheck size={26} />

              <h3>Your privacy matters</h3>

              <p>
                Your tickets are accessible only to you and
                authorized administrators. Avoid uploading
                passwords or sensitive personal information.
              </p>
            </div>

          </aside>

        </div>

      )}

      {tab === "history" && (

        <section className="cd-support-card">

          <div className="cd-support-history-header">

            <div>
              <h2>My support requests</h2>
              <p>Track all your submitted issues.</p>
            </div>

            <button
              type="button"
              className="cd-support-secondary"
              onClick={loadTickets}
            >
              <RefreshCw size={16} />
              Refresh
            </button>

          </div>

          <div className="cd-support-filters">

            <div className="cd-support-search">
              <Search size={18} />

              <input
                placeholder="Search tickets..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>

            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              aria-label="Filter tickets by status"
            >
              <option value="ALL">All statuses</option>

              {Object.entries(statuses).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>

          </div>

          {historyError && (
            <div className="cd-support-alert error" role="alert">
              <AlertCircle size={18} />
              {historyError}
            </div>
          )}

          {loading ? (

            <div className="cd-support-empty">
              <RefreshCw className="cd-support-spin" size={30} />
              <p>Loading your tickets...</p>
            </div>

          ) : filteredTickets.length === 0 ? (

            <div className="cd-support-empty">
              <Ticket size={42} strokeWidth={1.3} />
              <h3>No tickets found</h3>
              <p>Your support requests will appear here.</p>

              <button
                className="cd-support-secondary"
                onClick={() => setTab("create")}
              >
                Raise a Ticket
              </button>
            </div>

          ) : (

            <div className="cd-support-ticket-list">

              {filteredTickets.map((ticket) => (

                <article
                  className="cd-support-ticket"
                  key={ticket.id}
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

                    <div className="cd-support-ticket-icon">
                      <Ticket size={23} />
                    </div>

                    <div className="cd-support-ticket-info">

                      <small>
                        #{ticket.ticketNumber || ticket.id}
                      </small>

                      <h3>{ticket.title}</h3>

                      <p>{formatDate(ticket.createdAt)}</p>

                    </div>

                    <div className="cd-support-ticket-labels">

                      <span
                        className={`cd-status ${ticket.status.toLowerCase()}`}
                      >
                        {statuses[ticket.status] || ticket.status}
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

                      <small className="cd-support-category">
                        {categories[ticket.category] || ticket.category}
                      </small>

                      <h4>Issue description</h4>

                      <p className="cd-support-message" data-no-translate>
                        {ticket.message}
                      </p>

                      {ticket.hasAttachment && (
                        <button
                          type="button"
                          className="cd-support-secondary"
                          disabled={openingImage === ticket.id}
                          onClick={() => viewAttachment(ticket.id)}
                        >
                          <Paperclip size={16} />

                          {openingImage === ticket.id
                            ? "Opening..."
                            : "View attached screenshot"}
                        </button>
                      )}

                      <div className="cd-support-timeline">

                        {[
                          ["OPEN", "Submitted"],
                          ["IN_PROGRESS", "Under review"],
                          ["RESOLVED", "Resolved"]
                        ].map(([value, label], index) => {

                          const currentIndex = [
                            "OPEN",
                            "IN_PROGRESS",
                            "RESOLVED"
                          ].indexOf(ticket.status);

                          return (
                            <div
                              key={value}
                              className={
                                index <= currentIndex
                                  ? "complete"
                                  : ""
                              }
                            >
                              <span>
                                {index <= currentIndex
                                  ? <CheckCircle2 size={17} />
                                  : index + 1}
                              </span>

                              <small>{label}</small>
                            </div>
                          );
                        })}

                      </div>

                      {ticket.status === "REJECTED" && (
                        <div className="cd-support-alert error">
                          <AlertCircle size={17} />
                          This ticket was rejected.
                        </div>
                      )}

                      <div className="cd-support-response">

                        <h4>
                          <MessageSquare size={17} />
                          Support team response
                        </h4>

                        <p className="cd-support-message">
                          {ticket.adminResponse ||
                            "No response yet. Please check again later."}
                        </p>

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

              ))}

            </div>

          )}

        </section>

      )}

      {imageUrl && (
        <div
          className="cd-support-modal"
          role="dialog"
          aria-modal="true"
          aria-label="Screenshot preview"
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

            <img src={imageUrl} alt="Attached issue screenshot" />
          </div>
        </div>
      )}

    </div>
  );
}

export default Support;
import { useEffect, useState, useRef, useCallback } from "react";

import {
  Bell,
  BellRing,
  Target,
  Award,
  Trophy,
  Sparkles,
  Trash2,
  CheckCheck,
  X,
  Inbox,
  RefreshCw,
  Headphones,
  Building2,
  Users,
  UserPlus,
  PartyPopper
} from "lucide-react";

import "./NotificationBell.css";

const API = "/api/notifications";

const notificationTypes = {
  GOAL: { icon: Target, color: "goal" },
  BADGE: { icon: Award, color: "badge" },
  LEADERBOARD: { icon: Trophy, color: "leaderboard" },
  RECOMMENDATION: { icon: Sparkles, color: "recommendation" },
  SUPPORT: { icon: Headphones, color: "support" },
  ORGANIZATION: { icon: Building2, color: "organization" },
  EMPLOYEE: { icon: Users, color: "employee" },
  USER: { icon: UserPlus, color: "user" },
  WELCOME: { icon: PartyPopper, color: "welcome" }
};

function NotificationBell({
  token,
  setPage,
  refreshKey = 0,
  userRole = ""
}) {
  const [open, setOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(false);
  const [filter, setFilter] = useState("all");
  const [error, setError] = useState("");

  const panelRef = useRef(null);
  const busyRef = useRef(false);

  const loadNotifications = useCallback(async (refresh = false) => {
    if (!token || busyRef.current) return;

    busyRef.current = true;
    setLoading(true);

    const generateNotifications =
      refresh &&
      userRole !== "ADMIN" &&
      userRole !== "ORG_HEAD";

    try {
      const response = await fetch(
        generateNotifications ? `${API}/refresh` : API,
        {
          method: generateNotifications ? "POST" : "GET",
          headers: {
            Authorization: `Bearer ${token}`
          }
        }
      );

      if (!response.ok) {
        throw new Error(
          `Unable to load notifications (${response.status}).`
        );
      }

      const data = await response.json();

      setNotifications(data.notifications || []);
      setUnreadCount(data.unreadCount || 0);
      setError("");

    } catch (err) {
      setError(err.message);
    } finally {
      busyRef.current = false;
      setLoading(false);
    }
  }, [token, userRole]);

  useEffect(() => {
    loadNotifications(true);

    const timer = setInterval(() => {
      if (!document.hidden) {
        loadNotifications(true);
      }
    }, 15000);

    const handleFocus = () => loadNotifications(true);

    window.addEventListener("focus", handleFocus);

    return () => {
      clearInterval(timer);
      window.removeEventListener("focus", handleFocus);
    };
  }, [loadNotifications, refreshKey]);

  useEffect(() => {
    const handleOutside = (event) => {
      if (
        panelRef.current &&
        !panelRef.current.contains(event.target)
      ) {
        setOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setOpen(false);
      }
    };

    document.addEventListener("mousedown", handleOutside);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handleOutside);
      document.removeEventListener("keydown", handleEscape);
    };
  }, []);

  const updateNotification = async (path, method) => {
    try {
      const response = await fetch(`${API}${path}`, {
        method,
        headers: {
          Authorization: `Bearer ${token}`
        }
      });

      if (!response.ok) {
        throw new Error("Unable to update notification.");
      }

      setError("");
      return true;

    } catch (err) {
      setError(err.message);
      return false;
    }
  };

  const markAsRead = async (notification) => {
    if (notification.read) return true;

    const success = await updateNotification(
      `/${notification.id}/read`,
      "PATCH"
    );

    if (success) {
      setNotifications((previous) =>
        previous.map((item) =>
          item.id === notification.id
            ? { ...item, read: true }
            : item
        )
      );

      setUnreadCount((count) => Math.max(0, count - 1));
    }

    return success;
  };

  const markAllAsRead = async () => {
    const success = await updateNotification(
      "/read-all",
      "PATCH"
    );

    if (success) {
      setNotifications((previous) =>
        previous.map((item) => ({
          ...item,
          read: true
        }))
      );

      setUnreadCount(0);
    }
  };

  const deleteNotification = async (notification) => {
    const success = await updateNotification(
      `/${notification.id}`,
      "DELETE"
    );

    if (success) {
      setNotifications((previous) =>
        previous.filter(
          (item) => item.id !== notification.id
        )
      );

      if (!notification.read) {
        setUnreadCount(
          (count) => Math.max(0, count - 1)
        );
      }
    }
  };

  const handleNotificationClick = async (notification) => {
    const success = await markAsRead(notification);

    if (!success) return;

    if (notification.targetPage && setPage) {
      setPage(notification.targetPage);
    }

    setOpen(false);
  };

  const formatTime = (value) => {
    if (!value) return "";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return "";

    const minutes = Math.max(
      0,
      Math.floor((Date.now() - date.getTime()) / 60000)
    );

    if (minutes < 1) return "Just now";

    if (minutes < 60) {
      return `${minutes}m ago`;
    }

    if (minutes < 1440) {
      return `${Math.floor(minutes / 60)}h ago`;
    }

    if (minutes < 10080) {
      return `${Math.floor(minutes / 1440)}d ago`;
    }

    return date.toLocaleDateString();
  };

  const visibleNotifications =
    filter === "unread"
      ? notifications.filter((item) => !item.read)
      : notifications;

  const headerLabel =
    userRole === "ADMIN"
      ? "PLATFORM ACTIVITY CENTRE"
      : userRole === "ORG_HEAD"
      ? "ORGANIZATION ACTIVITY CENTRE"
      : "YOUR SUSTAINABILITY JOURNEY";

  const emptyMessage =
    userRole === "ADMIN"
      ? "New registrations, organization requests, support tickets and platform achievements will appear here."
      : userRole === "ORG_HEAD"
      ? "Organization updates, employee activity and support ticket notifications will appear here."
      : "Your achievements, support tickets and sustainability updates will appear here.";

  return (
    <div className="cdn-wrapper" ref={panelRef}>
      <button
        type="button"
        className={`cdn-bell ${
          unreadCount > 0 ? "cdn-has-unread" : ""
        }`}
        aria-label={`Notifications, ${unreadCount} unread`}
        aria-expanded={open}
        onClick={() => {
          setOpen(!open);

          if (!open) {
            loadNotifications(false);
          }
        }}
      >
        {unreadCount > 0
          ? <BellRing size={22} />
          : <Bell size={22} />}

        {unreadCount > 0 && (
          <span className="cdn-count">
            {unreadCount > 99 ? "99+" : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <section
          className="cdn-panel"
          aria-label="Notification centre"
        >
          <div className="cdn-header">
            <div>
              <span className="cdn-eyebrow">
                {headerLabel}
              </span>

              <h2>Notifications</h2>

              <p>
                {unreadCount > 0
                  ? `${unreadCount} unread notification(s)`
                  : "You're all caught up"}
              </p>
            </div>

            <button
              type="button"
              className="cdn-icon-button"
              onClick={() => setOpen(false)}
              aria-label="Close notifications"
            >
              <X size={20} />
            </button>
          </div>

          <div className="cdn-toolbar">
            <div className="cdn-tabs">
              <button
                type="button"
                className={
                  filter === "all" ? "selected" : ""
                }
                onClick={() => setFilter("all")}
              >
                All
              </button>

              <button
                type="button"
                className={
                  filter === "unread" ? "selected" : ""
                }
                onClick={() => setFilter("unread")}
              >
                Unread
              </button>
            </div>

            <button
              type="button"
              className="cdn-read-all"
              onClick={markAllAsRead}
              disabled={unreadCount === 0}
            >
              <CheckCheck size={16} />
              Read all
            </button>

            <button
              type="button"
              className="cdn-icon-button"
              onClick={() => loadNotifications(true)}
              disabled={loading}
              aria-label="Refresh notifications"
            >
              <RefreshCw
                size={16}
                className={loading ? "cdn-spin" : ""}
              />
            </button>
          </div>

          {error && (
            <div className="cdn-error">
              {error}
            </div>
          )}

          <div className="cdn-list">
            {visibleNotifications.length === 0 ? (
              <div className="cdn-empty">
                <div className="cdn-empty-icon">
                  <Inbox size={30} />
                </div>

                <h3>
                  {loading
                    ? "Checking for updates..."
                    : filter === "unread"
                    ? "No unread notifications"
                    : "No notifications"}
                </h3>

                <p>{emptyMessage}</p>
              </div>
            ) : (
              visibleNotifications.map((notification) => {
                const config =
                  notificationTypes[notification.type] ||
                  { icon: Bell, color: "general" };

                const Icon = config.icon;

                return (
                  <div
                    key={notification.id}
                    className={`cdn-item ${
                      notification.read ? "" : "cdn-unread"
                    }`}
                  >
                    <button
                      type="button"
                      className="cdn-item-main"
                      onClick={() =>
                        handleNotificationClick(notification)
                      }
                    >
                      <span
                        className={`cdn-type ${config.color}`}
                      >
                        <Icon size={22} strokeWidth={1.8} />
                      </span>

                      <span className="cdn-item-content">
                        <strong>
                          {notification.title}
                        </strong>

                        <span>
                          {notification.message}
                        </span>

                        <small>
                          {formatTime(notification.createdAt)}
                        </small>
                      </span>

                      {!notification.read && (
                        <span className="cdn-unread-dot" />
                      )}
                    </button>

                    <button
                      type="button"
                      className="cdn-delete"
                      aria-label="Delete notification"
                      onClick={() =>
                        deleteNotification(notification)
                      }
                    >
                      <Trash2 size={16} />
                    </button>
                  </div>
                );
              })
            )}
          </div>

          <div className="cdn-footer">
            <span className="cdn-live-dot" />

            {userRole === "ADMIN"
              ? "Keeping you connected to platform activity."
              : userRole === "ORG_HEAD"
              ? "Keeping your organization connected."
              : "Staying connected to a greener tomorrow."}
          </div>
        </section>
      )}
    </div>
  );
}

export default NotificationBell;
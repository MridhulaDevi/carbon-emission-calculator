import React, { useState, useEffect } from "react";
import { useTranslation } from "react-i18next";

import {
  LayoutDashboard,
  ChartNoAxesCombined,
  ClipboardList,
  Target,
  Lightbulb,
  Award,
  UserRound,
  UsersRound,
  ShieldCheck,
  Settings2,
  Leaf,
  Globe2,
  LogOut,
  Trophy,
  Menu,
  X,
  Headphones,
  MessagesSquare,
  Building2,
  FileBarChart,
  Building
} from "lucide-react";

import "./Sidebar.css";

function Sidebar({
  currentPage,
  setCurrentPage,
  onLogout,
  userRole = "USER",
}) {
  const { t } = useTranslation();

  const [mobileOpen, setMobileOpen] = useState(false);

  const isAdmin = userRole === "ADMIN";
  const isOrganization = userRole === "ORG_HEAD";
  const isEmployee = userRole === "EMPLOYEE";

  useEffect(() => {
    setMobileOpen(false);
  }, [currentPage]);

  useEffect(() => {
    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setMobileOpen(false);
      }
    };

    const handleResize = () => {
      if (window.innerWidth > 750) {
        setMobileOpen(false);
      }
    };

    window.addEventListener("keydown", handleEscape);
    window.addEventListener("resize", handleResize);

    return () => {
      window.removeEventListener("keydown", handleEscape);
      window.removeEventListener("resize", handleResize);
    };
  }, []);

  useEffect(() => {
    if (!mobileOpen) return;

    const previousOverflow = document.body.style.overflow;

    document.body.style.overflow = "hidden";

    return () => {
      document.body.style.overflow = previousOverflow;
    };
  }, [mobileOpen]);

  const menu = [
    {
      id: "dashboard",
      icon: LayoutDashboard,
      label: t("dashboard"),
    },
    {
      id: "analytics",
      icon: ChartNoAxesCombined,
      label: t("analytics", {
        defaultValue: "Analytics",
      }),
    },
    {
      id: "leaderboard",
      icon: Trophy,
      label: t("leaderboard", {
        defaultValue: "Leaderboard",
      }),
    },
    {
      id: "activities",
      icon: ClipboardList,
      label: t("activities"),
    },
    {
      id: "goals",
      icon: Target,
      label: t("goals"),
    },
    {
      id: "recommendations",
      icon: Lightbulb,
      label: t("recommendations"),
    },
    {
      id: "badges",
      icon: Award,
      label: t("badges"),
    },
    {
      id: "profile",
      icon: UserRound,
      label: t("profile"),
    },
    {
      id: "support",
      icon: Headphones,
      label: t("support", {
        defaultValue: "Support",
      }),
    },
  ];

  const organizationMenu = [
    {
      id: "org-dashboard",
      icon: LayoutDashboard,
      label: t("dashboard", {
        defaultValue: "Dashboard",
      }),
    },
    {
      id: "org-employees",
      icon: UsersRound,
      label: t("employees", {
        defaultValue: "Manage Employees",
      }),
    },
    {
      id: "org-analytics",
      icon: ChartNoAxesCombined,
      label: t("analytics", {
        defaultValue: "Analytics",
      }),
    },
    {
      id: "org-reports",
      icon: FileBarChart,
      label: t("csrReports", {
        defaultValue: "CSR Reports",
      }),
    },
    {
      id: "org-profile",
      icon: Building2,
      label: t("organizationProfile", {
        defaultValue: "Organization Profile",
      }),
    },
    {
      id: "support",
      icon: Headphones,
      label: t("support", {
        defaultValue: "Support",
      }),
    },
  ];

  const adminMenu = [
    {
      id: "admin",
      icon: LayoutDashboard,
      label: t("adminDashboard"),
    },
    {
      id: "admin-analytics",
      icon: ChartNoAxesCombined,
      label: t("adminAnalytics", {
        defaultValue: "Admin Analytics",
      }),
    },
    {
      id: "admin-users",
      icon: UsersRound,
      label: t("manageUsers"),
    },
    {
      id: "admin-organizations",
      icon: Building2,
      label: t("organizationManagement", {
        defaultValue: "Organization Management",
      }),
    },
    {
      id: "admin-activities",
      icon: ClipboardList,
      label: t("manageActivities"),
    },
    {
      id: "adminBadges",
      icon: ShieldCheck,
      label: t("badgeManagement"),
    },
    {
      id: "admin-factors",
      icon: Settings2,
      label: t("emissionFactors"),
    },
    {
      id: "admin-support",
      icon: MessagesSquare,
      label: t("supportManagement", {
        defaultValue: "Support Management",
      }),
    },
  ];

  const handleNavigation = (page) => {
    setMobileOpen(false);
    setCurrentPage(page);
  };

  const handleLogout = () => {
    setMobileOpen(false);
    onLogout();
  };

  const renderMenuItem = (item) => {
    const Icon = item.icon;

    return (
      <button
        key={item.id}
        type="button"
        className={`sidebar-item ${
          currentPage === item.id ? "active" : ""
        } ${
          item.id === "admin-organizations"
            ? "cd-sidebar-organization-item"
            : ""
        }`}
        aria-current={
          currentPage === item.id ? "page" : undefined
        }
        onClick={() => handleNavigation(item.id)}
      >
        <span className="sidebar-item-icon">
          <Icon size={19} strokeWidth={1.9} />
        </span>

        <span className="sidebar-item-text">
          {item.label}
        </span>
      </button>
    );
  };

  const workspaceName = isOrganization
    ? "Corporate workspace"
    : isEmployee
      ? "Employee workspace"
      : isAdmin
        ? "Administration"
        : t("liveGreener");

  return (
    <>
      <header className="carbon-mobile-header">
        <button
          type="button"
          className="carbon-mobile-toggle"
          onClick={() => setMobileOpen(!mobileOpen)}
          aria-label="Open menu"
          aria-expanded={mobileOpen}
          aria-controls="carbon-sidebar"
        >
          <Menu size={25} strokeWidth={1.9} />
        </button>

        <div className="carbon-mobile-brand">
          <span className="carbon-mobile-leaf">
            {isOrganization || isEmployee
              ? <Building2 size={22} />
              : <Leaf size={22} strokeWidth={2} />}
          </span>

          <div>
            <h2>CarbonDown</h2>
            <small>{workspaceName}</small>
          </div>
        </div>

        <span className="carbon-mobile-status" />
      </header>

      {mobileOpen && (
        <div
          className="carbon-sidebar-overlay"
          onClick={() => setMobileOpen(false)}
          aria-hidden="true"
        />
      )}

      <aside
        id="carbon-sidebar"
        className={`app-sidebar ${
          mobileOpen ? "carbon-sidebar-open" : ""
        }`}
      >
        <button
          type="button"
          className="carbon-sidebar-close"
          onClick={() => setMobileOpen(false)}
          aria-label="Close menu"
        >
          <X size={21} strokeWidth={2} />
        </button>

        <div className="sidebar-brand">
          <span className="brand-icon">
            {isOrganization
              ? <Building2 size={23} />
              : isEmployee
                ? <Building size={23} />
                : isAdmin
                  ? <ShieldCheck size={23} />
                  : <Leaf size={23} strokeWidth={2} />}
          </span>

          <div>
            <h2>CarbonDown</h2>
            <small>{workspaceName}</small>
          </div>
        </div>

        {(isOrganization || isEmployee || isAdmin) && (
          <div className={`cd-sidebar-role ${
            isAdmin ? "cd-sidebar-admin-role" : ""
          }`}>
            {isAdmin
              ? <ShieldCheck size={14} />
              : <Building2 size={14} />}

            <span>
              {isOrganization
                ? "ORGANIZATION HEAD"
                : isEmployee
                  ? "EMPLOYEE ACCOUNT"
                  : "PLATFORM ADMIN"}
            </span>
          </div>
        )}

        <p className="sidebar-label">
          {isOrganization
            ? "ORGANIZATION"
            : isEmployee
              ? "EMPLOYEE WORKSPACE"
              : t("workspace")}
        </p>

        <nav className="sidebar-menu">
          {(isOrganization ? organizationMenu : menu)
            .map(renderMenuItem)}
        </nav>

        {isAdmin && (
          <>
            <p className="sidebar-label admin-section-label">
              {t("adminPanel")}
            </p>

            <nav className="sidebar-menu">
              {adminMenu.map(renderMenuItem)}
            </nav>
          </>
        )}

        <div className="sidebar-bottom">
          <div className="sidebar-tip">
            <span className="sidebar-tip-icon">
              <Globe2 size={22} strokeWidth={1.8} />
            </span>

            <p>
              {isOrganization
                ? "Collective action. Measurable impact."
                : isEmployee
                  ? "Your actions shape a greener workplace."
                  : t("tip")}
            </p>
          </div>

          <button
            type="button"
            className="logout-btn"
            onClick={handleLogout}
          >
            <LogOut size={18} strokeWidth={1.9} />
            <span>{t("logout")}</span>
          </button>
        </div>
      </aside>
    </>
  );
}

export default Sidebar;
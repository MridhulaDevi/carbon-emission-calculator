import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import {
  GoogleOAuthProvider,
  GoogleLogin,
} from "@react-oauth/google";

import "./App.css";
import "./Organization.css";
import "./i18n";

import LandingPage from "./LandingPage";
import Sidebar from "./Sidebar";
import LanguageSwitcher from "./LanguageSwitcher";
import NotificationBell from "./NotificationBell";
import Chatbot from "./Chatbot";
import ForgotPassword from "./ForgotPassword";
import Support from "./Support";
import AdminSupport from "./AdminSupport";

import Analytics from "./Analytics";
import Leaderboard from "./Leaderboard";
import Dashboard from "./Dashboard";
import Activities from "./Activities";
import Goals from "./Goals";
import Recommendations from "./Recommendations";
import Badges from "./Badges";
import Profile from "./Profile";

import AdminDashboard from "./AdminDashboard";
import AdminAnalytics from "./AdminAnalytics";
import AdminUsers from "./AdminUsers";
import AdminActivities from "./AdminActivities";
import AdminEmissionFactors from "./AdminEmissionFactors";
import AdminBadges from "./AdminBadges";
import AdminOrganizations from "./AdminOrganizations";

import OrganizationRegister from "./OrganizationRegister";
import OrganizationDashboard from "./OrganizationDashboard";
import OrganizationEmployees from "./OrganizationEmployees";
import ChangeTemporaryPassword from "./ChangeTemporaryPassword";

const API = "";
const GOOGLE_CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID;

const emptyLogin = {
  email: "",
  password: "",
};

const emptyRegister = {
  name: "",
  email: "",
  password: "",
  confirmPassword: "",
  gender: "",
  age: "",
};

export function getUserRole(token) {
  try {
    const part = token.split(".")[1];

    const payload = JSON.parse(
      atob(
        part
          .replace(/-/g, "+")
          .replace(/_/g, "/")
          .padEnd(Math.ceil(part.length / 4) * 4, "=")
      )
    );

    if (payload.exp && payload.exp * 1000 <= Date.now()) {
      return "";
    }

    let role = payload.role || payload.authorities || "";

    if (Array.isArray(role)) {
      role = role[0];
    }

    if (typeof role === "object" && role !== null) {
      role = role.authority || role.role || "";
    }

    return String(role)
      .toUpperCase()
      .replace(/^ROLE_/, "");
  } catch {
    return "";
  }
}

function getHomePage(token) {
  const role = getUserRole(token);

  if (role === "ORG_HEAD") {
    return "org-dashboard";
  }

  if (role === "PASSWORD_CHANGE_REQUIRED") {
    return "change-password";
  }

  if (role === "ADMIN") {
    return "admin";
  }

  return "dashboard";
}

function App() {
  const { t } = useTranslation();

  const [token, setToken] = useState(() => {
    const saved = localStorage.getItem("token") || "";

    if (!getUserRole(saved)) {
      localStorage.removeItem("token");
      return "";
    }

    return saved;
  });

  const [page, setPage] = useState(() => {
    const saved = localStorage.getItem("token") || "";

    return getUserRole(saved)
      ? getHomePage(saved)
      : "landing";
  });

  const [loginType, setLoginType] = useState("individual");
  const [loginData, setLoginData] = useState(emptyLogin);
  const [registerData, setRegisterData] = useState(emptyRegister);

  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [refreshKey, setRefreshKey] = useState(0);

  const role = getUserRole(token);

  const navigate = (nextPage) => {
    setPage(nextPage);
    setMessage("");
    window.scrollTo(0, 0);
  };

  useEffect(() => {
    window.scrollTo(0, 0);
  }, [page]);

  const readMessage = async (response) => {
    const text = await response.text();

    try {
      const data = JSON.parse(text);

      return data.message || data.error || text;
    } catch {
      return text;
    }
  };

  const acceptToken = (
    receivedToken,
    selectedLoginType = loginType
  ) => {
    const cleanToken = receivedToken.trim();
    const receivedRole = getUserRole(cleanToken);

    const validRoles = [
      "USER",
      "EMPLOYEE",
      "ADMIN",
      "ORG_HEAD",
      "PASSWORD_CHANGE_REQUIRED",
    ];

    if (!validRoles.includes(receivedRole)) {
      throw new Error("Invalid authentication token.");
    }

    const individualRoles = ["USER", "ADMIN"];

    const organizationRoles = [
      "ORG_HEAD",
      "EMPLOYEE",
      "PASSWORD_CHANGE_REQUIRED",
    ];

    if (
      selectedLoginType === "individual" &&
      !individualRoles.includes(receivedRole)
    ) {
      throw new Error(
        "Please use Organization login for this account."
      );
    }

    if (
      selectedLoginType === "organization" &&
      !organizationRoles.includes(receivedRole)
    ) {
      throw new Error(
        "Please use Individual login for this account."
      );
    }

    localStorage.setItem("token", cleanToken);

    setToken(cleanToken);
    setLoginData(emptyLogin);
    setRegisterData(emptyRegister);
    setShowPassword(false);

    navigate(getHomePage(cleanToken));
  };

  const handleLogin = async (e) => {
    e.preventDefault();

    setLoading(true);
    setMessage("");

    try {
      const response = await fetch(`${API}/api/auth/login`, {
        method: "POST",

        headers: {
          "Content-Type": "application/json",
        },

        body: JSON.stringify({
          ...loginData,
          loginType,
        }),
      });

      if (!response.ok) {
        setMessage(
          (await readMessage(response)) ||
            "Invalid email or password."
        );

        return;
      }

      acceptToken(await response.text(), loginType);
    } catch (error) {
      setMessage(
        error.message || "Cannot connect to server."
      );
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleLogin = async (credentialResponse) => {
    if (loading) return;

    const credential = credentialResponse?.credential;

    if (!credential) {
      setMessage("Google authentication failed.");
      return;
    }

    setLoading(true);
    setMessage("");

    try {
      const response = await fetch(`${API}/api/auth/google`, {
        method: "POST",

        headers: {
          "Content-Type": "application/json",
        },

        body: JSON.stringify({ credential }),
      });

      if (!response.ok) {
        setMessage(await readMessage(response));
        return;
      }

      acceptToken(await response.text(), "individual");
    } catch (error) {
      setMessage(
        error.message || "Google sign-in failed."
      );
    } finally {
      setLoading(false);
    }
  };

  const renderGoogleLogin = () => {
    if (!GOOGLE_CLIENT_ID) return null;

    return (
      <div className="carbon-google-auth">
        <div className="carbon-google-divider">
          <span>
            {t("orContinueWith", {
              defaultValue: "or continue with",
            })}
          </span>
        </div>

        <div
          className={`carbon-google-button ${
            loading ? "carbon-google-disabled" : ""
          }`}
        >
          <GoogleOAuthProvider clientId={GOOGLE_CLIENT_ID}>
            <GoogleLogin
              onSuccess={handleGoogleLogin}
              onError={() =>
                setMessage("Google sign-in was unsuccessful.")
              }
              theme="outline"
              size="large"
              shape="rectangular"
              text="continue_with"
              logo_alignment="left"
              width="280"
              useOneTap={false}
            />
          </GoogleOAuthProvider>
        </div>

        <p className="carbon-google-caption">
          {t("googleAuthCaption", {
            defaultValue:
              "Secure authentication with your Google account",
          })}
        </p>
      </div>
    );
  };

  const handleRegister = async (e) => {
    e.preventDefault();

    setMessage("");

    if (
      registerData.password !== registerData.confirmPassword
    ) {
      setMessage("Passwords do not match.");
      return;
    }

    if (registerData.password.length < 6) {
      setMessage(
        "Password must contain at least 6 characters."
      );
      return;
    }

    setLoading(true);

    try {
      const response = await fetch(
        `${API}/api/auth/register`,
        {
          method: "POST",

          headers: {
            "Content-Type": "application/json",
          },

          body: JSON.stringify({
            name: registerData.name,
            email: registerData.email,
            password: registerData.password,
            gender: registerData.gender,
            age: Number(registerData.age),
          }),
        }
      );

      if (!response.ok) {
        setMessage(await readMessage(response));
        return;
      }

      setRegisterData(emptyRegister);
      setLoginType("individual");

      navigate("login");

      setMessage(
        "Registration successful. Please sign in."
      );
    } catch {
      setMessage("Cannot connect to server.");
    } finally {
      setLoading(false);
    }
  };

  const logout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("user");

    setToken("");
    setLoginData(emptyLogin);
    setRegisterData(emptyRegister);
    setShowPassword(false);
    setLoginType("individual");
    setRefreshKey(0);

    navigate("landing");
  };

  const passwordChanged = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("user");

    setToken("");
    setLoginData(emptyLogin);
    setLoginType("organization");
    setShowPassword(false);

    navigate("login");

    setMessage(
      "Password changed successfully. Sign in using Organization login with your new password."
    );
  };

  const organizationRegistered = () => {
    setLoginType("organization");

    navigate("login");

    setMessage(
      "Application submitted successfully. Please wait for administrator approval before signing in."
    );
  };

  const changeLoginType = (type) => {
    setLoginType(type);
    setLoginData(emptyLogin);
    setMessage("");
    setShowPassword(false);
  };

  if (!token && page === "organization-register") {
    return (
      <>
        <div className="auth-language-bar">
          <LanguageSwitcher />
        </div>

        <OrganizationRegister
          onBack={() => navigate("register")}
          onSuccess={organizationRegistered}
          onSignIn={() => {
            setLoginType("organization");
            navigate("login");
          }}
        />
      </>
    );
  }

  if (token && role === "PASSWORD_CHANGE_REQUIRED") {
    return (
      <ChangeTemporaryPassword
        token={token}
        onSuccess={passwordChanged}
        onLogout={logout}
      />
    );
  }

  if (page === "forgot-password" && !token) {
    return (
      <ForgotPassword
        onBack={() => {
          setLoginData(emptyLogin);
          setShowPassword(false);
          navigate("login");
        }}
      />
    );
  }

  if (page === "login" && !token) {
    return (
      <div className="auth-page">
        <div className="auth-visual">
          <div className="logo">
            <span className="logo-mark">↗</span>
            CarbonDown
          </div>

          <div className="visual-content">
            <span className="tag">
              {loginType === "organization"
                ? "CORPORATE SUSTAINABILITY"
                : "PERSONAL CLIMATE TRACKER"}
            </span>

            <h1>
              {loginType === "organization"
                ? "Lead the"
                : "Know your"}

              <br />

              <span>
                {loginType === "organization"
                  ? "change."
                  : "impact."}
              </span>
            </h1>

            <p>
              {loginType === "organization"
                ? "Empower your workforce, measure collective emissions and build a sustainable organization."
                : "Track everyday choices, understand your carbon footprint and take meaningful steps toward a lighter future."}
            </p>

            <div className="visual-stats">
              <div>
                <strong>01</strong>
                <span>Track</span>
              </div>

              <div>
                <strong>02</strong>
                <span>Understand</span>
              </div>

              <div>
                <strong>03</strong>
                <span>Reduce</span>
              </div>
            </div>
          </div>

          <div className="visual-bottom">
            <span>Small choices. Real impact.</span>
            <span>CarbonDown © 2026</span>
          </div>
        </div>

        <div className="auth-card-area">
          <div className="auth-language-bar">
            <LanguageSwitcher />
          </div>

          <div className="auth-card">
            <button
              type="button"
              className="back-link"
              onClick={() => navigate("landing")}
            >
              ← {t("backHome")}
            </button>

            <span className="form-label">
              {loginType === "organization"
                ? "ORGANIZATION WORKSPACE"
                : "WELCOME BACK"}
            </span>

            <h2>
              {loginType === "organization"
                ? "Organization sign in"
                : t("signIn")}
            </h2>

            <p className="form-description">
              {loginType === "organization"
                ? "Access your organization's sustainability workspace."
                : "Sign in to continue your sustainability journey."}
            </p>

            <div className="cd-account-switch">
              <button
                type="button"
                className={
                  loginType === "individual"
                    ? "selected"
                    : ""
                }
                disabled={loading}
                onClick={() =>
                  changeLoginType("individual")
                }
              >
                Individual
              </button>

              <button
                type="button"
                className={
                  loginType === "organization"
                    ? "selected"
                    : ""
                }
                disabled={loading}
                onClick={() =>
                  changeLoginType("organization")
                }
              >
                Organization
              </button>
            </div>

            <div className="cd-login-note">
              {loginType === "organization" ? (
                <p>
                  For approved organization heads and
                  registered employees. New organizations
                  require administrator verification.
                </p>
              ) : (
                <p>
                  For personal CarbonDown users and platform
                  administrators.
                </p>
              )}
            </div>

            <form onSubmit={handleLogin}>
              <label htmlFor="login-email">
                {t("email")}
              </label>

              <input
                id="login-email"
                type="email"
                placeholder={
                  loginType === "organization"
                    ? "name@company.com"
                    : "you@example.com"
                }
                value={loginData.email}
                onChange={(e) =>
                  setLoginData({
                    ...loginData,
                    email: e.target.value,
                  })
                }
                autoComplete="email"
                required
              />

              <div className="password-label-row">
                <label htmlFor="login-password">
                  {t("password")}
                </label>

                <button
                  type="button"
                  className="back-link"
                  onClick={() =>
                    setShowPassword(!showPassword)
                  }
                >
                  {showPassword ? "Hide" : "Show"}
                </button>
              </div>

              <input
                id="login-password"
                type={showPassword ? "text" : "password"}
                placeholder="Enter your password"
                value={loginData.password}
                onChange={(e) =>
                  setLoginData({
                    ...loginData,
                    password: e.target.value,
                  })
                }
                autoComplete="current-password"
                required
              />

              <button
                type="button"
                className="forgot-login-link"
                disabled={loading}
                onClick={() => navigate("forgot-password")}
              >
                {t("forgotPassword", {
                  defaultValue: "Forgot password?",
                })}
              </button>

              <button
                className="main-button"
                type="submit"
                disabled={loading}
              >
                {loading ? t("signingIn") : t("signIn")}

                {!loading && <span>→</span>}
              </button>
            </form>

            {loginType === "individual" &&
              renderGoogleLogin()}

            {message && (
              <div className="auth-message">
                {message}
              </div>
            )}

            <div className="auth-divider">
              <span>{t("newHere")}</span>
            </div>

            <button
              type="button"
              className="outline-button"
              onClick={() =>
                navigate(
                  loginType === "organization"
                    ? "organization-register"
                    : "register"
                )
              }
            >
              {loginType === "organization"
                ? "Register organization"
                : t("register")}

              <span>→</span>
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (page === "register" && !token) {
    return (
      <div className="register-page">
        <div className="register-visual">
          <div className="logo">
            <span className="logo-mark">↗</span>
            CarbonDown
          </div>

          <div>
            <span className="tag">
              {t("startJourney")}
            </span>

            <h1>
              A cleaner
              <br />
              way to <span>think.</span>
            </h1>

            <p>
              Create your personal CarbonDown account and
              start understanding your everyday environmental
              impact.
            </p>
          </div>
        </div>

        <div className="register-form-area">
          <div className="auth-language-bar">
            <LanguageSwitcher />
          </div>

          <button
            type="button"
            className="back-link"
            onClick={() => navigate("landing")}
          >
            ← {t("backHome")}
          </button>

          <div className="register-form">
            <span className="form-label">
              {t("createSpace")}
            </span>

            <h2>{t("registerTitle")}</h2>

            <p className="form-description">
              {t("registerDescription")}
            </p>

            <div className="cd-account-switch">
              <button
                type="button"
                className="selected"
              >
                Individual
              </button>

              <button
                type="button"
                onClick={() =>
                  navigate("organization-register")
                }
              >
                Organization
              </button>
            </div>

            <form onSubmit={handleRegister}>
              <label htmlFor="register-name">
                {t("fullName")}
              </label>

              <input
                id="register-name"
                type="text"
                placeholder={t("fullName")}
                value={registerData.name}
                onChange={(e) =>
                  setRegisterData({
                    ...registerData,
                    name: e.target.value,
                  })
                }
                autoComplete="name"
                required
              />

              <label htmlFor="register-email">
                {t("email")}
              </label>

              <input
                id="register-email"
                type="email"
                placeholder="you@example.com"
                value={registerData.email}
                onChange={(e) =>
                  setRegisterData({
                    ...registerData,
                    email: e.target.value,
                  })
                }
                autoComplete="email"
                required
              />

              <label htmlFor="register-password">
                {t("password")}
              </label>

              <input
                id="register-password"
                type="password"
                placeholder="At least 6 characters"
                value={registerData.password}
                onChange={(e) =>
                  setRegisterData({
                    ...registerData,
                    password: e.target.value,
                  })
                }
                autoComplete="new-password"
                minLength={6}
                required
              />

              <label htmlFor="register-confirm">
                {t("confirmPassword")}
              </label>

              <input
                id="register-confirm"
                type="password"
                value={registerData.confirmPassword}
                onChange={(e) =>
                  setRegisterData({
                    ...registerData,
                    confirmPassword: e.target.value,
                  })
                }
                autoComplete="new-password"
                minLength={6}
                required
              />

              <div className="two-column">
                <div>
                  <label htmlFor="register-gender">
                    {t("gender")}
                  </label>

                  <select
                    id="register-gender"
                    value={registerData.gender}
                    onChange={(e) =>
                      setRegisterData({
                        ...registerData,
                        gender: e.target.value,
                      })
                    }
                    required
                  >
                    <option value="">
                      {t("select")}
                    </option>

                    <option value="Female">
                      {t("female")}
                    </option>

                    <option value="Male">
                      {t("male")}
                    </option>

                    <option value="Other">
                      {t("other")}
                    </option>
                  </select>
                </div>

                <div>
                  <label htmlFor="register-age">
                    {t("age")}
                  </label>

                  <input
                    id="register-age"
                    type="number"
                    min="1"
                    max="120"
                    value={registerData.age}
                    onChange={(e) =>
                      setRegisterData({
                        ...registerData,
                        age: e.target.value,
                      })
                    }
                    required
                  />
                </div>
              </div>

              <button
                className="main-button"
                type="submit"
                disabled={loading}
              >
                {loading
                  ? t("creating")
                  : t("register")}

                {!loading && <span>→</span>}
              </button>
            </form>

            {renderGoogleLogin()}

            {message && (
              <div className="auth-message">
                {message}
              </div>
            )}

            <p className="form-description">
              {t("alreadyAccount")}{" "}

              <button
                type="button"
                className="back-link"
                onClick={() => {
                  setLoginType("individual");
                  navigate("login");
                }}
              >
                {t("signIn")} →
              </button>
            </p>
          </div>
        </div>
      </div>
    );
  }

  if (!token || !role) {
    return (
      <div className="public-page-wrapper">
        <div className="public-language-switcher"></div>

        <LandingPage
          onRegister={() => {
            if (token) {
              localStorage.removeItem("token");
              setToken("");
            }

            navigate("register");
          }}
          onSignIn={() => {
            if (token) {
              localStorage.removeItem("token");
              setToken("");
            }

            setLoginType("individual");
            navigate("login");
          }}
          languageSelector={<LanguageSwitcher />}
        />
      </div>
    );
  }

  const individualPages = [
    "dashboard",
    "analytics",
    "leaderboard",
    "activities",
    "goals",
    "recommendations",
    "badges",
    "profile",
    "support",
  ];

  const adminPages = [
    "admin",
    "admin-analytics",
    "admin-users",
    "admin-activities",
    "adminBadges",
    "admin-factors",
    "admin-support",
    "admin-organizations",
  ];

  const organizationPages = [
    "org-dashboard",
    "org-employees",
    "org-analytics",
    "org-reports",
    "org-profile",
    "support",
  ];

  const allowedPages =
    role === "ORG_HEAD"
      ? organizationPages
      : role === "ADMIN"
      ? [...individualPages, ...adminPages]
      : individualPages;

  const activePage = allowedPages.includes(page)
    ? page
    : getHomePage(token);

  const refreshActivities = () => {
    setRefreshKey((previous) => previous + 1);
  };

  return (
    <div className="app-layout">
      <Sidebar
        currentPage={activePage}
        setCurrentPage={navigate}
        onLogout={logout}
        userRole={role}
      />

      <main className="app-content">
        <div className="app-language-bar">
          {["USER", "EMPLOYEE", "ADMIN","ORG_HEAD"].includes(role) && (
            <NotificationBell
              key={token}
              token={token}
              setPage={navigate}
              refreshKey={refreshKey}
              userRole={role}
            />
          )}

          <LanguageSwitcher />
        </div>

        {activePage === "dashboard" && (
          <Dashboard
            key={refreshKey}
            token={token}
            setPage={navigate}
          />
        )}

        {activePage === "analytics" && (
          <Analytics
            key={refreshKey}
            token={token}
          />
        )}

        {activePage === "leaderboard" && (
          <Leaderboard
            key={refreshKey}
            token={token}
          />
        )}

        {activePage === "activities" && (
          <Activities
            token={token}
            onActivityAdded={refreshActivities}
            onActivityUpdated={refreshActivities}
            onActivityDeleted={refreshActivities}
            onActivityChange={refreshActivities}
          />
        )}

        {activePage === "goals" && (
          <Goals
            key={refreshKey}
            token={token}
          />
        )}

        {activePage === "recommendations" && (
          <Recommendations
            key={refreshKey}
            token={token}
          />
        )}

        {activePage === "badges" && (
          <Badges
            key={refreshKey}
            token={token}
          />
        )}

        {activePage === "profile" && (
          <Profile token={token} />
        )}

        {activePage === "support" && (
          <Support
            token={token}
            userRole={role}
          />
        )}

        {role === "ADMIN" && (
          <>
            {activePage === "admin" && (
              <AdminDashboard
                token={token}
                setPage={navigate}
              />
            )}

            {activePage === "admin-analytics" && (
              <AdminAnalytics token={token} />
            )}

            {activePage === "admin-users" && (
              <AdminUsers token={token} />
            )}

            {activePage === "admin-activities" && (
              <AdminActivities token={token} />
            )}

            {activePage === "adminBadges" && (
              <AdminBadges token={token} />
            )}

            {activePage === "admin-factors" && (
              <AdminEmissionFactors token={token} />
            )}

            {activePage === "admin-support" && (
              <AdminSupport token={token} />
            )}

            {activePage === "admin-organizations" && (
              <AdminOrganizations token={token} />
            )}
          </>
        )}

        {role === "ORG_HEAD" && (
          <>
            {activePage === "org-dashboard" && (
              <OrganizationDashboard
                token={token}
                page="org-dashboard"
                mode="dashboard"
                setPage={navigate}
              />
            )}

            {activePage === "org-employees" && (
              <OrganizationEmployees
                token={token}
              />
            )}

            {activePage === "org-analytics" && (
              <OrganizationDashboard
                token={token}
                page="org-analytics"
                mode="analytics"
                setPage={navigate}
              />
            )}

            {activePage === "org-reports" && (
              <OrganizationDashboard
                token={token}
                page="org-reports"
                mode="reports"
                setPage={navigate}
              />
            )}

            {activePage === "org-profile" && (
              <OrganizationDashboard
                token={token}
                page="org-profile"
                mode="profile"
                setPage={navigate}
              />
            )}
          </>
        )}
      </main>
       {["USER", "EMPLOYEE", "ADMIN", "ORG_HEAD"].includes(role) && (
        <Chatbot
          key={token}
          token={token}
          userRole={role}
        />
      )}
    </div>
  );
}

export default App;
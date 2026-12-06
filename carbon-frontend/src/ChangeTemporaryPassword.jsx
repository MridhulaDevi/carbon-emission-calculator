import { useState } from "react";

import {
  ShieldCheck,
  LockKeyhole,
  Eye,
  EyeOff,
  ArrowRight,
  Leaf,
} from "lucide-react";

import LanguageSwitcher from "./LanguageSwitcher";
import "./Organization.css";

export default function ChangeTemporaryPassword({
  token,
  onSuccess,
  onLogout,
}) {
  const [form, setForm] = useState({
    currentPassword: "",
    newPassword: "",
    confirmPassword: "",
  });

  const [visible, setVisible] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const update = (e) => {
    setForm({
      ...form,
      [e.target.name]: e.target.value,
    });
  };

  const submit = async (e) => {
    e.preventDefault();
    setError("");

    if (form.newPassword.length < 8) {
      setError("New password must contain at least 8 characters.");
      return;
    }

    if (form.newPassword !== form.confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    if (form.currentPassword === form.newPassword) {
      setError("New password must differ from your temporary password.");
      return;
    }

    setLoading(true);

    try {
      const response = await fetch(
        "/api/auth/change-temporary-password",
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify(form),
        }
      );

      const text = await response.text();

      if (!response.ok) {
        let message = text;

        try {
          const data = JSON.parse(text);
          message = data.message || data.error || text;
        } catch {}

        throw new Error(message || "Unable to change password.");
      }

      onSuccess();

    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="cd-password-page">

      <div className="cd-password-top">

        <div className="cd-org-brand">
          <Leaf size={27} />
          CarbonDown
        </div>

        <LanguageSwitcher />

      </div>

      <div className="cd-password-card">

        <div className="cd-password-icon">
          <ShieldCheck size={42} />
        </div>

        <span className="cd-org-eyebrow">
          SECURE ACCOUNT ACTIVATION
        </span>

        <h1>Make your account yours.</h1>

        <p>
          Your organization has created an account for you.
          Set a personal password to activate your sustainability workspace.
        </p>

        <div className="cd-org-info">
          <LockKeyhole size={21} />

          <span>
            For your security, changing your temporary password is mandatory
            before accessing CarbonDown.
          </span>
        </div>

        <form onSubmit={submit} className="cd-org-form">

          <label>
            Temporary password

            <div className="cd-password-input">

              <input
                name="currentPassword"
                type={visible ? "text" : "password"}
                autoComplete="current-password"
                value={form.currentPassword}
                onChange={update}
                placeholder="Password received by email"
                required
              />

              <button
                type="button"
                onClick={() => setVisible(!visible)}
                aria-label="Toggle password visibility"
              >
                {visible ? <EyeOff size={19} /> : <Eye size={19} />}
              </button>

            </div>

          </label>

          <label>
            New password
            <input
              name="newPassword"
              type={visible ? "text" : "password"}
              autoComplete="new-password"
              minLength={8}
              maxLength={64}
              value={form.newPassword}
              onChange={update}
              placeholder="At least 8 characters"
              required
            />
          </label>

          <label>
            Confirm new password
            <input
              name="confirmPassword"
              type={visible ? "text" : "password"}
              autoComplete="new-password"
              value={form.confirmPassword}
              onChange={update}
              placeholder="Re-enter your new password"
              required
            />
          </label>

          {error && (
            <div className="cd-org-alert error">
              {error}
            </div>
          )}

          <button
            type="submit"
            className="cd-org-primary"
            disabled={loading}
          >
            {loading ? "Updating password..." : "Activate my account"}
            <ArrowRight size={19} />
          </button>

        </form>

        <button
          type="button"
          className="cd-org-text-button"
          onClick={onLogout}
        >
          Return to sign in
        </button>

      </div>

    </div>
  );
}
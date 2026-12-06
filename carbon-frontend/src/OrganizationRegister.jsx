import { useState } from "react";
import {
  Building2,
  Leaf,
  UsersRound,
  ChartNoAxesCombined,
  ShieldCheck,
  ArrowRight,
} from "lucide-react";

import LanguageSwitcher from "./LanguageSwitcher";
import "./Organization.css";

const initialForm = {
  organizationName: "",
  industry: "",
  headName: "",
  email: "",
  contactNumber: "",
  password: "",
  confirmPassword: "",
};

export default function OrganizationRegister({
  onBack,
  onSuccess,
  onSignIn,
}) {
  const [form, setForm] = useState(initialForm);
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

    if (form.password !== form.confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    if (form.password.length < 8) {
      setError("Password must contain at least 8 characters.");
      return;
    }

    setLoading(true);

    try {
      const { confirmPassword, ...payload } = form;

      const response = await fetch(
        "/api/auth/organization/register",
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify(payload),
        }
      );

      const text = await response.text();

      if (!response.ok) {
        let message = text;

        try {
          const data = JSON.parse(text);
          message = data.message || data.error || text;
        } catch {}

        throw new Error(message || "Registration failed.");
      }

      onSuccess();

    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="cd-org-register">

      <section className="cd-org-register-visual">

        <div className="cd-org-brand">
          <Leaf size={29} />
          CarbonDown
        </div>

        <div className="cd-org-register-intro">

          <span className="cd-org-eyebrow">
            CORPORATE SUSTAINABILITY
          </span>

          <h1>
            Build a greener
            <br />
            <em>organization.</em>
          </h1>

          <p>
            Transform employee-level sustainability insights into
            measurable organizational impact.
          </p>

          <div className="cd-org-feature">
            <UsersRound />
            <div>
              <strong>Empower your workforce</strong>
              <small>Manage employee sustainability accounts.</small>
            </div>
          </div>

          <div className="cd-org-feature">
            <ChartNoAxesCombined />
            <div>
              <strong>Measure collective impact</strong>
              <small>Monitor emissions across departments.</small>
            </div>
          </div>

          <div className="cd-org-feature">
            <ShieldCheck />
            <div>
              <strong>Dedicated corporate workspace</strong>
              <small>Organization-specific analytics and reporting.</small>
            </div>
          </div>

        </div>

        <small>CarbonDown © 2026</small>

      </section>

      <section className="cd-org-register-content">

        <div className="cd-org-auth-top">
          <button
            type="button"
            className="cd-org-text-button"
            onClick={onBack}
          >
            ← Back
          </button>

          <LanguageSwitcher />
        </div>

        <div className="cd-org-register-form">

          <span className="cd-org-icon-box">
            <Building2 size={27} />
          </span>

          <span className="cd-org-eyebrow">
            CREATE YOUR WORKSPACE
          </span>

          <h2>Register organization</h2>

          <p>
            Set up your corporate sustainability account.
          </p>

          <div className="cd-account-switch">

            <button type="button" onClick={onBack}>
              Individual
            </button>

            <button type="button" className="selected">
              Organization
            </button>

          </div>

          <form onSubmit={submit} className="cd-org-form">

            <h3>Organization details</h3>

            <label>
              Organization name
              <input
                name="organizationName"
                value={form.organizationName}
                onChange={update}
                placeholder="Enter organization name"
                required
              />
            </label>

            <div className="cd-org-form-grid">

              <label>
                Industry
                <select
                  name="industry"
                  value={form.industry}
                  onChange={update}
                  required
                >
                  <option value="">Select industry</option>
                  <option>Information Technology</option>
                  <option>Manufacturing</option>
                  <option>Education</option>
                  <option>Healthcare</option>
                  <option>Finance</option>
                  <option>Retail</option>
                  <option>Energy</option>
                  <option>Transportation</option>
                  <option>Government</option>
                  <option>Other</option>
                </select>
              </label>

              <label>
                Contact number
                <input
                  name="contactNumber"
                  type="tel"
                  value={form.contactNumber}
                  onChange={update}
                  placeholder="+91..."
                  required
                />
              </label>

            </div>

            <h3>Organization head details</h3>

            <label>
              Full name
              <input
                name="headName"
                value={form.headName}
                onChange={update}
                placeholder="Organization head name"
                required
              />
            </label>

            <label>
              Official email address
              <input
                name="email"
                type="email"
                value={form.email}
                onChange={update}
                placeholder="head@company.com"
                required
              />
            </label>

            <div className="cd-org-form-grid">

              <label>
                Password
                <input
                  name="password"
                  type="password"
                  autoComplete="new-password"
                  minLength={8}
                  maxLength={64}
                  value={form.password}
                  onChange={update}
                  placeholder="Minimum 8 characters"
                  required
                />
              </label>

              <label>
                Confirm password
                <input
                  name="confirmPassword"
                  type="password"
                  autoComplete="new-password"
                  value={form.confirmPassword}
                  onChange={update}
                  placeholder="Repeat password"
                  required
                />
              </label>

            </div>

            {error && (
              <div className="cd-org-alert error">
                {error}
              </div>
            )}

            <button
              className="cd-org-primary"
              type="submit"
              disabled={loading}
            >
              {loading ? "Creating workspace..." : "Create organization"}
              <ArrowRight size={18} />
            </button>

          </form>

          <p className="cd-org-auth-footer">
            Already registered?{" "}
            <button
              type="button"
              className="cd-org-text-button"
              onClick={onSignIn}
            >
              Sign in
            </button>
          </p>

        </div>

      </section>

    </div>
  );
}
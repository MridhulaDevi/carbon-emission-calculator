import { useState, useEffect } from "react";
import {
  Building2,
  ArrowLeft,
  UploadCloud,
  FileText,
  ShieldCheck,
  CheckCircle2,
  Eye,
  EyeOff,
  X,
  LoaderCircle,
  AlertCircle,
} from "lucide-react";
import "./OrganizationRegister.css";

const API = "";

const initialForm = {
  organizationName: "",
  industry: "",
  headName: "",
  email: "",
  contactNumber: "",
  password: "",
  confirmPassword: "",
  documentType: "",
};

export default function OrganizationRegister({
  onBack,
  onSuccess,
  onSignIn,
}) {
  const [form, setForm] = useState(initialForm);
  const [document, setDocument] = useState(null);
  const [preview, setPreview] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState(false);
  const [dragging, setDragging] = useState(false);

  useEffect(() => {
    if (!document) {
      setPreview("");
      return;
    }

    const url = URL.createObjectURL(document);
    setPreview(url);

    return () => URL.revokeObjectURL(url);
  }, [document]);

  const handleChange = (e) => {
    const { name, value } = e.target;

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));

    setError("");
  };

  const selectDocument = (file) => {
    if (!file) return;

    const validTypes = [
      "application/pdf",
      "image/jpeg",
      "image/png",
    ];

    if (!validTypes.includes(file.type)) {
      setError("Upload a PDF, JPG, JPEG or PNG document.");
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      setError("Document size must not exceed 5 MB.");
      return;
    }

    setDocument(file);
    setError("");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");

    if (form.password.length < 8) {
      setError("Password must contain at least 8 characters.");
      return;
    }

    if (form.password !== form.confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    if (!form.documentType) {
      setError("Select the legal document type.");
      return;
    }

    if (!document) {
      setError("Legal organization proof is mandatory.");
      return;
    }

    const details = {
      organizationName: form.organizationName.trim(),
      industry: form.industry.trim(),
      headName: form.headName.trim(),
      email: form.email.trim(),
      contactNumber: form.contactNumber.trim(),
      password: form.password,
    };

    const data = new FormData();

    data.append(
      "details",
      new Blob([JSON.stringify(details)], {
        type: "application/json",
      })
    );

    data.append("documentType", form.documentType);
    data.append("document", document);

    try {
      setLoading(true);

      const response = await fetch(
        `${API}/api/auth/organization/register`,
        {
          method: "POST",
          body: data,
        }
      );

      const text = await response.text();

      let result;

      try {
        result = JSON.parse(text);
      } catch {
        result = { message: text };
      }

      if (!response.ok) {
        throw new Error(
          result.message ||
            "Unable to submit organization application."
        );
      }

      setSuccess(true);
      setForm(initialForm);
      setDocument(null);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  if (success) {
    return (
      <div className="orgreg-page">
        <div className="orgreg-success">
          <div className="orgreg-success-icon">
            <CheckCircle2 size={48} />
          </div>

          <span className="orgreg-eyebrow">
            APPLICATION RECEIVED
          </span>

          <h1>Thank you for registering!</h1>

          <p>
            Your organization application and legal document
            have been submitted for administrator verification.
          </p>

          <div className="orgreg-pending">
            <span className="orgreg-pending-dot" />
            Pending verification
          </div>

          <div className="orgreg-success-info">
            <ShieldCheck size={24} />
            <p>
              You can sign in to your organization account
              only after the administrator approves your
              application.
            </p>
          </div>

          <button
            className="orgreg-submit"
            onClick={() => {
              if (onSignIn) onSignIn();
              else if (onSuccess) onSuccess();
              else onBack?.();
            }}
          >
            Return to sign in
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="orgreg-page">
      <div className="orgreg-container">
        <button
          type="button"
          className="orgreg-back"
          onClick={onBack}
        >
          <ArrowLeft size={18} />
          Back
        </button>

        <div className="orgreg-heading">
          <div className="orgreg-brand-icon">
            <Building2 size={30} />
          </div>

          <span className="orgreg-eyebrow">
            CARBONDOWN FOR ORGANIZATIONS
          </span>

          <h1>Build a greener organization.</h1>

          <p>
            Register your organization and begin your
            corporate sustainability journey.
          </p>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="orgreg-section">
            <div className="orgreg-section-title">
              <span>01</span>
              <div>
                <h2>Organization information</h2>
                <p>Enter your registered business details.</p>
              </div>
            </div>

            <div className="orgreg-grid">
              <label>
                Organization name *
                <input
                  name="organizationName"
                  value={form.organizationName}
                  onChange={handleChange}
                  placeholder="Registered organization name"
                  maxLength={255}
                  required
                />
              </label>

              <label>
                Industry *
                <select
                  name="industry"
                  value={form.industry}
                  onChange={handleChange}
                  required
                >
                  <option value="">Select industry</option>
                  {[
                    "Information Technology",
                    "Manufacturing",
                    "Education",
                    "Healthcare",
                    "Finance",
                    "Retail",
                    "Transportation",
                    "Energy",
                    "Construction",
                    "Agriculture",
                    "Other",
                  ].map((industry) => (
                    <option key={industry}>
                      {industry}
                    </option>
                  ))}
                </select>
              </label>

              <label>
                Organization head name *
                <input
                  name="headName"
                  value={form.headName}
                  onChange={handleChange}
                  placeholder="Full name"
                  maxLength={255}
                  required
                />
              </label>

              <label>
                Official email *
                <input
                  type="email"
                  name="email"
                  value={form.email}
                  onChange={handleChange}
                  placeholder="name@company.com"
                  required
                />
              </label>

              <label>
                Contact number
                <input
                  type="tel"
                  name="contactNumber"
                  value={form.contactNumber}
                  onChange={handleChange}
                  placeholder="Contact number"
                  maxLength={50}
                />
              </label>
            </div>
          </div>

          <div className="orgreg-section">
            <div className="orgreg-section-title">
              <span>02</span>
              <div>
                <h2>Account security</h2>
                <p>Create your organization login credentials.</p>
              </div>
            </div>

            <div className="orgreg-grid">
              <label>
                Password *
                <div className="orgreg-password">
                  <input
                    type={showPassword ? "text" : "password"}
                    name="password"
                    value={form.password}
                    onChange={handleChange}
                    placeholder="Minimum 8 characters"
                    minLength={8}
                    maxLength={64}
                    required
                  />

                  <button
                    type="button"
                    aria-label="Toggle password visibility"
                    onClick={() => setShowPassword(!showPassword)}
                  >
                    {showPassword ? (
                      <EyeOff size={18} />
                    ) : (
                      <Eye size={18} />
                    )}
                  </button>
                </div>
              </label>

              <label>
                Confirm password *
                <input
                  type={showPassword ? "text" : "password"}
                  name="confirmPassword"
                  value={form.confirmPassword}
                  onChange={handleChange}
                  placeholder="Re-enter password"
                  required
                />
              </label>
            </div>
          </div>

          <div className="orgreg-section">
            <div className="orgreg-section-title">
              <span>03</span>
              <div>
                <h2>Legal verification</h2>
                <p>
                  Upload an official document proving your
                  organization is legally registered.
                </p>
              </div>
            </div>

            <label className="orgreg-document-label">
              Legal document type *

              <select
                name="documentType"
                value={form.documentType}
                onChange={handleChange}
                required
              >
                <option value="">Select document type</option>

                {[
                  "Certificate of Incorporation",
                  "GST Registration Certificate",
                  "Udyam/MSME Registration Certificate",
                  "Government Business Registration",
                  "Partnership Registration Document",
                  "Other Legal Registration Proof",
                ].map((type) => (
                  <option key={type}>{type}</option>
                ))}
              </select>
            </label>

            <label
              className={`orgreg-upload ${
                dragging ? "orgreg-dragging" : ""
              }`}
              onDragOver={(e) => {
                e.preventDefault();
                setDragging(true);
              }}
              onDragLeave={() => setDragging(false)}
              onDrop={(e) => {
                e.preventDefault();
                setDragging(false);
                selectDocument(e.dataTransfer.files[0]);
              }}
            >
              <UploadCloud size={36} />

              <strong>
                Click to upload or drag and drop
              </strong>

              <span>PDF, JPG, JPEG, PNG — Maximum 5 MB</span>

              <input
                type="file"
                accept=".pdf,.jpg,.jpeg,.png"
                onChange={(e) => {
                  selectDocument(e.target.files[0]);
                  e.target.value = "";
                }}
              />
            </label>

            {document && (
              <div className="orgreg-selected-file">
                {document.type.startsWith("image/") ? (
                  <img src={preview} alt="Document preview" />
                ) : (
                  <FileText size={30} />
                )}

                <div>
                  <strong>{document.name}</strong>
                  <span>
                    {(document.size / 1024).toFixed(1)} KB
                  </span>
                </div>

                <a
                  href={preview}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  <Eye size={18} />
                </a>

                <button
                  type="button"
                  onClick={() => setDocument(null)}
                  aria-label="Remove document"
                >
                  <X size={19} />
                </button>
              </div>
            )}

            <div className="orgreg-security-note">
              <ShieldCheck size={23} />

              <p>
                Your legal document is used for administrator
                verification. Organization access will remain
                unavailable until approval.
              </p>
            </div>
          </div>

          {error && (
            <div className="orgreg-error" role="alert">
              <AlertCircle size={20} />
              {error}
            </div>
          )}

          <button
            type="submit"
            className="orgreg-submit"
            disabled={loading}
          >
            {loading ? (
              <>
                <LoaderCircle
                  className="orgreg-spinner"
                  size={20}
                />
                Submitting application...
              </>
            ) : (
              <>
                <ShieldCheck size={20} />
                Submit for verification
              </>
            )}
          </button>

          <p className="orgreg-signin">
            Already approved?{" "}
            <button type="button" onClick={onSignIn}>
              Sign in
            </button>
          </p>
        </form>
      </div>
    </div>
  );
}
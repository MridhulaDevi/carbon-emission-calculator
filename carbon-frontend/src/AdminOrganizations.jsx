import { useState, useEffect, useCallback } from "react";
import {
  Building2,
  Clock3,
  CheckCircle2,
  XCircle,
  Users,
  Leaf,
  Activity,
  FileText,
  Eye,
  X,
  Search,
  RefreshCw,
  ShieldCheck,
  CalendarDays,
  Download,
  AlertCircle,
  ChevronRight,
  BarChart3,
} from "lucide-react";

import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  PieChart,
  Pie,
  Cell,
  AreaChart,
  Area,
  Legend,
} from "recharts";

import "./AdminOrganizations.css";

const API = "/api/admin/organizations";

const COLORS = [
  "#599c76",
  "#e0b36b",
  "#a398ce",
  "#76a8cc",
  "#94a3b8",
];

const formatNumber = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    maximumFractionDigits: 2,
  });

const formatDate = (value) =>
  value ? new Date(value).toLocaleDateString("en-IN") : "—";

export default function AdminOrganizations() {
  const [applications, setApplications] = useState([]);
  const [analytics, setAnalytics] = useState(null);
  const [tab, setTab] = useState("applications");
  const [status, setStatus] = useState("ALL");
  const [search, setSearch] = useState("");
  const [month, setMonth] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [documentLoading, setDocumentLoading] = useState(null);
  const [preview, setPreview] = useState(null);
  const [review, setReview] = useState(null);
  const [reason, setReason] = useState("");
  const [selectedId, setSelectedId] = useState(null);

  const token = localStorage.getItem("token");

  const request = useCallback(
    async (path, options = {}) => {
      const response = await fetch(`${API}${path}`, {
        ...options,
        headers: {
          Authorization: `Bearer ${token}`,
          ...(options.body
            ? { "Content-Type": "application/json" }
            : {}),
          ...options.headers,
        },
      });

      const text = await response.text();

      let data;

      try {
        data = JSON.parse(text);
      } catch {
        data = { message: text };
      }

      if (!response.ok) {
        throw new Error(
          data.message || "Unable to complete request."
        );
      }

      return data;
    },
    [token]
  );

  const loadData = useCallback(async () => {
    try {
      setLoading(true);
      setError("");

      const [applicationData, analyticsData] =
        await Promise.all([
          request("/applications"),
          request(
            `/analytics${
              month ? `?month=${encodeURIComponent(month)}` : ""
            }`
          ),
        ]);

      setApplications(
        Array.isArray(applicationData) ? applicationData : []
      );

      setAnalytics(analyticsData);

      setSelectedId((previous) => {
        const organizations = analyticsData.organizations || [];

        return organizations.some((org) => org.id === previous)
          ? previous
          : organizations[0]?.id || null;
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [request, month]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  useEffect(() => {
    if (!preview?.url) return;

    const url = preview.url;

    return () => URL.revokeObjectURL(url);
  }, [preview]);

  useEffect(() => {
    if (!message) return;

    const timer = setTimeout(() => setMessage(""), 5000);

    return () => clearTimeout(timer);
  }, [message]);

  useEffect(() => {
    const handleKey = (event) => {
      if (event.key === "Escape" && !busy) {
        setPreview(null);
        setReview(null);
      }
    };

    window.addEventListener("keydown", handleKey);

    return () =>
      window.removeEventListener("keydown", handleKey);
  }, [busy]);

  const viewDocument = async (application) => {
    try {
      setDocumentLoading(application.id);
      setError("");

      const response = await fetch(
        `${API}/applications/${application.id}/document`,
        {
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      );

      if (!response.ok) {
        throw new Error("Unable to retrieve legal document.");
      }

      const blob = await response.blob();

      const allowedTypes = [
        "application/pdf",
        "image/jpeg",
        "image/png",
      ];

      if (!allowedTypes.includes(blob.type)) {
        throw new Error("Unsupported document format.");
      }

      const url = URL.createObjectURL(blob);

      setPreview({
        url,
        type: blob.type,
        name: application.documentName,
        organizationName: application.organizationName,
        documentType: application.documentType,
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setDocumentLoading(null);
    }
  };

  const openReview = (application, action) => {
    setReason("");
    setReview({ application, action });
  };

  const submitReview = async () => {
    if (!review || busy) return;

    if (review.action === "reject" && !reason.trim()) {
      setError("Enter a rejection reason.");
      return;
    }

    try {
      setBusy(true);
      setError("");

      const result = await request(
        `/applications/${review.application.id}/${review.action}`,
        {
          method: "PATCH",
          ...(review.action === "reject"
            ? {
                body: JSON.stringify({
                  reason: reason.trim(),
                }),
              }
            : {}),
        }
      );

      setMessage(result.message);
      setReview(null);
      setReason("");

      await loadData();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const pendingCount = applications.filter(
    (item) => item.status === "PENDING"
  ).length;

  const approvedCount = applications.filter(
    (item) => item.status === "APPROVED"
  ).length;

  const rejectedCount = applications.filter(
    (item) => item.status === "REJECTED"
  ).length;

  const filteredApplications = applications.filter((item) => {
    const matchesStatus =
      status === "ALL" || item.status === status;

    const matchesSearch = [
      item.organizationName,
      item.headName,
      item.email,
      item.industry,
    ]
      .join(" ")
      .toLowerCase()
      .includes(search.toLowerCase());

    return matchesStatus && matchesSearch;
  });

  const organizations = analytics?.organizations || [];

  const selectedOrganization = organizations.find(
    (item) => item.id === selectedId
  );

  const filteredOrganizations = organizations.filter((item) =>
    [item.organizationName, item.industry, item.email]
      .join(" ")
      .toLowerCase()
      .includes(search.toLowerCase())
  );

  const categoryData = Object.entries(
    selectedOrganization?.categoryEmissions || {}
  )
    .map(([name, value]) => ({
      name: name.charAt(0).toUpperCase() + name.slice(1),
      value: Number(value),
    }))
    .filter((item) => item.value > 0);

  const activityCategoryData = Object.entries(
    selectedOrganization?.categoryActivityCounts || {}
  ).map(([name, value]) => ({
    name: name.charAt(0).toUpperCase() + name.slice(1),
    activities: Number(value),
  }));

  const comparisonData = filteredOrganizations.map((item) => ({
    name: item.organizationName,
    emission: Number(item.totalEmission || 0),
    activities: Number(item.activityCount || 0),
  }));

  const StatCard = ({ icon: Icon, label, value, theme }) => (
    <div className={`aorg-stat aorg-${theme}`}>
      <div className="aorg-stat-icon">
        <Icon size={22} />
      </div>

      <div>
        <span>{label}</span>
        <h2>{value}</h2>
      </div>
    </div>
  );

  return (
    <div className="aorg-page">
      <header className="aorg-header">
        <div>
          <span className="aorg-eyebrow">
            PLATFORM ADMINISTRATION
          </span>

          <h1>Organization Management</h1>

          <p>
            Verify organizations and monitor their
            sustainability performance.
          </p>
        </div>

        <button
          className="aorg-refresh"
          onClick={loadData}
          disabled={loading}
        >
          <RefreshCw
            size={17}
            className={loading ? "aorg-spin" : ""}
          />
          Refresh
        </button>
      </header>

      {message && (
        <div className="aorg-message aorg-success-message">
          <CheckCircle2 size={20} />
          {message}
          <button onClick={() => setMessage("")}>
            <X size={17} />
          </button>
        </div>
      )}

      {error && !review && (
        <div className="aorg-message aorg-error-message">
          <AlertCircle size={20} />
          {error}
          <button onClick={() => setError("")}>
            <X size={17} />
          </button>
        </div>
      )}

      <div className="aorg-stats">
        <StatCard
          icon={Building2}
          label="Registered organizations"
          value={analytics?.totalOrganizations || 0}
          theme="green"
        />

        <StatCard
          icon={Clock3}
          label="Pending verification"
          value={pendingCount}
          theme="amber"
        />

        <StatCard
          icon={CheckCircle2}
          label="Approved applications"
          value={approvedCount}
          theme="blue"
        />

        <StatCard
          icon={XCircle}
          label="Rejected applications"
          value={rejectedCount}
          theme="red"
        />
      </div>

      <div className="aorg-tabs">
        <button
          className={tab === "applications" ? "active" : ""}
          onClick={() => {
            setTab("applications");
            setSearch("");
          }}
        >
          <ShieldCheck size={19} />
          Verification requests
          {pendingCount > 0 && <b>{pendingCount}</b>}
        </button>

        <button
          className={tab === "analytics" ? "active" : ""}
          onClick={() => {
            setTab("analytics");
            setSearch("");
          }}
        >
          <BarChart3 size={19} />
          Organization analytics
        </button>
      </div>

      <div className="aorg-toolbar">
        <div className="aorg-search">
          <Search size={19} />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search organizations..."
          />
        </div>

        {tab === "applications" ? (
          <select
            value={status}
            onChange={(e) => setStatus(e.target.value)}
          >
            <option value="ALL">All applications</option>
            <option value="PENDING">Pending</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
          </select>
        ) : (
          <div className="aorg-month-filter">
            <CalendarDays size={18} />
            <input
              type="month"
              value={month}
              onChange={(e) => setMonth(e.target.value)}
            />
            <button onClick={() => setMonth("")}>
              All time
            </button>
          </div>
        )}
      </div>

      {loading ? (
        <div className="aorg-empty">
          <RefreshCw className="aorg-spin" size={30} />
          <p>Loading organization information...</p>
        </div>
      ) : tab === "applications" ? (
        <div className="aorg-applications">
          {filteredApplications.length === 0 && (
            <div className="aorg-empty">
              <FileText size={42} />
              <h3>No applications found</h3>
              <p>Organization requests will appear here.</p>
            </div>
          )}

          {filteredApplications.map((application) => (
            <article
              className="aorg-application"
              key={application.id}
            >
              <div className="aorg-application-header">
                <div className="aorg-building-icon">
                  <Building2 size={25} />
                </div>

                <div className="aorg-application-name">
                  <h3>{application.organizationName}</h3>
                  <p>{application.industry}</p>
                </div>

                <span
                  className={`aorg-status ${application.status.toLowerCase()}`}
                >
                  {application.status}
                </span>
              </div>

              <div className="aorg-application-details">
                <div>
                  <span>Organization head</span>
                  <strong>{application.headName}</strong>
                </div>

                <div>
                  <span>Official email</span>
                  <strong>{application.email}</strong>
                </div>

                <div>
                  <span>Contact number</span>
                  <strong>
                    {application.contactNumber || "—"}
                  </strong>
                </div>

                <div>
                  <span>Submitted on</span>
                  <strong>
                    {formatDate(application.submittedAt)}
                  </strong>
                </div>
              </div>

              <div className="aorg-document">
                <FileText size={27} />

                <div>
                  <strong>{application.documentType}</strong>
                  <span>{application.documentName}</span>
                </div>

                <button
                  onClick={() => viewDocument(application)}
                  disabled={documentLoading !== null}
                >
                  {documentLoading === application.id ? (
                    <RefreshCw
                      size={17}
                      className="aorg-spin"
                    />
                  ) : (
                    <Eye size={17} />
                  )}

                  View document
                </button>
              </div>

              {application.status === "PENDING" && (
                <div className="aorg-actions">
                  <button
                    className="aorg-approve"
                    onClick={() =>
                      openReview(application, "approve")
                    }
                  >
                    <CheckCircle2 size={18} />
                    Approve organization
                  </button>

                  <button
                    className="aorg-reject"
                    onClick={() =>
                      openReview(application, "reject")
                    }
                  >
                    <XCircle size={18} />
                    Reject application
                  </button>
                </div>
              )}

              {application.status === "REJECTED" && (
                <div className="aorg-rejection-note">
                  <strong>Rejection reason</strong>
                  <p>{application.rejectionReason}</p>
                </div>
              )}

              {application.status !== "PENDING" && (
                <div className="aorg-reviewed">
                  Reviewed on {formatDate(application.reviewedAt)}
                  {application.reviewedBy &&
                    ` by ${application.reviewedBy}`}
                </div>
              )}
            </article>
          ))}
        </div>
      ) : (
        <>
          <div className="aorg-stats aorg-analytics-stats">
            <StatCard
              icon={Leaf}
              label="Total emissions"
              value={`${formatNumber(
                analytics?.totalEmission
              )} kg`}
              theme="green"
            />

            <StatCard
              icon={Activity}
              label="Activities logged"
              value={analytics?.totalActivities || 0}
              theme="blue"
            />

            <StatCard
              icon={Users}
              label="Registered employees"
              value={analytics?.totalEmployees || 0}
              theme="purple"
            />
          </div>

          <div className="aorg-chart-grid">
            <section className="aorg-chart-card">
              <h3>Organization emission comparison</h3>
              <p>Carbon footprint in kg CO₂e</p>

              <ResponsiveContainer width="100%" height={280}>
                <BarChart data={comparisonData}>
                  <CartesianGrid
                    strokeDasharray="3 3"
                    vertical={false}
                    stroke="#e6ede8"
                  />

                  <XAxis
                    dataKey="name"
                    tick={{ fontSize: 10 }}
                  />

                  <YAxis tick={{ fontSize: 11 }} />

                  <Tooltip />

                  <Bar
                    dataKey="emission"
                    name="Emissions (kg CO₂e)"
                    fill="#57976e"
                    radius={[7, 7, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            </section>

            <section className="aorg-chart-card">
              <h3>Activity participation</h3>
              <p>Number of activities logged by organization</p>

              <ResponsiveContainer width="100%" height={280}>
                <BarChart data={comparisonData}>
                  <CartesianGrid
                    strokeDasharray="3 3"
                    vertical={false}
                    stroke="#e6ede8"
                  />

                  <XAxis
                    dataKey="name"
                    tick={{ fontSize: 10 }}
                  />

                  <YAxis allowDecimals={false} />
                  <Tooltip />

                  <Bar
                    dataKey="activities"
                    name="Activities"
                    fill="#78a7c5"
                    radius={[7, 7, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            </section>
          </div>

          <section className="aorg-table-card">
            <h3>Registered organizations</h3>
            <p>Select an organization to view detailed analytics.</p>

            <div className="aorg-table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Organization</th>
                    <th>Industry</th>
                    <th>Employees</th>
                    <th>Active</th>
                    <th>Activities</th>
                    <th>Emissions</th>
                    <th>Details</th>
                  </tr>
                </thead>

                <tbody>
                  {filteredOrganizations.map((org) => (
                    <tr
                      key={org.id}
                      className={
                        selectedId === org.id
                          ? "aorg-selected-row"
                          : ""
                      }
                    >
                      <td>
                        <strong>{org.organizationName}</strong>
                        <small>{org.email}</small>
                      </td>

                      <td>{org.industry}</td>
                      <td>{org.totalEmployees}</td>
                      <td>{org.activeEmployees}</td>
                      <td>{org.activityCount}</td>

                      <td>
                        {formatNumber(org.totalEmission)} kg
                      </td>

                      <td>
                        <button
                          className="aorg-details-button"
                          onClick={() => setSelectedId(org.id)}
                        >
                          View <ChevronRight size={15} />
                        </button>
                      </td>
                    </tr>
                  ))}

                  {filteredOrganizations.length === 0 && (
                    <tr>
                      <td colSpan={7}>
                        No registered organizations found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>

          {selectedOrganization && (
            <section className="aorg-detail-section">
              <div className="aorg-detail-heading">
                <div className="aorg-building-icon">
                  <Building2 size={25} />
                </div>

                <div>
                  <span className="aorg-eyebrow">
                    ORGANIZATION INSIGHTS
                  </span>
                  <h2>
                    {selectedOrganization.organizationName}
                  </h2>
                </div>
              </div>

              <div className="aorg-stats aorg-analytics-stats">
                <StatCard
                  icon={Leaf}
                  label="Carbon footprint"
                  value={`${formatNumber(
                    selectedOrganization.totalEmission
                  )} kg`}
                  theme="green"
                />

                <StatCard
                  icon={Activity}
                  label="Logged activities"
                  value={selectedOrganization.activityCount}
                  theme="blue"
                />

                <StatCard
                  icon={Users}
                  label="Tracking employees"
                  value={selectedOrganization.trackingEmployees}
                  theme="purple"
                />
              </div>

              <div className="aorg-chart-grid">
                <section className="aorg-chart-card">
                  <h3>Emission sources</h3>
                  <p>Category-wise carbon footprint</p>

                  {categoryData.length ? (
                    <ResponsiveContainer
                      width="100%"
                      height={280}
                    >
                      <PieChart>
                        <Pie
                          data={categoryData}
                          dataKey="value"
                          nameKey="name"
                          innerRadius={58}
                          outerRadius={90}
                          paddingAngle={4}
                        >
                          {categoryData.map((item, index) => (
                            <Cell
                              key={item.name}
                              fill={COLORS[index % COLORS.length]}
                            />
                          ))}
                        </Pie>

                        <Tooltip />
                        <Legend />
                      </PieChart>
                    </ResponsiveContainer>
                  ) : (
                    <div className="aorg-empty">
                      <Leaf size={32} />
                      No emission data available
                    </div>
                  )}
                </section>

                <section className="aorg-chart-card">
                  <h3>Category activity count</h3>
                  <p>Employee activity distribution</p>

                  <ResponsiveContainer width="100%" height={280}>
                    <BarChart data={activityCategoryData}>
                      <CartesianGrid
                        strokeDasharray="3 3"
                        vertical={false}
                        stroke="#e6ede8"
                      />

                      <XAxis
                        dataKey="name"
                        tick={{ fontSize: 11 }}
                      />

                      <YAxis allowDecimals={false} />
                      <Tooltip />

                      <Bar
                        dataKey="activities"
                        radius={[6, 6, 0, 0]}
                      >
                        {activityCategoryData.map((item, index) => (
                          <Cell
                            key={item.name}
                            fill={COLORS[index % COLORS.length]}
                          />
                        ))}
                      </Bar>
                    </BarChart>
                  </ResponsiveContainer>
                </section>

                <section className="aorg-chart-card aorg-wide">
                  <h3>Monthly emission trend</h3>
                  <p>Six-month sustainability performance</p>

                  <ResponsiveContainer width="100%" height={300}>
                    <AreaChart
                      data={selectedOrganization.monthlyTrends || []}
                    >
                      <defs>
                        <linearGradient
                          id="aorgEmissionGradient"
                          x1="0"
                          y1="0"
                          x2="0"
                          y2="1"
                        >
                          <stop
                            offset="0%"
                            stopColor="#589b72"
                            stopOpacity={0.4}
                          />
                          <stop
                            offset="100%"
                            stopColor="#589b72"
                            stopOpacity={0}
                          />
                        </linearGradient>
                      </defs>

                      <CartesianGrid
                        strokeDasharray="3 3"
                        vertical={false}
                        stroke="#e6ede8"
                      />

                      <XAxis dataKey="month" />
                      <YAxis />
                      <Tooltip />

                      <Area
                        type="monotone"
                        dataKey="emission"
                        name="Emissions (kg CO₂e)"
                        stroke="#42865d"
                        strokeWidth={3}
                        fill="url(#aorgEmissionGradient)"
                      />
                    </AreaChart>
                  </ResponsiveContainer>
                </section>
              </div>
            </section>
          )}
        </>
      )}

      {preview && (
        <div
          className="aorg-modal-overlay"
          onClick={() => setPreview(null)}
        >
          <div
            className="aorg-modal aorg-preview-modal"
            role="dialog"
            aria-modal="true"
            aria-label="Legal document preview"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="aorg-modal-header">
              <div>
                <h2>{preview.organizationName}</h2>
                <p>{preview.documentType}</p>
              </div>

              <button onClick={() => setPreview(null)}>
                <X size={24} />
              </button>
            </div>

            <div className="aorg-preview-body">
              {preview.type === "application/pdf" ? (
                <iframe
                  src={preview.url}
                  title="Legal document"
                  sandbox=""
                />
              ) : (
                <img
                  src={preview.url}
                  alt="Organization legal document"
                />
              )}
            </div>

            <div className="aorg-preview-footer">
              <span>{preview.name}</span>

              <a href={preview.url} download={preview.name}>
                <Download size={18} />
                Download document
              </a>
            </div>
          </div>
        </div>
      )}

      {review && (
        <div
          className="aorg-modal-overlay"
          onClick={() => !busy && setReview(null)}
        >
          <div
            className="aorg-modal aorg-review-modal"
            role="dialog"
            aria-modal="true"
            aria-label="Review organization"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="aorg-modal-header">
              <h2>
                {review.action === "approve"
                  ? "Approve organization?"
                  : "Reject application?"}
              </h2>

              <button
                disabled={busy}
                onClick={() => setReview(null)}
              >
                <X size={22} />
              </button>
            </div>

            <div className="aorg-review-body">
              <div
                className={`aorg-review-icon ${review.action}`}
              >
                {review.action === "approve" ? (
                  <ShieldCheck size={38} />
                ) : (
                  <XCircle size={38} />
                )}
              </div>

              <h3>{review.application.organizationName}</h3>

              {review.action === "approve" ? (
                <p>
                  Confirm that you have verified the legal
                  document. Approval creates the organization
                  and enables its head account.
                </p>
              ) : (
                <>
                  <p>
                    This application will be rejected and
                    organization access will remain blocked.
                  </p>

                  <label>
                    Rejection reason *
                    <textarea
                      value={reason}
                      onChange={(e) => setReason(e.target.value)}
                      placeholder="Explain why the application was rejected..."
                      rows={4}
                      maxLength={1000}
                    />
                  </label>
                </>
              )}

              {error && (
                <div className="aorg-message aorg-error-message">
                  {error}
                </div>
              )}

              <div className="aorg-actions">
                <button
                  className="aorg-cancel"
                  disabled={busy}
                  onClick={() => {
                    setReview(null);
                    setError("");
                  }}
                >
                  Cancel
                </button>

                <button
                  className={
                    review.action === "approve"
                      ? "aorg-approve"
                      : "aorg-reject"
                  }
                  disabled={
                    busy ||
                    (review.action === "reject" && !reason.trim())
                  }
                  onClick={submitReview}
                >
                  {busy
                    ? "Processing..."
                    : review.action === "approve"
                    ? "Confirm approval"
                    : "Confirm rejection"}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
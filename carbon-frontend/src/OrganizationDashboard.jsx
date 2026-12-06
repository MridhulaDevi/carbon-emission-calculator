import { useCallback, useEffect, useState } from "react";

import {
  AreaChart,
  Area,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Legend,
} from "recharts";

import {
  Building2,
  UsersRound,
  Leaf,
  TrendingDown,
  TrendingUp,
  Activity,
  Download,
  RefreshCw,
  ArrowUpRight,
  ChartNoAxesCombined,
  ClipboardList,
  Headphones,
  Mail,
  Phone,
  CalendarDays,
  Trophy,
  Search,
} from "lucide-react";

import "./Organization.css";

const COLORS = {
  transport: "#60a5fa",
  electricity: "#f5bb65",
  food: "#a78bfa",
  shopping: "#4dd4a0",
};

const categoryOptions = [
  "transport",
  "electricity",
  "food",
  "shopping",
];

const currentMonth = () => {
  const date = new Date();

  return `${date.getFullYear()}-${String(
    date.getMonth() + 1
  ).padStart(2, "0")}`;
};

const formatNumber = (value) =>
  Number(value || 0).toLocaleString(undefined, {
    maximumFractionDigits: 2,
  });

const capitalize = (value) =>
  String(value || "").charAt(0).toUpperCase() +
  String(value || "").slice(1);

function StatCard({ icon: Icon, label, value, description }) {
  return (
    <div className="cd-org-stat">
      <Icon size={22} />
      <span>{label}</span>
      <strong>{value}</strong>
      <small>{description}</small>
    </div>
  );
}

export default function OrganizationDashboard({
  token,
  mode = "org-dashboard",
  setPage,
}) {
  const [data, setData] = useState(null);
  const [profile, setProfile] = useState(null);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [month, setMonth] = useState(currentMonth());
  const [department, setDepartment] = useState("all");
  const [category, setCategory] = useState("all");
  const [search, setSearch] = useState("");

  const isDashboard = mode === "org-dashboard";
  const isAnalytics = mode === "org-analytics";
  const isReports = mode === "org-reports";
  const isProfile = mode === "org-profile";

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const params = new URLSearchParams();

      params.set("month", month);

      if (department !== "all") {
        params.set("department", department);
      }

      if (category !== "all") {
        params.set("category", category);
      }

      const endpoint = isProfile
        ? "/api/organization/profile"
        : `/api/organization/${
            isReports
              ? "reports"
              : isAnalytics
                ? "analytics"
                : "dashboard"
          }?${params.toString()}`;

      const response = await fetch(endpoint, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });

      const result = await response.json();

      if (!response.ok) {
        throw new Error(
          result.message || result.error || "Unable to load organization data."
        );
      }

      if (isProfile) {
        setProfile(result);
      } else {
        setData(result);
      }

    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [
    token,
    month,
    department,
    category,
    isProfile,
    isReports,
    isAnalytics,
  ]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const categoryData = Object.entries(
    data?.categoryEmissions || {}
  ).map(([name, emission]) => ({
    name: capitalize(name),
    key: name,
    emission: Number(emission || 0),
  }));

  const departmentData = Object.entries(
    data?.departmentEmissions || {}
  ).map(([name, emission]) => ({
    name,
    emission: Number(emission || 0),
  }));

  const monthlyData = data?.monthlyTrends || [];

  const employees = data?.employeeComparison || [];

  const filteredEmployees = employees.filter((employee) => {
    const term = search.trim().toLowerCase();

    return [
      employee.name,
      employee.email,
      employee.department,
      employee.employeeCode,
    ].some((value) =>
      String(value || "").toLowerCase().includes(term)
    );
  });

  const reduction = data?.reductionPercentage;

  const downloadCSV = () => {
    if (!data || loading || error) return;

    const escapeCSV = (value) => {
      let text = String(value ?? "");

      if (/^[=+\-@\t\r\n]/.test(text)) {
        text = "'" + text;
      }

      return `"${text.replace(/"/g, '""')}"`;
    };

    const rows = [
      ["CarbonDown - Organization Sustainability Report"],
      ["Organization", data.organizationName],
      ["Reporting month", month],
      ["Department filter", department],
      ["Category filter", category],
      ["Reporting basis", "Employee-logged carbon emissions"],
      ["Partial month", data.partialMonth ? "Yes" : "No"],
      ["Total registered employees", data.totalEmployees],
      ["Selected month emissions (kg CO2e)", data.monthEmission],
      ["Previous month emissions (kg CO2e)", data.previousMonthEmission],
      ["Reduction percentage", reduction ?? "Unavailable"],
      [],
      ["Category", "Emissions (kg CO2e)"],
      ...categoryData.map((item) => [
        item.name,
        item.emission,
      ]),
      [],
      ["Department", "Emissions (kg CO2e)"],
      ...departmentData.map((item) => [
        item.name,
        item.emission,
      ]),
      [],
      ["Month", "Emissions (kg CO2e)"],
      ...monthlyData.map((item) => [
        item.month,
        item.emission,
      ]),
      [],
      [
        "Rank",
        "Employee ID",
        "Name",
        "Department",
        "Designation",
        "Emissions (kg CO2e)",
        "Activities",
        "Account status",
      ],
      ...employees.map((employee) => [
        employee.rank ?? "",
        employee.employeeCode,
        employee.name,
        employee.department,
        employee.designation,
        employee.emission,
        employee.activityCount,
        employee.active === false ? "Deactivated" : "Active",
      ]),
    ];

    const csv = rows
      .map((row) => row.map(escapeCSV).join(","))
      .join("\r\n");

    const blob = new Blob(
      ["\uFEFF", csv],
      { type: "text/csv;charset=utf-8;" }
    );

    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");

    link.href = url;
    link.download = `CarbonDown-CSR-${month}.csv`;

    document.body.appendChild(link);
    link.click();
    link.remove();

    setTimeout(() => URL.revokeObjectURL(url), 1000);
  };

  if (isProfile) {
    const organization = profile?.organization || profile || {};

    return (
      <div className="cd-org-page">

        <header className="cd-org-header">

          <div>
            <span className="cd-org-eyebrow">
              CORPORATE IDENTITY
            </span>

            <h1>Organization profile</h1>

            <p>
              Your registered corporate sustainability workspace.
            </p>
          </div>

          <button
            className="cd-org-secondary"
            onClick={loadData}
          >
            <RefreshCw size={17} />
            Refresh
          </button>

        </header>

        {error && (
          <div className="cd-org-alert error">{error}</div>
        )}

        {loading ? (
          <div className="cd-org-empty">
            <div className="cd-org-spinner" />
            Loading profile...
          </div>
        ) : !error && (

          <section className="cd-org-panel cd-org-profile">

            <div className="cd-org-profile-banner">

              <div className="cd-org-profile-logo">
                <Building2 size={42} />
              </div>

              <div>
                <span>REGISTERED ORGANIZATION</span>

                <h2>
                  {organization.name ||
                    organization.organizationName ||
                    "Organization"}
                </h2>

                <p>{organization.industry || "—"}</p>
              </div>

            </div>

            <div className="cd-org-profile-details">

              <div>
                <Building2 size={22} />
                <span>Organization name</span>
                <strong>
                  {organization.name ||
                    organization.organizationName ||
                    "—"}
                </strong>
              </div>

              <div>
                <ClipboardList size={22} />
                <span>Industry</span>
                <strong>{organization.industry || "—"}</strong>
              </div>

              <div>
                <Mail size={22} />
                <span>Official email</span>
                <strong>{organization.email || "—"}</strong>
              </div>

              <div>
                <Phone size={22} />
                <span>Contact number</span>
                <strong>{organization.contactNumber || "—"}</strong>
              </div>

              <div>
                <CalendarDays size={22} />
                <span>Registered on</span>
                <strong>
                  {organization.createdAt
                    ? new Date(organization.createdAt).toLocaleDateString()
                    : "—"}
                </strong>
              </div>

            </div>

            <button
              className="cd-org-secondary"
              onClick={() => setPage("support")}
            >
              <Headphones size={18} />
              Contact support
            </button>

          </section>

        )}

      </div>
    );
  }

  return (
    <div className="cd-org-page">

      <header className="cd-org-header">

        <div>
          <span className="cd-org-eyebrow">
            CORPORATE SUSTAINABILITY
          </span>

          <h1>
            {isReports
              ? "CSR reports"
              : isAnalytics
                ? "Organization analytics"
                : "Organization overview"}
          </h1>

          <p>
            {isReports
              ? "Review and export employee-reported sustainability performance."
              : isAnalytics
                ? "Explore collective emissions, trends and departmental impact."
                : "A unified view of your organization's environmental impact."}
          </p>
        </div>

        <div className="cd-org-header-actions">

          <button
            className="cd-org-secondary"
            onClick={loadData}
            disabled={loading}
          >
            <RefreshCw size={17} />
            Refresh
          </button>

          <button
            className="cd-org-primary"
            onClick={downloadCSV}
            disabled={!data || loading || Boolean(error)}
          >
            <Download size={18} />
            Export report
          </button>

        </div>

      </header>

      {isDashboard && (

        <section className="cd-org-hero">

          <div className="cd-org-hero-content">

            <span className="cd-org-hero-tag">
              <Leaf size={16} />
              SUSTAINABILITY WORKSPACE
            </span>

            <h2>
              {data?.organizationName || "Your organization"}
            </h2>

            <p>
              Every employee. Every action.
              <br />
              One collective impact.
            </p>

            <button
              onClick={() => setPage("org-employees")}
            >
              Manage workforce
              <ArrowUpRight size={18} />
            </button>

          </div>

          <div className="cd-org-orbit">
            <div className="cd-org-orbit-ring ring-one" />
            <div className="cd-org-orbit-ring ring-two" />
            <div className="cd-org-orbit-ring ring-three" />
            <div className="cd-org-orbit-center">
              <Leaf size={65} strokeWidth={1.2} />
            </div>
          </div>

        </section>

      )}

      <div className="cd-org-filters cd-org-dashboard-filters">

        <label>
          Reporting month
          <input
            type="month"
            value={month}
            max={currentMonth()}
            onChange={(e) => {
              if (e.target.value) setMonth(e.target.value);
            }}
          />
        </label>

        <label>
          Department
          <select
            value={department}
            onChange={(e) => setDepartment(e.target.value)}
          >
            <option value="all">All departments</option>

            {(data?.departments || []).map((item) => (
              <option key={item} value={item}>
                {item}
              </option>
            ))}
          </select>
        </label>

        <label>
          Category
          <select
            value={category}
            onChange={(e) => setCategory(e.target.value)}
          >
            <option value="all">All categories</option>

            {categoryOptions.map((item) => (
              <option key={item} value={item}>
                {capitalize(item)}
              </option>
            ))}
          </select>
        </label>

        <button
          className="cd-org-secondary"
          onClick={() => {
            setMonth(currentMonth());
            setDepartment("all");
            setCategory("all");
          }}
        >
          Reset filters
        </button>

      </div>

      {error && (
        <div className="cd-org-alert error">
          {error}
        </div>
      )}

      {loading ? (
        <div className="cd-org-empty">
          <div className="cd-org-spinner" />
          Loading sustainability insights...
        </div>
      ) : data && !error && (

        <>

          {data.partialMonth && (
            <div className="cd-org-info">
              <CalendarDays size={19} />
              <span>
                This reporting month is still in progress.
                Month-over-month comparisons may change.
              </span>
            </div>
          )}

          <div className="cd-org-stat-grid">

            <StatCard
              icon={Leaf}
              label="Monthly emissions"
              value={`${formatNumber(data.monthEmission)} kg`}
              description="Selected period · CO₂e"
            />

            <StatCard
              icon={UsersRound}
              label="Total employees"
              value={data.totalEmployees ?? 0}
              description={`${data.trackingEmployees ?? 0} tracking in selected period`}
            />

            <StatCard
              icon={
                reduction !== null &&
                reduction !== undefined &&
                reduction < 0
                  ? TrendingUp
                  : TrendingDown
              }
              label="Monthly reduction"
              value={
                reduction === null || reduction === undefined
                  ? "N/A"
                  : `${formatNumber(reduction)}%`
              }
              description="Compared with previous month"
            />

            <StatCard
              icon={Activity}
              label="Activities logged"
              value={data.activityCount ?? 0}
              description="Selected reporting period"
            />

          </div>

          <div className="cd-org-stat-grid">

            <StatCard
              icon={Leaf}
              label="Total recorded emissions"
              value={`${formatNumber(data.totalEmission)} kg`}
              description="All-time recorded footprint"
            />

            <StatCard
              icon={UsersRound}
              label="Active accounts"
              value={data.activeEmployees ?? 0}
              description="Organization employee accounts"
            />

            <StatCard
              icon={Mail}
              label="Pending invitations"
              value={data.pendingEmployees ?? 0}
              description="Awaiting account activation"
            />

            <StatCard
              icon={ChartNoAxesCombined}
              label="Average footprint"
              value={`${formatNumber(data.averageEmission)} kg`}
              description="Per tracking employee"
            />

          </div>

          {isDashboard && (

            <div className="cd-org-shortcuts">

              {[
                {
                  icon: UsersRound,
                  title: "Manage employees",
                  text: "Invite and manage your workforce",
                  page: "org-employees",
                },
                {
                  icon: ChartNoAxesCombined,
                  title: "Explore analytics",
                  text: "Understand organizational impact",
                  page: "org-analytics",
                },
                {
                  icon: ClipboardList,
                  title: "CSR reporting",
                  text: "Review sustainability reports",
                  page: "org-reports",
                },
                {
                  icon: Headphones,
                  title: "Support",
                  text: "Raise and track support tickets",
                  page: "support",
                },
              ].map((item) => (

                <button
                  key={item.page}
                  className="cd-org-shortcut"
                  onClick={() => setPage(item.page)}
                >
                  <item.icon size={23} />

                  <div>
                    <strong>{item.title}</strong>
                    <small>{item.text}</small>
                  </div>

                  <ArrowUpRight size={17} />
                </button>

              ))}

            </div>

          )}

          <div className="cd-org-chart-grid">

            <section className="cd-org-panel">

              <div className="cd-org-panel-heading">
                <div>
                  <h2>Emission trends</h2>
                  <p>Month-over-month carbon footprint</p>
                </div>
              </div>

              <div className="cd-org-chart">

                <ResponsiveContainer width="100%" height={290}>

                  <AreaChart data={monthlyData}>

                    <defs>
                      <linearGradient
                        id="cdOrgEmissionGradient"
                        x1="0"
                        y1="0"
                        x2="0"
                        y2="1"
                      >
                        <stop
                          offset="5%"
                          stopColor="#398768"
                          stopOpacity={0.35}
                        />
                        <stop
                          offset="95%"
                          stopColor="#398768"
                          stopOpacity={0.01}
                        />
                      </linearGradient>
                    </defs>

                    <CartesianGrid
                      strokeDasharray="4 4"
                      vertical={false}
                      stroke="#e7ede9"
                    />

                    <XAxis
                      dataKey="month"
                      tick={{ fontSize: 11 }}
                      axisLine={false}
                      tickLine={false}
                    />

                    <YAxis
                      tick={{ fontSize: 11 }}
                      axisLine={false}
                      tickLine={false}
                    />

                    <Tooltip
                      formatter={(value) => [
                        `${formatNumber(value)} kg CO₂e`,
                        "Emissions",
                      ]}
                    />

                    <Area
                      type="monotone"
                      dataKey="emission"
                      stroke="#398768"
                      strokeWidth={3}
                      fill="url(#cdOrgEmissionGradient)"
                      activeDot={{ r: 6 }}
                    />

                  </AreaChart>

                </ResponsiveContainer>

              </div>

            </section>

            <section className="cd-org-panel">

              <div className="cd-org-panel-heading">
                <div>
                  <h2>Emission sources</h2>
                  <p>Category-wise contribution</p>
                </div>
              </div>

              {categoryData.some((item) => item.emission > 0) ? (

                <ResponsiveContainer width="100%" height={290}>

                  <PieChart>

                    <Pie
                      data={categoryData}
                      dataKey="emission"
                      nameKey="name"
                      innerRadius={65}
                      outerRadius={95}
                      paddingAngle={4}
                    >
                      {categoryData.map((item) => (
                        <Cell
                          key={item.key}
                          fill={COLORS[item.key] || "#398768"}
                        />
                      ))}
                    </Pie>

                    <Tooltip
                      formatter={(value) =>
                        `${formatNumber(value)} kg CO₂e`
                      }
                    />

                    <Legend />

                  </PieChart>

                </ResponsiveContainer>

              ) : (

                <div className="cd-org-empty">
                  <Leaf size={35} />
                  No emissions recorded for this selection.
                </div>

              )}

            </section>

          </div>

          {(isAnalytics || isReports) && (

            <section className="cd-org-panel">

              <div className="cd-org-panel-heading">
                <div>
                  <h2>Department-wise emissions</h2>
                  <p>Compare sustainability performance across teams.</p>
                </div>
              </div>

              {departmentData.length ? (

                <ResponsiveContainer width="100%" height={320}>

                  <BarChart data={departmentData}>

                    <CartesianGrid
                      strokeDasharray="4 4"
                      vertical={false}
                      stroke="#e7ede9"
                    />

                    <XAxis
                      dataKey="name"
                      tick={{ fontSize: 11 }}
                    />

                    <YAxis tick={{ fontSize: 11 }} />

                    <Tooltip
                      formatter={(value) => [
                        `${formatNumber(value)} kg CO₂e`,
                        "Emissions",
                      ]}
                    />

                    <Bar
                      dataKey="emission"
                      fill="#398768"
                      radius={[7, 7, 0, 0]}
                    />

                  </BarChart>

                </ResponsiveContainer>

              ) : (

                <div className="cd-org-empty">
                  No department data available.
                </div>

              )}

            </section>

          )}

          <section className="cd-org-panel">

            <div className="cd-org-panel-heading">

              <div>
                <h2>Employee emission comparison</h2>
                <p>
                  Lowest recorded emissions ranked first among employees
                  with logged activities.
                </p>
              </div>

              <Trophy size={24} color="#b78b37" />

            </div>

            <div className="cd-org-filters">

              <div className="cd-org-search">
                <Search size={18} />

                <input
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search employee or department..."
                />
              </div>

            </div>

            <div className="cd-org-table-wrap">

              <table className="cd-org-table">

                <thead>
                  <tr>
                    <th>Rank</th>
                    <th>Employee</th>
                    <th>Department</th>
                    <th>Designation</th>
                    <th>Emissions</th>
                    <th>Activities</th>
                  </tr>
                </thead>

                <tbody>

                  {filteredEmployees.map((employee) => (

                    <tr key={employee.id}>

                      <td>
                        <span className={`cd-org-rank rank-${employee.rank}`}>
                          {employee.rank ?? "—"}
                        </span>
                      </td>

                      <td>

                        <div className="cd-org-person">

                          <span className="cd-org-avatar">
                            {(employee.name || "E")[0].toUpperCase()}
                          </span>

                          <div>
                            <strong>{employee.name}</strong>
                            <small>{employee.employeeCode}</small>
                          </div>

                        </div>

                      </td>

                      <td>{employee.department || "—"}</td>
                      <td>{employee.designation || "—"}</td>

                      <td>
                        {employee.hasLoggedActivities === false
                          ? "No data"
                          : `${formatNumber(employee.emission)} kg`}
                      </td>

                      <td>{employee.activityCount ?? 0}</td>

                    </tr>

                  ))}

                </tbody>

              </table>

              {!filteredEmployees.length && (
                <div className="cd-org-empty">
                  <UsersRound size={35} />
                  No employee data available.
                </div>
              )}

            </div>

          </section>

          {isReports && (

            <div className="cd-org-report-note">

              <ClipboardList size={28} />

              <div>
                <h3>Reporting methodology</h3>

                <p>
                  This report summarizes employee-logged carbon emissions
                  using CarbonDown emission factors. It supports internal
                  sustainability monitoring and CSR analysis but does not
                  constitute a verified corporate greenhouse gas inventory.
                </p>

                <button
                  className="cd-org-primary"
                  onClick={downloadCSV}
                >
                  <Download size={18} />
                  Download CSV report
                </button>

              </div>

            </div>

          )}

        </>

      )}

    </div>
  );
}
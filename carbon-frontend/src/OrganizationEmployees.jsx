import { useCallback, useEffect, useState } from "react";

import {
  UsersRound,
  UserPlus,
  Search,
  Mail,
  Pencil,
  UserX,
  CheckCircle2,
  Clock3,
  X,
  Send,
  RefreshCw,
  Building2,
} from "lucide-react";

import "./Organization.css";

const API = "/api/organization/employees";

const emptyEmployee = {
  name: "",
  email: "",
  employeeCode: "",
  department: "",
  designation: "",
  gender: "",
  age: "",
};

export default function OrganizationEmployees({ token }) {
  const [employees, setEmployees] = useState([]);
  const [form, setForm] = useState(emptyEmployee);
  const [editingId, setEditingId] = useState(null);

  const [showForm, setShowForm] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [search, setSearch] = useState("");
  const [department, setDepartment] = useState("all");
  const [status, setStatus] = useState("all");

  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busyId, setBusyId] = useState(null);

  const request = useCallback(async (url, options = {}) => {
    const response = await fetch(url, {
      ...options,
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${token}`,
        ...options.headers,
      },
    });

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
        data?.error ||
        (typeof data === "string" ? data : "") ||
        "Request failed."
      );
    }

    return data;
  }, [token]);

  const loadEmployees = useCallback(async () => {
    setLoading(true);

    try {
      const data = await request(API);

      setEmployees(
        Array.isArray(data) ? data : data.employees || []
      );

    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, [request]);

  useEffect(() => {
    loadEmployees();
  }, [loadEmployees]);

  const update = (e) => {
    setForm({
      ...form,
      [e.target.name]: e.target.value,
    });
  };

  const openAdd = () => {
    setEditingId(null);
    setForm(emptyEmployee);
    setError("");
    setMessage("");
    setShowForm(true);
  };

  const openEdit = (employee) => {
    setEditingId(employee.id);

    setForm({
      name: employee.name || "",
      email: employee.email || "",
      employeeCode: employee.employeeCode || "",
      department: employee.department || "",
      designation: employee.designation || "",
      gender: employee.gender || "",
      age: employee.age ?? "",
    });

    setError("");
    setMessage("");
    setShowForm(true);
  };

  const closeForm = () => {
    if (saving) return;

    setShowForm(false);
    setEditingId(null);
    setForm(emptyEmployee);
  };

  const submit = async (e) => {
    e.preventDefault();

    setSaving(true);
    setError("");
    setMessage("");

    try {
      const payload = {
        ...form,
        age: form.age === "" ? null : Number(form.age),
      };

      await request(
        editingId ? `${API}/${editingId}` : API,
        {
          method: editingId ? "PUT" : "POST",
          body: JSON.stringify(payload),
        }
      );

      setMessage(
        editingId
          ? "Employee details updated successfully."
          : "Employee added. Temporary password sent to their email."
      );

      setShowForm(false);
      setForm(emptyEmployee);
      setEditingId(null);

      await loadEmployees();

    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const deactivate = async (employee) => {
    if (!window.confirm(
      `Deactivate ${employee.name}'s account? Their historical emissions will be retained.`
    )) return;

    setBusyId(employee.id);
    setError("");
    setMessage("");

    try {
      await request(`${API}/${employee.id}`, {
        method: "DELETE",
      });

      setMessage("Employee account deactivated.");
      await loadEmployees();

    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  };

  const resend = async (employee) => {
    if (!window.confirm(
      `Send a new temporary password to ${employee.email}? The previous password will no longer work.`
    )) return;

    setBusyId(employee.id);
    setError("");
    setMessage("");

    try {
      await request(
        `${API}/${employee.id}/resend-invitation`,
        { method: "POST" }
      );

      setMessage(`New invitation sent to ${employee.email}.`);
      await loadEmployees();

    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  };

  const activeEmployees = employees.filter(
    (employee) => employee.active !== false
  );

  const pendingEmployees = activeEmployees.filter(
    (employee) => employee.mustChangePassword
  );

  const departments = [
    ...new Set(
      employees.map((employee) => employee.department).filter(Boolean)
    ),
  ].sort();

  const filtered = employees.filter((employee) => {
    const term = search.toLowerCase().trim();

    const matchesSearch = [
      employee.name,
      employee.email,
      employee.employeeCode,
      employee.department,
      employee.designation,
    ].some((value) =>
      String(value || "").toLowerCase().includes(term)
    );

    const matchesDepartment =
      department === "all" || employee.department === department;

    const matchesStatus =
      status === "all" ||
      (status === "active" &&
        employee.active !== false &&
        !employee.mustChangePassword) ||
      (status === "pending" &&
        employee.active !== false &&
        employee.mustChangePassword) ||
      (status === "inactive" && employee.active === false);

    return matchesSearch && matchesDepartment && matchesStatus;
  });

  return (
    <div className="cd-org-page">

      <header className="cd-org-header">

        <div>
          <span className="cd-org-eyebrow">
            WORKFORCE MANAGEMENT
          </span>

          <h1>Manage employees</h1>

          <p>
            Empower your workforce to track and reduce their environmental impact.
          </p>
        </div>

        <button
          type="button"
          className="cd-org-primary"
          onClick={openAdd}
        >
          <UserPlus size={19} />
          Add employee
        </button>

      </header>

      <div className="cd-org-stat-grid">

        <div className="cd-org-stat">
          <UsersRound />
          <span>Total employees</span>
          <strong>{employees.length}</strong>
          <small>Registered workforce</small>
        </div>

        <div className="cd-org-stat">
          <CheckCircle2 />
          <span>Activated accounts</span>
          <strong>
            {activeEmployees.length - pendingEmployees.length}
          </strong>
          <small>Ready to track emissions</small>
        </div>

        <div className="cd-org-stat">
          <Clock3 />
          <span>Pending activation</span>
          <strong>{pendingEmployees.length}</strong>
          <small>Awaiting password change</small>
        </div>

        <div className="cd-org-stat">
          <Building2 />
          <span>Departments</span>
          <strong>{departments.length}</strong>
          <small>Registered teams</small>
        </div>

      </div>

      {message && (
        <div className="cd-org-alert success">
          <CheckCircle2 size={19} />
          {message}
        </div>
      )}

      {error && !showForm && (
        <div className="cd-org-alert error">
          {error}
        </div>
      )}

      <section className="cd-org-panel">

        <div className="cd-org-panel-heading">

          <div>
            <h2>Employee directory</h2>
            <p>Manage employee access and account invitations.</p>
          </div>

          <button
            type="button"
            className="cd-org-secondary"
            onClick={loadEmployees}
            disabled={loading}
          >
            <RefreshCw size={17} />
            Refresh
          </button>

        </div>

        <div className="cd-org-filters">

          <div className="cd-org-search">
            <Search size={18} />

            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search employees..."
            />
          </div>

          <select
            value={department}
            onChange={(e) => setDepartment(e.target.value)}
          >
            <option value="all">All departments</option>

            {departments.map((item) => (
              <option key={item} value={item}>
                {item}
              </option>
            ))}
          </select>

          <select
            value={status}
            onChange={(e) => setStatus(e.target.value)}
          >
            <option value="all">All statuses</option>
            <option value="active">Activated</option>
            <option value="pending">Pending activation</option>
            <option value="inactive">Deactivated</option>
          </select>

        </div>

        <div className="cd-org-table-wrap">

          <table className="cd-org-table">

            <thead>
              <tr>
                <th>Employee</th>
                <th>Employee ID</th>
                <th>Department</th>
                <th>Designation</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>

            <tbody>

              {!loading && filtered.map((employee) => (

                <tr key={employee.id}>

                  <td>

                    <div className="cd-org-person">

                      <span className="cd-org-avatar">
                        {(employee.name || "E")
                          .split(" ")
                          .filter(Boolean)
                          .slice(0, 2)
                          .map((word) => word[0])
                          .join("")
                          .toUpperCase()}
                      </span>

                      <div>
                        <strong>{employee.name}</strong>
                        <small>{employee.email}</small>
                      </div>

                    </div>

                  </td>

                  <td>{employee.employeeCode || "—"}</td>
                  <td>{employee.department || "—"}</td>
                  <td>{employee.designation || "—"}</td>

                  <td>
                    <span className={`cd-org-status ${
                      employee.active === false
                        ? "inactive"
                        : employee.mustChangePassword
                          ? "pending"
                          : "active"
                    }`}>
                      {employee.active === false
                        ? "Deactivated"
                        : employee.mustChangePassword
                          ? "Pending"
                          : "Activated"}
                    </span>
                  </td>

                  <td>

                    <div className="cd-org-actions">

                      <button
                        type="button"
                        title="Edit employee"
                        aria-label="Edit employee"
                        disabled={busyId === employee.id}
                        onClick={() => openEdit(employee)}
                      >
                        <Pencil size={16} />
                      </button>

                      {employee.active !== false &&
                        employee.mustChangePassword && (
                          <button
                            type="button"
                            title="Resend invitation"
                            aria-label="Resend invitation"
                            disabled={busyId === employee.id}
                            onClick={() => resend(employee)}
                          >
                            <Mail size={17} />
                          </button>
                        )}

                      {employee.active !== false && (
                        <button
                          type="button"
                          className="danger"
                          title="Deactivate employee"
                          aria-label="Deactivate employee"
                          disabled={busyId === employee.id}
                          onClick={() => deactivate(employee)}
                        >
                          <UserX size={17} />
                        </button>
                      )}

                    </div>

                  </td>

                </tr>
              ))}

            </tbody>

          </table>

          {loading && (
            <div className="cd-org-empty">
              <div className="cd-org-spinner" />
              Loading employees...
            </div>
          )}

          {!loading && filtered.length === 0 && (
            <div className="cd-org-empty">
              <UsersRound size={36} />
              <h3>No employees found</h3>
              <p>Add employees or adjust your search filters.</p>
            </div>
          )}

        </div>

      </section>

      {showForm && (

        <div className="cd-org-modal-overlay">

          <section
            className="cd-org-modal"
            role="dialog"
            aria-modal="true"
            aria-label={editingId ? "Edit employee" : "Add employee"}
          >

            <div className="cd-org-panel-heading">

              <div>
                <span className="cd-org-eyebrow">
                  EMPLOYEE ACCOUNT
                </span>

                <h2>
                  {editingId ? "Edit employee" : "Invite employee"}
                </h2>
              </div>

              <button
                type="button"
                className="cd-org-close"
                onClick={closeForm}
                aria-label="Close"
              >
                <X size={23} />
              </button>

            </div>

            {!editingId && (
              <div className="cd-org-info">
                <Mail size={22} />
                <span>
                  A temporary password will be automatically generated
                  and sent to the employee's email address.
                </span>
              </div>
            )}

            <form onSubmit={submit} className="cd-org-form">

              <label>
                Full name
                <input
                  name="name"
                  value={form.name}
                  onChange={update}
                  placeholder="Employee full name"
                  required
                />
              </label>

              <label>
                Email address
                <input
                  name="email"
                  type="email"
                  value={form.email}
                  onChange={update}
                  placeholder="employee@company.com"
                  readOnly={Boolean(editingId)}
                  required
                />
              </label>

              <div className="cd-org-form-grid">

                <label>
                  Employee ID
                  <input
                    name="employeeCode"
                    value={form.employeeCode}
                    onChange={update}
                    placeholder="EMP001"
                    required
                  />
                </label>

                <label>
                  Department
                  <input
                    name="department"
                    value={form.department}
                    onChange={update}
                    placeholder="Engineering"
                    required
                  />
                </label>

              </div>

              <label>
                Designation
                <input
                  name="designation"
                  value={form.designation}
                  onChange={update}
                  placeholder="Software Engineer"
                  required
                />
              </label>

              <div className="cd-org-form-grid">

                <label>
                  Gender
                  <select
                    name="gender"
                    value={form.gender}
                    onChange={update}
                  >
                    <option value="">Select</option>
                    <option value="Female">Female</option>
                    <option value="Male">Male</option>
                    <option value="Other">Other</option>
                  </select>
                </label>

                <label>
                  Age
                  <input
                    name="age"
                    type="number"
                    min={18}
                    max={100}
                    value={form.age}
                    onChange={update}
                    placeholder="Optional"
                  />
                </label>

              </div>

              {error && (
                <div className="cd-org-alert error">
                  {error}
                </div>
              )}

              <div className="cd-org-modal-footer">

                <button
                  type="button"
                  className="cd-org-secondary"
                  disabled={saving}
                  onClick={closeForm}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="cd-org-primary"
                  disabled={saving}
                >
                  <Send size={17} />

                  {saving
                    ? "Please wait..."
                    : editingId
                      ? "Save changes"
                      : "Add & send invitation"}
                </button>

              </div>

            </form>

          </section>

        </div>

      )}

    </div>
  );
}
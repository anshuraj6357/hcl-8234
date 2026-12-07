import { useEffect, useState } from 'react';
import { Edit3, Eye, Plus, Search, Trash2, UserCheck, UserX } from 'lucide-react';
import { hrmsApi } from '../api/hrmsApi';
import { useApp } from '../context/RoleContext';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { fullName } from '../utils/formatters';

const STATUS_OPTIONS = ['ACTIVE', 'PROBATION', 'ON_LEAVE', 'INACTIVE', 'RESIGNED', 'TERMINATED'];
const EMPLOYMENT_TYPES = ['FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERN'];

const EMPTY_FORM = {
  employeeCode: '',
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  address: '',
  city: '',
  state: '',
  postalCode: '',
  country: '',
  emergencyContactName: '',
  emergencyContactPhone: '',
  dateOfBirth: '',
  joiningDate: '',
  exitDate: '',
  departmentId: '',
  designationId: '',
  employmentType: 'FULL_TIME',
  workLocation: '',
  reportingManagerId: '',
  status: 'ACTIVE',
};

export default function EmployeesPage() {
  const { notify } = useApp();
  const [pageData, setPageData] = useState({ content: [], totalElements: 0, totalPages: 0, number: 0 });
  const [departments, setDepartments] = useState([]);
  const [designations, setDesignations] = useState([]);
  const [allEmployees, setAllEmployees] = useState([]);
  const [loading, setLoading] = useState(false);

  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [deptFilter, setDeptFilter] = useState('');
  const [activeFilter, setActiveFilter] = useState('');
  const [page, setPage] = useState(0);
  const [sortBy, setSortBy] = useState('id');
  const [sortDir, setSortDir] = useState('asc');

  const [modalMode, setModalMode] = useState(null); // 'create' | 'edit' | 'view'
  const [selected, setSelected] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [submitting, setSubmitting] = useState(false);

  const loadMeta = async () => {
    try {
      const [depts, desigs, all] = await Promise.all([
        hrmsApi.getDepartments(),
        hrmsApi.getDesignations(),
        hrmsApi.getAllEmployees(),
      ]);
      setDepartments(depts || []);
      setDesignations(desigs || []);
      setAllEmployees(all || []);
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const loadEmployees = async (targetPage = page) => {
    setLoading(true);
    try {
      const hasFilters = keyword.trim() || statusFilter || deptFilter || activeFilter !== '';
      const params = {
        page: targetPage,
        size: 10,
        sortBy,
        sortDir,
      };
      const res = hasFilters
        ? await hrmsApi.searchEmployees({
            ...params,
            keyword: keyword.trim() || undefined,
            status: statusFilter || undefined,
            departmentId: deptFilter || undefined,
            active: activeFilter === '' ? undefined : activeFilter === 'true',
          })
        : await hrmsApi.getEmployeesPage(params);
      setPageData(res || { content: [], totalElements: 0, totalPages: 0, number: 0 });
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMeta();
  }, []);

  useEffect(() => {
    loadEmployees(page);
  }, [page, sortBy, sortDir]);

  const openCreate = () => {
    setForm(EMPTY_FORM);
    setSelected(null);
    setModalMode('create');
  };

  const openEdit = (emp) => {
    setSelected(emp);
    setForm({
      employeeCode: emp.employeeCode || '',
      firstName: emp.firstName || '',
      lastName: emp.lastName || '',
      email: emp.email || '',
      phone: emp.phone || '',
      address: emp.address || '',
      city: emp.city || '',
      state: emp.state || '',
      postalCode: emp.postalCode || '',
      country: emp.country || '',
      emergencyContactName: emp.emergencyContactName || '',
      emergencyContactPhone: emp.emergencyContactPhone || '',
      dateOfBirth: emp.dateOfBirth || '',
      joiningDate: emp.joiningDate || '',
      exitDate: emp.exitDate || '',
      departmentId: emp.department?.id ? String(emp.department.id) : '',
      designationId: emp.designation?.id ? String(emp.designation.id) : '',
      employmentType: emp.employmentType || 'FULL_TIME',
      workLocation: emp.workLocation || '',
      reportingManagerId: emp.reportingManagerId ? String(emp.reportingManagerId) : '',
      status: emp.status || 'ACTIVE',
    });
    setModalMode('edit');
  };

  const openView = (emp) => {
    setSelected(emp);
    setModalMode('view');
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const payload = {
        employeeCode: form.employeeCode,
        firstName: form.firstName,
        lastName: form.lastName,
        email: form.email,
        phone: form.phone,
        address: form.address || null,
        city: form.city || null,
        state: form.state || null,
        postalCode: form.postalCode || null,
        country: form.country || null,
        emergencyContactName: form.emergencyContactName || null,
        emergencyContactPhone: form.emergencyContactPhone || null,
        dateOfBirth: form.dateOfBirth || null,
        joiningDate: form.joiningDate,
        exitDate: form.exitDate || null,
        department: form.departmentId ? { id: Number(form.departmentId) } : null,
        designation: form.designationId ? { id: Number(form.designationId) } : null,
        employmentType: form.employmentType,
        workLocation: form.workLocation || null,
        reportingManagerId: form.reportingManagerId ? Number(form.reportingManagerId) : null,
        status: form.status,
      };
      if (modalMode === 'create') {
        await hrmsApi.createEmployee(payload);
        notify('Employee created successfully', 'success');
      } else {
        await hrmsApi.updateEmployee(selected.id, payload);
        notify('Employee updated successfully', 'success');
      }
      setModalMode(null);
      await Promise.all([loadEmployees(page), loadMeta()]);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handleToggleActive = async (emp) => {
    try {
      if (emp.active) {
        await hrmsApi.deactivateEmployee(emp.id);
        notify(`Deactivated ${emp.employeeCode}`, 'info');
      } else {
        await hrmsApi.activateEmployee(emp.id);
        notify(`Activated ${emp.employeeCode}`, 'success');
      }
      await Promise.all([loadEmployees(page), loadMeta()]);
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const handleStatusChange = async (id, nextStatus) => {
    try {
      const updated = await hrmsApi.updateEmployeeStatus(id, nextStatus);
      setSelected(updated);
      notify(`Updated status to ${nextStatus}`, 'success');
      await Promise.all([loadEmployees(page), loadMeta()]);
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const handleDelete = async (emp) => {
    if (!window.confirm(`Delete employee ${emp.employeeCode} (${fullName(emp)})?`)) return;
    try {
      await hrmsApi.deleteEmployee(emp.id);
      notify(`Deleted ${emp.employeeCode}`, 'success');
      await Promise.all([loadEmployees(page), loadMeta()]);
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    setPage(0);
    loadEmployees(0);
  };

  return (
    <div className="card">
      <div className="section-header">
        <h2 className="section-title">Employees ({pageData.totalElements || 0})</h2>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          <Plus size={15} /> Add Employee
        </button>
      </div>

      <form className="toolbar" onSubmit={handleSearchSubmit}>
        <input
          className="input input-sm"
          style={{ minWidth: 230 }}
          placeholder="Search code, name, email, dept..."
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
        />
        <select
          className="select input-sm"
          value={deptFilter}
          onChange={(e) => setDeptFilter(e.target.value)}
        >
          <option value="">All Departments</option>
          {departments.map((d) => (
            <option key={d.id} value={d.id}>{d.name}</option>
          ))}
        </select>
        <select
          className="select input-sm"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="">All Statuses</option>
          {STATUS_OPTIONS.map((s) => (
            <option key={s} value={s}>{s}</option>
          ))}
        </select>
        <select
          className="select input-sm"
          value={activeFilter}
          onChange={(e) => setActiveFilter(e.target.value)}
        >
          <option value="">Active &amp; Inactive</option>
          <option value="true">Active Only</option>
          <option value="false">Inactive Only</option>
        </select>
        <select
          className="select input-sm"
          value={`${sortBy}:${sortDir}`}
          onChange={(e) => {
            const [sb, sd] = e.target.value.split(':');
            setSortBy(sb);
            setSortDir(sd);
          }}
        >
          <option value="id:asc">Sort: ID Asc</option>
          <option value="id:desc">Sort: ID Desc</option>
          <option value="firstName:asc">Sort: Name A-Z</option>
          <option value="joiningDate:desc">Sort: Newest Joining</option>
        </select>
        <button type="submit" className="btn btn-secondary">
          <Search size={14} /> Search
        </button>
      </form>

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Name</th>
              <th>Email &amp; Phone</th>
              <th>Department</th>
              <th>Designation</th>
              <th>Joining Date</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr><td colSpan={8} className="empty-state">Loading employees...</td></tr>
            ) : pageData.content.length === 0 ? (
              <tr><td colSpan={8} className="empty-state">No employees found</td></tr>
            ) : (
              pageData.content.map((emp) => (
                <tr key={emp.id}>
                  <td><strong>{emp.employeeCode}</strong></td>
                  <td>
                    <div><strong>{fullName(emp)}</strong></div>
                    <div style={{ fontSize: 11, color: '#64748b' }}>{emp.employmentType}</div>
                  </td>
                  <td>
                    <div>{emp.email}</div>
                    <div style={{ fontSize: 12, color: '#64748b' }}>{emp.phone}</div>
                  </td>
                  <td>{emp.department?.name || '-'}</td>
                  <td>{emp.designation?.title || '-'}</td>
                  <td>{emp.joiningDate || '-'}</td>
                  <td><StatusBadge value={emp.status} /></td>
                  <td>
                    <div className="actions-cell">
                      <button type="button" className="btn btn-ghost btn-sm" onClick={() => openView(emp)} title="View">
                        <Eye size={14} />
                      </button>
                      <button type="button" className="btn btn-ghost btn-sm" onClick={() => openEdit(emp)} title="Edit">
                        <Edit3 size={14} />
                      </button>
                      <button
                        type="button"
                        className="btn btn-ghost btn-sm"
                        onClick={() => handleToggleActive(emp)}
                        title={emp.active ? 'Deactivate' : 'Activate'}
                      >
                        {emp.active ? <UserX size={14} color="#d97706" /> : <UserCheck size={14} color="#059669" />}
                      </button>
                      <button type="button" className="btn btn-ghost btn-sm" onClick={() => handleDelete(emp)} title="Delete">
                        <Trash2 size={14} color="#dc2626" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <div className="pagination">
        <span>
          Page {(pageData.number || 0) + 1} of {Math.max(pageData.totalPages || 1, 1)}
        </span>
        <div className="actions-cell">
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            disabled={page <= 0}
            onClick={() => setPage((p) => p - 1)}
          >
            Previous
          </button>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            disabled={page + 1 >= (pageData.totalPages || 1)}
            onClick={() => setPage((p) => p + 1)}
          >
            Next
          </button>
        </div>
      </div>

      {(modalMode === 'create' || modalMode === 'edit') && (
        <Modal
          title={modalMode === 'create' ? 'Create Employee' : `Edit ${selected.employeeCode}`}
          onClose={() => setModalMode(null)}
          maxWidth={780}
          footer={(
            <>
              <button type="button" className="btn btn-secondary" onClick={() => setModalMode(null)}>Cancel</button>
              <button type="submit" form="employee-form" className="btn btn-primary" disabled={submitting}>
                {submitting ? 'Saving...' : 'Save Employee'}
              </button>
            </>
          )}
        >
          <form id="employee-form" onSubmit={handleSave} className="form-grid">
            <div className="field">
              <label>Employee Code *</label>
              <input className="input" required value={form.employeeCode} onChange={(e) => setForm({ ...form, employeeCode: e.target.value })} />
            </div>
            <div className="field">
              <label>First Name *</label>
              <input className="input" required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} />
            </div>
            <div className="field">
              <label>Last Name *</label>
              <input className="input" required value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
            </div>
            <div className="field">
              <label>Email *</label>
              <input type="email" className="input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            </div>
            <div className="field">
              <label>Phone *</label>
              <input className="input" required value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            </div>
            <div className="field">
              <label>Joining Date *</label>
              <input type="date" className="input" required value={form.joiningDate} onChange={(e) => setForm({ ...form, joiningDate: e.target.value })} />
            </div>
            <div className="field">
              <label>Date of Birth</label>
              <input type="date" className="input" value={form.dateOfBirth} onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })} />
            </div>
            <div className="field">
              <label>Department</label>
              <select className="select" value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })}>
                <option value="">-- Select Department --</option>
                {departments.filter((d) => d.active).map((d) => (
                  <option key={d.id} value={d.id}>{d.name} ({d.code})</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Designation</label>
              <select className="select" value={form.designationId} onChange={(e) => setForm({ ...form, designationId: e.target.value })}>
                <option value="">-- Select Designation --</option>
                {designations.filter((g) => g.active).map((g) => (
                  <option key={g.id} value={g.id}>{g.title} ({g.code})</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Employment Type</label>
              <select className="select" value={form.employmentType} onChange={(e) => setForm({ ...form, employmentType: e.target.value })}>
                {EMPLOYMENT_TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
              </select>
            </div>
            <div className="field">
              <label>Status</label>
              <select className="select" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                {STATUS_OPTIONS.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>
            <div className="field">
              <label>Work Location</label>
              <input className="input" value={form.workLocation} onChange={(e) => setForm({ ...form, workLocation: e.target.value })} />
            </div>
            <div className="field">
              <label>Reporting Manager</label>
              <select className="select" value={form.reportingManagerId} onChange={(e) => setForm({ ...form, reportingManagerId: e.target.value })}>
                <option value="">-- None --</option>
                {allEmployees
                  .filter((e) => !selected || e.id !== selected.id)
                  .map((e) => (
                    <option key={e.id} value={e.id}>{e.employeeCode} — {fullName(e)}</option>
                  ))}
              </select>
            </div>
            <div className="field">
              <label>City</label>
              <input className="input" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
            </div>
            <div className="field">
              <label>State</label>
              <input className="input" value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} />
            </div>
            <div className="field">
              <label>Country</label>
              <input className="input" value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })} />
            </div>
            <div className="field">
              <label>Address</label>
              <input className="input" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
            </div>
            <div className="field">
              <label>Emergency Contact Name</label>
              <input className="input" value={form.emergencyContactName} onChange={(e) => setForm({ ...form, emergencyContactName: e.target.value })} />
            </div>
            <div className="field">
              <label>Emergency Contact Phone</label>
              <input className="input" value={form.emergencyContactPhone} onChange={(e) => setForm({ ...form, emergencyContactPhone: e.target.value })} />
            </div>
            <div className="field">
              <label>Exit Date</label>
              <input type="date" className="input" value={form.exitDate} onChange={(e) => setForm({ ...form, exitDate: e.target.value })} />
            </div>
          </form>
        </Modal>
      )}

      {modalMode === 'view' && selected && (
        <Modal
          title={`${selected.employeeCode} — ${fullName(selected)}`}
          onClose={() => setModalMode(null)}
          footer={<button type="button" className="btn btn-secondary" onClick={() => setModalMode(null)}>Close</button>}
        >
          <div className="form-grid">
            <div><strong>Email:</strong> {selected.email}</div>
            <div><strong>Phone:</strong> {selected.phone}</div>
            <div><strong>Department:</strong> {selected.department?.name || '-'}</div>
            <div><strong>Designation:</strong> {selected.designation?.title || '-'}</div>
            <div><strong>Joining Date:</strong> {selected.joiningDate}</div>
            <div><strong>Employment Type:</strong> {selected.employmentType}</div>
            <div><strong>Work Location:</strong> {selected.workLocation || '-'}</div>
            <div><strong>Active Flag:</strong> <StatusBadge value={selected.active} /></div>
            <div><strong>Address:</strong> {[selected.address, selected.city, selected.state, selected.country].filter(Boolean).join(', ') || '-'}</div>
            <div><strong>Emergency Contact:</strong> {selected.emergencyContactName || '-'} ({selected.emergencyContactPhone || '-'})</div>
          </div>
          <div className="field" style={{ maxWidth: 260, marginTop: 8 }}>
            <label>Change Status</label>
            <select
              className="select"
              value={selected.status}
              onChange={(e) => handleStatusChange(selected.id, e.target.value)}
            >
              {STATUS_OPTIONS.map((s) => <option key={s} value={s}>{s}</option>)}
            </select>
          </div>
        </Modal>
      )}
    </div>
  );
}

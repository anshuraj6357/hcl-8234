import { useState } from 'react';
import { useDispatch } from 'react-redux';
import { Edit3, Plus, Trash2 } from 'lucide-react';
import {
  useCreateDepartmentMutation,
  useCreateDesignationMutation,
  useDeleteDepartmentMutation,
  useDeleteDesignationMutation,
  useGetDepartmentsQuery,
  useGetDesignationsQuery,
  useUpdateDepartmentMutation,
  useUpdateDesignationMutation,
} from '../store/hrmsApiSlice';
import { extractApiError, showToast } from '../store/appSlice';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';

export default function OrganizationPage() {
  const dispatch = useDispatch();
  const [tab, setTab] = useState('departments');
  const [modal, setModal] = useState(null);
  const [form, setForm] = useState({});

  const { data: departments = [] } = useGetDepartmentsQuery();
  const { data: designations = [] } = useGetDesignationsQuery();

  const [createDepartment] = useCreateDepartmentMutation();
  const [updateDepartment] = useUpdateDepartmentMutation();
  const [deleteDepartment] = useDeleteDepartmentMutation();
  const [createDesignation] = useCreateDesignationMutation();
  const [updateDesignation] = useUpdateDesignationMutation();
  const [deleteDesignation] = useDeleteDesignationMutation();

  const openModal = (type, item = null) => {
    setModal({ type, item });
    if (type === 'departments') {
      setForm({
        code: item?.code || '',
        name: item?.name || '',
        description: item?.description || '',
        active: item?.active ?? true,
      });
    } else {
      setForm({
        code: item?.code || '',
        title: item?.title || '',
        level: item?.level || '',
        description: item?.description || '',
        active: item?.active ?? true,
      });
    }
  };

  const handleSave = async (e) => {
    e.preventDefault();
    try {
      if (modal.type === 'departments') {
        if (modal.item) {
          await updateDepartment({ id: modal.item.id, data: form }).unwrap();
          dispatch(showToast('Department updated', 'success'));
        } else {
          await createDepartment(form).unwrap();
          dispatch(showToast('Department created', 'success'));
        }
      } else if (modal.item) {
        await updateDesignation({ id: modal.item.id, data: form }).unwrap();
        dispatch(showToast('Designation updated', 'success'));
      } else {
        await createDesignation(form).unwrap();
        dispatch(showToast('Designation created', 'success'));
      }
      setModal(null);
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const handleDelete = async (type, id, label) => {
    if (!window.confirm(`Delete ${label}?`)) return;
    try {
      if (type === 'departments') await deleteDepartment(id).unwrap();
      else await deleteDesignation(id).unwrap();
      dispatch(showToast(`${label} deleted`, 'success'));
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  return (
    <div className="card">
      <div className="section-header">
        <div className="tabs" style={{ marginBottom: 0 }}>
          <button
            type="button"
            className={`tab-btn${tab === 'departments' ? ' active' : ''}`}
            onClick={() => setTab('departments')}
          >
            Departments ({departments.length})
          </button>
          <button
            type="button"
            className={`tab-btn${tab === 'designations' ? ' active' : ''}`}
            onClick={() => setTab('designations')}
          >
            Designations ({designations.length})
          </button>
        </div>

        <button type="button" className="btn btn-primary" onClick={() => openModal(tab)}>
          <Plus size={15} /> Add {tab === 'departments' ? 'Department' : 'Designation'}
        </button>
      </div>

      {tab === 'departments' ? (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Code</th>
                <th>Name</th>
                <th>Description</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {departments.length === 0 ? (
                <tr><td colSpan={6} className="empty-state">No departments yet</td></tr>
              ) : (
                departments.map((d) => (
                  <tr key={d.id}>
                    <td>{d.id}</td>
                    <td><strong>{d.code}</strong></td>
                    <td>{d.name}</td>
                    <td>{d.description || '-'}</td>
                    <td><StatusBadge value={d.active} /></td>
                    <td>
                      <div className="actions-cell">
                        <button type="button" className="btn btn-ghost btn-sm" onClick={() => openModal('departments', d)}>
                          <Edit3 size={14} />
                        </button>
                        <button type="button" className="btn btn-ghost btn-sm" onClick={() => handleDelete('departments', d.id, d.name)}>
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
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Code</th>
                <th>Title</th>
                <th>Level</th>
                <th>Description</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {designations.length === 0 ? (
                <tr><td colSpan={7} className="empty-state">No designations yet</td></tr>
              ) : (
                designations.map((g) => (
                  <tr key={g.id}>
                    <td>{g.id}</td>
                    <td><strong>{g.code}</strong></td>
                    <td>{g.title}</td>
                    <td>{g.level || '-'}</td>
                    <td>{g.description || '-'}</td>
                    <td><StatusBadge value={g.active} /></td>
                    <td>
                      <div className="actions-cell">
                        <button type="button" className="btn btn-ghost btn-sm" onClick={() => openModal('designations', g)}>
                          <Edit3 size={14} />
                        </button>
                        <button type="button" className="btn btn-ghost btn-sm" onClick={() => handleDelete('designations', g.id, g.title)}>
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
      )}

      {modal && (
        <Modal
          title={`${modal.item ? 'Edit' : 'Create'} ${modal.type === 'departments' ? 'Department' : 'Designation'}`}
          onClose={() => setModal(null)}
          maxWidth={520}
          footer={(
            <>
              <button type="button" className="btn btn-secondary" onClick={() => setModal(null)}>Cancel</button>
              <button type="submit" form="org-form" className="btn btn-primary">Save</button>
            </>
          )}
        >
          <form id="org-form" onSubmit={handleSave} className="form-grid">
            <div className="field">
              <label>Code *</label>
              <input className="input" required value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} />
            </div>
            {modal.type === 'departments' ? (
              <div className="field">
                <label>Name *</label>
                <input className="input" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
              </div>
            ) : (
              <>
                <div className="field">
                  <label>Title *</label>
                  <input className="input" required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
                </div>
                <div className="field">
                  <label>Level</label>
                  <input className="input" value={form.level} onChange={(e) => setForm({ ...form, level: e.target.value })} />
                </div>
              </>
            )}
            <div className="field">
              <label>Status</label>
              <select className="select" value={String(form.active)} onChange={(e) => setForm({ ...form, active: e.target.value === 'true' })}>
                <option value="true">Active</option>
                <option value="false">Inactive</option>
              </select>
            </div>
            <div className="field" style={{ gridColumn: '1 / -1' }}>
              <label>Description</label>
              <input className="input" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}

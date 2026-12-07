import { useEffect, useState } from 'react';
import { useDispatch } from 'react-redux';
import { Edit3, Layers, Plus, Power, Trash2 } from 'lucide-react';
import {
  useActivateSalaryComponentMutation,
  useActivateSalaryStructureMutation,
  useAddStructureComponentMutation,
  useAssignSalaryStructureMutation,
  useCreateSalaryComponentMutation,
  useCreateSalaryStructureMutation,
  useDeactivateSalaryComponentMutation,
  useDeactivateSalaryStructureMutation,
  useDeleteSalaryComponentMutation,
  useGetAllEmployeesQuery,
  useGetEmployeeActiveSalaryQuery,
  useGetEmployeeSalaryHistoryQuery,
  useGetSalaryComponentsQuery,
  useGetSalaryStructuresQuery,
  useRemoveStructureComponentMutation,
  useUpdateSalaryComponentMutation,
  useUpdateSalaryStructureMutation,
} from '../store/hrmsApiSlice';
import { extractApiError, showToast } from '../store/appSlice';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { formatCurrency, fullName, todayIsoDate } from '../utils/formatters';

export default function SalarySetupPage() {
  const dispatch = useDispatch();
  const [tab, setTab] = useState('components');

  const [compFilter, setCompFilter] = useState('ALL');
  const [compModal, setCompModal] = useState(null);
  const [compForm, setCompForm] = useState({});

  const [strModal, setStrModal] = useState(null);
  const [strForm, setStrForm] = useState({});
  const [strCompModalId, setStrCompModalId] = useState(null);
  const [attachCompId, setAttachCompId] = useState('');
  const [attachOverride, setAttachOverride] = useState('');

  const [assignEmpId, setAssignEmpId] = useState('');
  const [assignModal, setAssignModal] = useState(false);
  const [assignForm, setAssignForm] = useState({});

  const { data: components = [] } = useGetSalaryComponentsQuery(compFilter);
  const { data: structures = [] } = useGetSalaryStructuresQuery();
  const { data: employees = [] } = useGetAllEmployeesQuery();

  useEffect(() => {
    if (employees.length > 0) {
      setAssignEmpId((prev) => prev || String(employees[0].id));
    }
  }, [employees]);

  const activeAssignQ = useGetEmployeeActiveSalaryQuery(assignEmpId, { skip: !assignEmpId });
  const historyQ = useGetEmployeeSalaryHistoryQuery(assignEmpId, { skip: !assignEmpId });

  const activeAssign = assignEmpId && !activeAssignQ.isError ? activeAssignQ.data : null;
  const assignHistory = assignEmpId && !historyQ.isError ? (historyQ.data || []) : [];
  const strCompModal = structures.find((s) => s.id === strCompModalId) || null;

  const [createSalaryComponent] = useCreateSalaryComponentMutation();
  const [updateSalaryComponent] = useUpdateSalaryComponentMutation();
  const [deleteSalaryComponent] = useDeleteSalaryComponentMutation();
  const [activateSalaryComponent] = useActivateSalaryComponentMutation();
  const [deactivateSalaryComponent] = useDeactivateSalaryComponentMutation();

  const [createSalaryStructure] = useCreateSalaryStructureMutation();
  const [updateSalaryStructure] = useUpdateSalaryStructureMutation();
  const [addStructureComponent] = useAddStructureComponentMutation();
  const [removeStructureComponent] = useRemoveStructureComponentMutation();
  const [activateSalaryStructure] = useActivateSalaryStructureMutation();
  const [deactivateSalaryStructure] = useDeactivateSalaryStructureMutation();

  const [assignSalaryStructure] = useAssignSalaryStructureMutation();

  const openCompModal = (item = null) => {
    setCompModal(item || {});
    setCompForm({
      salaryComponent_Code: item?.salaryComponent_Code || '',
      salaryComponent_Name: item?.salaryComponent_Name || '',
      salaryComponent_Type: item?.salaryComponent_Type || 'EARNING',
      salaryComponent_CalculationType: item?.salaryComponent_CalculationType || 'PERCENTAGE',
      salaryComponent_Value: item?.salaryComponent_Value ?? '',
      active: item?.active ?? true,
    });
  };

  const saveComponent = async (e) => {
    e.preventDefault();
    try {
      const payload = { ...compForm, salaryComponent_Value: Number(compForm.salaryComponent_Value) };
      if (compModal.salaryComponent_Id) {
        await updateSalaryComponent({ id: compModal.salaryComponent_Id, data: payload }).unwrap();
        dispatch(showToast('Component updated', 'success'));
      } else {
        await createSalaryComponent(payload).unwrap();
        dispatch(showToast('Component created', 'success'));
      }
      setCompModal(null);
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const toggleComponentActive = async (c) => {
    try {
      if (c.active) await deactivateSalaryComponent(c.salaryComponent_Id).unwrap();
      else await activateSalaryComponent(c.salaryComponent_Id).unwrap();
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const deleteComponent = async (c) => {
    if (!window.confirm(`Delete component ${c.salaryComponent_Code}?`)) return;
    try {
      await deleteSalaryComponent(c.salaryComponent_Id).unwrap();
      dispatch(showToast('Component deleted', 'success'));
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const openStrModal = (item = null) => {
    setStrModal(item || {});
    setStrForm({
      code: item?.code || '',
      name: item?.name || '',
      description: item?.description || '',
      active: item?.active ?? true,
    });
  };

  const saveStructure = async (e) => {
    e.preventDefault();
    try {
      if (strModal.id) {
        await updateSalaryStructure({ id: strModal.id, data: strForm }).unwrap();
        dispatch(showToast('Structure updated', 'success'));
      } else {
        await createSalaryStructure(strForm).unwrap();
        dispatch(showToast('Structure created', 'success'));
      }
      setStrModal(null);
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const toggleStructureActive = async (s) => {
    try {
      if (s.active) await deactivateSalaryStructure(s.id).unwrap();
      else await activateSalaryStructure(s.id).unwrap();
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const attachComponent = async (e) => {
    e.preventDefault();
    if (!attachCompId || !strCompModal) return;
    try {
      await addStructureComponent({
        structureId: strCompModal.id,
        data: {
          salaryComponent: { salaryComponent_Id: Number(attachCompId) },
          overrideValue: attachOverride !== '' ? Number(attachOverride) : null,
        },
      }).unwrap();
      setAttachCompId('');
      setAttachOverride('');
      dispatch(showToast('Component attached to structure', 'success'));
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const detachComponent = async (componentId) => {
    if (!strCompModal) return;
    try {
      await removeStructureComponent({ structureId: strCompModal.id, componentId }).unwrap();
      dispatch(showToast('Component removed from structure', 'info'));
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const openAssignModal = () => {
    const activeStr = structures.find((s) => s.active);
    setAssignForm({
      employeeId: assignEmpId,
      salaryStructureId: activeStr?.id ? String(activeStr.id) : '',
      baseSalary: '60000',
      effectiveFrom: todayIsoDate(),
      effectiveTo: '',
      revisionReason: 'Initial Assignment',
    });
    setAssignModal(true);
  };

  const saveAssignment = async (e) => {
    e.preventDefault();
    try {
      await assignSalaryStructure({
        employeeId: Number(assignForm.employeeId),
        salaryStructure: { id: Number(assignForm.salaryStructureId) },
        baseSalary: Number(assignForm.baseSalary),
        effectiveFrom: assignForm.effectiveFrom,
        effectiveTo: assignForm.effectiveTo || null,
        revisionReason: assignForm.revisionReason || null,
      }).unwrap();
      dispatch(showToast('Salary structure assigned', 'success'));
      setAssignEmpId(String(assignForm.employeeId));
      setAssignModal(false);
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  return (
    <div className="card">
      <div className="tabs">
        <button type="button" className={`tab-btn${tab === 'components' ? ' active' : ''}`} onClick={() => setTab('components')}>
          Salary Components ({components.length})
        </button>
        <button type="button" className={`tab-btn${tab === 'structures' ? ' active' : ''}`} onClick={() => setTab('structures')}>
          Salary Structures ({structures.length})
        </button>
        <button type="button" className={`tab-btn${tab === 'assignments' ? ' active' : ''}`} onClick={() => setTab('assignments')}>
          Employee Assignments
        </button>
      </div>

      {tab === 'components' && (
        <>
          <div className="section-header">
            <div className="toolbar" style={{ marginBottom: 0 }}>
              <select className="select input-sm" value={compFilter} onChange={(e) => setCompFilter(e.target.value)}>
                <option value="ALL">All Types</option>
                <option value="EARNING">EARNING</option>
                <option value="DEDUCTION">DEDUCTION</option>
              </select>
            </div>
            <button type="button" className="btn btn-primary" onClick={() => openCompModal()}>
              <Plus size={15} /> Add Component
            </button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Name</th>
                  <th>Type</th>
                  <th>Calculation</th>
                  <th>Value</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {components.length === 0 ? (
                  <tr><td colSpan={7} className="empty-state">No salary components configured</td></tr>
                ) : (
                  components.map((c) => (
                    <tr key={c.salaryComponent_Id}>
                      <td><strong>{c.salaryComponent_Code}</strong></td>
                      <td>{c.salaryComponent_Name}</td>
                      <td><StatusBadge value={c.salaryComponent_Type} /></td>
                      <td>{c.salaryComponent_CalculationType}</td>
                      <td className="num">
                        {c.salaryComponent_CalculationType === 'PERCENTAGE'
                          ? `${c.salaryComponent_Value}%`
                          : formatCurrency(c.salaryComponent_Value)}
                      </td>
                      <td><StatusBadge value={c.active} /></td>
                      <td>
                        <div className="actions-cell">
                          <button type="button" className="btn btn-ghost btn-sm" onClick={() => openCompModal(c)} title="Edit"><Edit3 size={14} /></button>
                          <button type="button" className="btn btn-ghost btn-sm" onClick={() => toggleComponentActive(c)} title="Toggle Active"><Power size={14} /></button>
                          <button type="button" className="btn btn-ghost btn-sm" onClick={() => deleteComponent(c)} title="Delete"><Trash2 size={14} color="#dc2626" /></button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {tab === 'structures' && (
        <>
          <div className="section-header">
            <h3 className="section-title">Configured Structures</h3>
            <button type="button" className="btn btn-primary" onClick={() => openStrModal()}>
              <Plus size={15} /> Create Structure
            </button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Name</th>
                  <th>Components</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {structures.length === 0 ? (
                  <tr><td colSpan={5} className="empty-state">No salary structures yet</td></tr>
                ) : (
                  structures.map((s) => (
                    <tr key={s.id}>
                      <td><strong>{s.code}</strong></td>
                      <td>
                        <div><strong>{s.name}</strong></div>
                        <div style={{ fontSize: 12, color: '#64748b' }}>{s.description || ''}</div>
                      </td>
                      <td>
                        {(s.components || []).length === 0 ? (
                          <span className="badge badge-warning">0 components</span>
                        ) : (
                          <span>
                            {s.components.map((c) => c.salaryComponent?.salaryComponent_Code).join(', ')}
                          </span>
                        )}
                      </td>
                      <td><StatusBadge value={s.active} /></td>
                      <td>
                        <div className="actions-cell">
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setStrCompModalId(s.id)}>
                            <Layers size={13} /> Components ({(s.components || []).length})
                          </button>
                          <button type="button" className="btn btn-ghost btn-sm" onClick={() => openStrModal(s)}><Edit3 size={14} /></button>
                          <button type="button" className="btn btn-ghost btn-sm" onClick={() => toggleStructureActive(s)}><Power size={14} /></button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {tab === 'assignments' && (
        <>
          <div className="section-header">
            <div className="toolbar" style={{ marginBottom: 0 }}>
              <select className="select input-sm" value={assignEmpId} onChange={(e) => setAssignEmpId(e.target.value)}>
                <option value="">-- Select Employee --</option>
                {employees.map((e) => (
                  <option key={e.id} value={e.id}>{e.employeeCode} — {fullName(e)}</option>
                ))}
              </select>
            </div>
            <button type="button" className="btn btn-primary" onClick={openAssignModal} disabled={!assignEmpId}>
              <Plus size={15} /> Assign / Revise Salary
            </button>
          </div>

          {activeAssign ? (
            <div className="alert alert-info" style={{ marginBottom: 16 }}>
              <strong>Active Assignment (Rev #{activeAssign.revisionNumber}):</strong>{' '}
              Structure <strong>{activeAssign.salaryStructure?.name}</strong> · Base Salary{' '}
              <strong>{formatCurrency(activeAssign.baseSalary)}</strong> · Effective from{' '}
              <strong>{activeAssign.effectiveFrom}</strong>
            </div>
          ) : (
            <div className="alert alert-warning" style={{ marginBottom: 16 }}>
              No active salary assignment found for this employee.
            </div>
          )}

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Rev #</th>
                  <th>Structure</th>
                  <th>Base Salary</th>
                  <th>Effective From</th>
                  <th>Effective To</th>
                  <th>Reason</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {assignHistory.length === 0 ? (
                  <tr><td colSpan={7} className="empty-state">No salary revision history</td></tr>
                ) : (
                  assignHistory.map((a) => (
                    <tr key={a.id}>
                      <td><strong>#{a.revisionNumber}</strong></td>
                      <td>{a.salaryStructure?.name} ({a.salaryStructure?.code})</td>
                      <td className="num">{formatCurrency(a.baseSalary)}</td>
                      <td>{a.effectiveFrom}</td>
                      <td>{a.effectiveTo || 'Ongoing'}</td>
                      <td>{a.revisionReason || '-'}</td>
                      <td><StatusBadge value={a.active} /></td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {compModal && (
        <Modal
          title={compModal.salaryComponent_Id ? 'Edit Salary Component' : 'Create Salary Component'}
          onClose={() => setCompModal(null)}
          maxWidth={540}
          footer={(
            <>
              <button type="button" className="btn btn-secondary" onClick={() => setCompModal(null)}>Cancel</button>
              <button type="submit" form="comp-form" className="btn btn-primary">Save</button>
            </>
          )}
        >
          <form id="comp-form" onSubmit={saveComponent} className="form-grid">
            <div className="field">
              <label>Code *</label>
              <input className="input" required value={compForm.salaryComponent_Code} onChange={(e) => setCompForm({ ...compForm, salaryComponent_Code: e.target.value })} placeholder="e.g. BASIC, HRA, PF" />
            </div>
            <div className="field">
              <label>Name *</label>
              <input className="input" required value={compForm.salaryComponent_Name} onChange={(e) => setCompForm({ ...compForm, salaryComponent_Name: e.target.value })} />
            </div>
            <div className="field">
              <label>Type *</label>
              <select className="select" value={compForm.salaryComponent_Type} onChange={(e) => setCompForm({ ...compForm, salaryComponent_Type: e.target.value })}>
                <option value="EARNING">EARNING</option>
                <option value="DEDUCTION">DEDUCTION</option>
              </select>
            </div>
            <div className="field">
              <label>Calculation Type *</label>
              <select className="select" value={compForm.salaryComponent_CalculationType} onChange={(e) => setCompForm({ ...compForm, salaryComponent_CalculationType: e.target.value })}>
                <option value="PERCENTAGE">PERCENTAGE</option>
                <option value="FIXED">FIXED</option>
              </select>
            </div>
            <div className="field">
              <label>Value *</label>
              <input type="number" step="0.01" min="0" className="input" required value={compForm.salaryComponent_Value} onChange={(e) => setCompForm({ ...compForm, salaryComponent_Value: e.target.value })} />
            </div>
          </form>
        </Modal>
      )}

      {strModal && (
        <Modal
          title={strModal.id ? 'Edit Salary Structure' : 'Create Salary Structure'}
          onClose={() => setStrModal(null)}
          maxWidth={520}
          footer={(
            <>
              <button type="button" className="btn btn-secondary" onClick={() => setStrModal(null)}>Cancel</button>
              <button type="submit" form="str-form" className="btn btn-primary">Save</button>
            </>
          )}
        >
          <form id="str-form" onSubmit={saveStructure} className="form-grid">
            <div className="field">
              <label>Code *</label>
              <input className="input" required value={strForm.code} onChange={(e) => setStrForm({ ...strForm, code: e.target.value })} />
            </div>
            <div className="field">
              <label>Name *</label>
              <input className="input" required value={strForm.name} onChange={(e) => setStrForm({ ...strForm, name: e.target.value })} />
            </div>
            <div className="field" style={{ gridColumn: '1 / -1' }}>
              <label>Description</label>
              <input className="input" value={strForm.description} onChange={(e) => setStrForm({ ...strForm, description: e.target.value })} />
            </div>
          </form>
        </Modal>
      )}

      {strCompModal && (
        <Modal
          title={`Structure Components — ${strCompModal.name}`}
          onClose={() => setStrCompModalId(null)}
          footer={<button type="button" className="btn btn-secondary" onClick={() => setStrCompModalId(null)}>Done</button>}
        >
          <form onSubmit={attachComponent} className="toolbar">
            <select className="select input-sm" style={{ flex: 1 }} value={attachCompId} onChange={(e) => setAttachCompId(e.target.value)} required>
              <option value="">-- Select Component to Add --</option>
              {components.filter((c) => c.active).map((c) => (
                <option key={c.salaryComponent_Id} value={c.salaryComponent_Id}>
                  {c.salaryComponent_Code} — {c.salaryComponent_Name} ({c.salaryComponent_Type} / {c.salaryComponent_CalculationType} {c.salaryComponent_Value})
                </option>
              ))}
            </select>
            <input
              type="number"
              step="0.01"
              className="input input-sm"
              placeholder="Override value (optional)"
              value={attachOverride}
              onChange={(e) => setAttachOverride(e.target.value)}
            />
            <button type="submit" className="btn btn-primary">Add</button>
          </form>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Name</th>
                  <th>Type</th>
                  <th>Effective Value</th>
                  <th>Remove</th>
                </tr>
              </thead>
              <tbody>
                {(strCompModal.components || []).length === 0 ? (
                  <tr><td colSpan={5} className="empty-state">No components attached yet</td></tr>
                ) : (
                  strCompModal.components.map((item) => {
                    const c = item.salaryComponent;
                    const val = item.overrideValue ?? c?.salaryComponent_Value;
                    return (
                      <tr key={item.id}>
                        <td><strong>{c?.salaryComponent_Code}</strong></td>
                        <td>{c?.salaryComponent_Name}</td>
                        <td><StatusBadge value={c?.salaryComponent_Type} /></td>
                        <td className="num">
                          {c?.salaryComponent_CalculationType === 'PERCENTAGE' ? `${val}%` : formatCurrency(val)}
                        </td>
                        <td>
                          <button type="button" className="btn btn-ghost btn-sm" onClick={() => detachComponent(c.salaryComponent_Id)}>
                            <Trash2 size={14} color="#dc2626" />
                          </button>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
        </Modal>
      )}

      {assignModal && (
        <Modal
          title="Assign / Revise Employee Salary"
          onClose={() => setAssignModal(false)}
          maxWidth={560}
          footer={(
            <>
              <button type="button" className="btn btn-secondary" onClick={() => setAssignModal(false)}>Cancel</button>
              <button type="submit" form="assign-form" className="btn btn-primary">Assign Salary</button>
            </>
          )}
        >
          <form id="assign-form" onSubmit={saveAssignment} className="form-grid">
            <div className="field">
              <label>Employee *</label>
              <select className="select" required value={assignForm.employeeId} onChange={(e) => setAssignForm({ ...assignForm, employeeId: e.target.value })}>
                {employees.map((e) => (
                  <option key={e.id} value={e.id}>{e.employeeCode} — {fullName(e)}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Salary Structure *</label>
              <select className="select" required value={assignForm.salaryStructureId} onChange={(e) => setAssignForm({ ...assignForm, salaryStructureId: e.target.value })}>
                <option value="">-- Select Structure --</option>
                {structures.filter((s) => s.active).map((s) => (
                  <option key={s.id} value={s.id}>{s.name} ({(s.components || []).length} components)</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Monthly Base Salary *</label>
              <input type="number" step="0.01" min="1" className="input" required value={assignForm.baseSalary} onChange={(e) => setAssignForm({ ...assignForm, baseSalary: e.target.value })} />
            </div>
            <div className="field">
              <label>Effective From *</label>
              <input type="date" className="input" required value={assignForm.effectiveFrom} onChange={(e) => setAssignForm({ ...assignForm, effectiveFrom: e.target.value })} />
            </div>
            <div className="field">
              <label>Effective To (optional)</label>
              <input type="date" className="input" value={assignForm.effectiveTo} onChange={(e) => setAssignForm({ ...assignForm, effectiveTo: e.target.value })} />
            </div>
            <div className="field">
              <label>Revision Reason</label>
              <input className="input" value={assignForm.revisionReason} onChange={(e) => setAssignForm({ ...assignForm, revisionReason: e.target.value })} />
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}

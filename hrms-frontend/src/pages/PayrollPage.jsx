import { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { Download, Eye, FileText, Play, RefreshCw } from 'lucide-react';
import {
  downloadSalarySlipPdfThunk,
  useGeneratePayrollMutation,
  useGenerateSalarySlipMutation,
  useGetAllEmployeesQuery,
  useGetMonthlyPayrollsQuery,
  useLazyGetPayrollAuditLogsQuery,
  useLazyGetSalarySlipsByEmployeeQuery,
  useRecalculatePayrollMutation,
  useUpdateSlipPaymentStatusMutation,
} from '../store/hrmsApiSlice';
import { extractApiError, showToast } from '../store/appSlice';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { formatCurrency, formatDateTime, fullName } from '../utils/formatters';

export default function PayrollPage() {
  const dispatch = useDispatch();
  const role = useSelector((state) => state.app.role);
  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [genEmpId, setGenEmpId] = useState('');
  const [genRemarks, setGenRemarks] = useState('');
  const [slipsByPayroll, setSlipsByPayroll] = useState({});

  const [detailModal, setDetailModal] = useState(null);
  const [recalcReason, setRecalcReason] = useState('Attendance correction');
  const [paymentModal, setPaymentModal] = useState(null);
  const [paymentStatus, setPaymentStatus] = useState('PAID');
  const [paymentRef, setPaymentRef] = useState('');

  const { data: employees = [] } = useGetAllEmployeesQuery();
  const payrollQ = useGetMonthlyPayrollsQuery({ year, month });
  const payrolls = payrollQ.data || [];

  const [fetchSlips] = useLazyGetSalarySlipsByEmployeeQuery();
  const [fetchAuditLogs] = useLazyGetPayrollAuditLogsQuery();
  const [generatePayroll] = useGeneratePayrollMutation();
  const [recalculatePayroll] = useRecalculatePayrollMutation();
  const [generateSalarySlip] = useGenerateSalarySlipMutation();
  const [updateSlipPaymentStatus] = useUpdateSlipPaymentStatusMutation();

  useEffect(() => {
    if (employees.length > 0) {
      setGenEmpId((prev) => prev || String(employees[0].id));
    }
  }, [employees]);

  const loadSlipsForPayrolls = async (list) => {
    const empIds = [...new Set((list || []).map((p) => p.employeeId))];
    const slipMap = {};
    await Promise.all(
      empIds.map(async (eid) => {
        try {
          const slips = await fetchSlips(eid).unwrap();
          (slips || []).forEach((s) => {
            slipMap[s.payrollRecordId] = s;
          });
        } catch {
          // ignore missing slips
        }
      }),
    );
    setSlipsByPayroll(slipMap);
  };

  useEffect(() => {
    if (payrolls.length > 0) {
      loadSlipsForPayrolls(payrolls);
    } else {
      setSlipsByPayroll({});
    }
  }, [payrolls]);

  const handleGeneratePayroll = async (e) => {
    e.preventDefault();
    if (!genEmpId) return dispatch(showToast('Select an employee', 'error'));
    try {
      await generatePayroll({
        employeeId: genEmpId,
        year,
        month,
        processedBy: role,
        remarks: genRemarks || undefined,
      }).unwrap();
      dispatch(showToast('Monthly payroll generated successfully', 'success'));
      setGenRemarks('');
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const openDetails = async (payroll) => {
    try {
      const logs = await fetchAuditLogs(payroll.id).unwrap();
      setDetailModal({ payroll, auditLogs: logs || [] });
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const handleRecalculate = async () => {
    if (!detailModal) return;
    try {
      const updated = await recalculatePayroll({
        id: detailModal.payroll.id,
        reason: recalcReason,
      }).unwrap();
      const logs = await fetchAuditLogs(updated.id).unwrap();
      setDetailModal({ payroll: updated, auditLogs: logs || [] });
      dispatch(showToast(`Payroll recalculated (v${updated.version})`, 'success'));
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const handleGenerateSlip = async (payrollId) => {
    try {
      const slip = await generateSalarySlip(payrollId).unwrap();
      dispatch(showToast(`Generated ${slip.slipNumber}`, 'success'));
      await loadSlipsForPayrolls(payrolls);
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  const handleDownloadPdf = async (slip) => {
    try {
      await dispatch(
        downloadSalarySlipPdfThunk({ slipId: slip.id, slipNumber: slip.slipNumber }),
      ).unwrap();
      dispatch(showToast(`Downloaded ${slip.slipNumber}.pdf`, 'success'));
    } catch (err) {
      dispatch(showToast(String(err), 'error'));
    }
  };

  const handleSavePayment = async (e) => {
    e.preventDefault();
    try {
      await updateSlipPaymentStatus({
        id: paymentModal.id,
        paymentStatus,
        paymentReference: paymentRef,
      }).unwrap();
      dispatch(showToast('Payment status updated', 'success'));
      setPaymentModal(null);
      await loadSlipsForPayrolls(payrolls);
    } catch (err) {
      dispatch(showToast(extractApiError(err), 'error'));
    }
  };

  return (
    <>
      <div className="card">
        <div className="section-header">
          <h2 className="section-title">Generate Monthly Payroll</h2>
        </div>
        <form onSubmit={handleGeneratePayroll} className="form-grid" style={{ alignItems: 'end' }}>
          <div className="field">
            <label>Employee</label>
            <select className="select" value={genEmpId} onChange={(e) => setGenEmpId(e.target.value)} required>
              <option value="">-- Select Employee --</option>
              {employees.map((e) => (
                <option key={e.id} value={e.id}>{e.employeeCode} — {fullName(e)}</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Year</label>
            <input type="number" className="input" value={year} onChange={(e) => setYear(Number(e.target.value))} required />
          </div>
          <div className="field">
            <label>Month</label>
            <input type="number" min={1} max={12} className="input" value={month} onChange={(e) => setMonth(Number(e.target.value))} required />
          </div>
          <div className="field">
            <label>Remarks</label>
            <input className="input" placeholder="Optional payroll note" value={genRemarks} onChange={(e) => setGenRemarks(e.target.value)} />
          </div>
          <div className="actions-cell" style={{ paddingBottom: 2 }}>
            <button type="submit" className="btn btn-primary">
              <Play size={14} /> Run Payroll
            </button>
            <button type="button" className="btn btn-secondary" onClick={() => payrollQ.refetch()}>
              <RefreshCw size={14} /> Load Period
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div className="section-header">
          <h2 className="section-title">Payroll Register ({year}-{String(month).padStart(2, '0')})</h2>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Employee</th>
                <th>Payable Days</th>
                <th>Base Gross</th>
                <th>Prorated Gross</th>
                <th>Total Deductions</th>
                <th>Net Salary</th>
                <th>Payroll Status</th>
                <th>Salary Slip</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {payrolls.length === 0 ? (
                <tr><td colSpan={9} className="empty-state">No payroll records for {year}-{String(month).padStart(2, '0')}</td></tr>
              ) : (
                payrolls.map((p) => {
                  const slip = slipsByPayroll[p.id];
                  return (
                    <tr key={p.id}>
                      <td>
                        <div><strong>{p.employeeName || `#${p.employeeId}`}</strong></div>
                        <div style={{ fontSize: 11, color: '#64748b' }}>{p.employeeCode} · v{p.version}</div>
                      </td>
                      <td className="num">{p.payableDays} / {p.totalDaysInMonth}</td>
                      <td className="num">{formatCurrency(p.baseGrossSalary)}</td>
                      <td className="num">{formatCurrency(p.proratedGrossSalary)}</td>
                      <td className="num">{formatCurrency(p.totalDeductions)}</td>
                      <td className="num" style={{ color: '#059669' }}>{formatCurrency(p.netSalary)}</td>
                      <td><StatusBadge value={p.status} /></td>
                      <td>
                        {slip ? (
                          <div className="actions-cell">
                            <StatusBadge value={slip.paymentStatus} />
                            <button
                              type="button"
                              className="btn btn-ghost btn-sm"
                              onClick={() => {
                                setPaymentModal(slip);
                                setPaymentStatus(slip.paymentStatus);
                                setPaymentRef(slip.paymentReference || '');
                              }}
                              title="Update Payment Status"
                            >
                              Update
                            </button>
                          </div>
                        ) : (
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleGenerateSlip(p.id)}>
                            <FileText size={13} /> Generate Slip
                          </button>
                        )}
                      </td>
                      <td>
                        <div className="actions-cell">
                          <button type="button" className="btn btn-ghost btn-sm" onClick={() => openDetails(p)} title="Breakdown & Audit">
                            <Eye size={14} /> Details
                          </button>
                          {slip && (
                            <button type="button" className="btn btn-primary btn-sm" onClick={() => handleDownloadPdf(slip)}>
                              <Download size={13} /> PDF
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {detailModal && (
        <Modal
          title={`Payroll Breakdown — ${detailModal.payroll.employeeCode} (${detailModal.payroll.payrollYear}-${String(detailModal.payroll.payrollMonth).padStart(2, '0')})`}
          onClose={() => setDetailModal(null)}
          maxWidth={780}
          footer={<button type="button" className="btn btn-secondary" onClick={() => setDetailModal(null)}>Close</button>}
        >
          <div className="kpi-grid">
            <div className="card" style={{ padding: 12 }}>
              <div className="kpi-label">Base Gross</div>
              <div className="kpi-value" style={{ fontSize: 18 }}>{formatCurrency(detailModal.payroll.baseGrossSalary)}</div>
            </div>
            <div className="card" style={{ padding: 12 }}>
              <div className="kpi-label">Attendance Deductions</div>
              <div className="kpi-value" style={{ fontSize: 18 }}>
                {formatCurrency(
                  Number(detailModal.payroll.unpaidLeaveDeduction || 0)
                  + Number(detailModal.payroll.halfDayDeduction || 0)
                  + Number(detailModal.payroll.absentDeduction || 0),
                )}
              </div>
            </div>
            <div className="card" style={{ padding: 12 }}>
              <div className="kpi-label">Component Deductions</div>
              <div className="kpi-value" style={{ fontSize: 18 }}>{formatCurrency(detailModal.payroll.componentDeductions)}</div>
            </div>
            <div className="card" style={{ padding: 12 }}>
              <div className="kpi-label">Net Salary</div>
              <div className="kpi-value" style={{ fontSize: 18, color: '#059669' }}>{formatCurrency(detailModal.payroll.netSalary)}</div>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Component</th>
                  <th>Type</th>
                  <th>Rule</th>
                  <th>Amount</th>
                </tr>
              </thead>
              <tbody>
                {(detailModal.payroll.lineItems || []).map((li) => (
                  <tr key={li.id}>
                    <td><strong>{li.componentCode}</strong></td>
                    <td>{li.componentName}</td>
                    <td><StatusBadge value={li.componentType} /></td>
                    <td>{li.calculationType === 'PERCENTAGE' ? `${li.configuredValue}%` : formatCurrency(li.configuredValue)}</td>
                    <td className="num">{formatCurrency(li.calculatedAmount)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {detailModal.payroll.status !== 'PAID' && (
            <div className="toolbar" style={{ marginBottom: 0 }}>
              <input
                className="input input-sm"
                style={{ flex: 1 }}
                value={recalcReason}
                onChange={(e) => setRecalcReason(e.target.value)}
                placeholder="Recalculation reason"
              />
              <button type="button" className="btn btn-primary" onClick={handleRecalculate}>
                <RefreshCw size={14} /> Recalculate ({role})
              </button>
            </div>
          )}

          <div>
            <h4 style={{ margin: '6px 0 8px' }}>Audit History</h4>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>When</th>
                    <th>Action</th>
                    <th>By</th>
                    <th>Prev Net</th>
                    <th>New Net</th>
                    <th>Reason</th>
                  </tr>
                </thead>
                <tbody>
                  {detailModal.auditLogs.map((log) => (
                    <tr key={log.id}>
                      <td>{formatDateTime(log.performedAt)}</td>
                      <td><strong>{log.action}</strong></td>
                      <td>{log.performedBy}</td>
                      <td className="num">{log.previousNetSalary != null ? formatCurrency(log.previousNetSalary) : '-'}</td>
                      <td className="num">{formatCurrency(log.newNetSalary)}</td>
                      <td>{log.reason || '-'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </Modal>
      )}

      {paymentModal && (
        <Modal
          title={`Update Payment — ${paymentModal.slipNumber} (Role: ${role})`}
          onClose={() => setPaymentModal(null)}
          maxWidth={480}
          footer={(
            <>
              <button type="button" className="btn btn-secondary" onClick={() => setPaymentModal(null)}>Cancel</button>
              <button type="submit" form="pay-form" className="btn btn-primary">Save Payment</button>
            </>
          )}
        >
          <form id="pay-form" onSubmit={handleSavePayment} className="form-grid">
            <div className="field">
              <label>Payment Status</label>
              <select className="select" value={paymentStatus} onChange={(e) => setPaymentStatus(e.target.value)}>
                <option value="PENDING">PENDING</option>
                <option value="PROCESSING">PROCESSING</option>
                <option value="PAID">PAID</option>
                <option value="FAILED">FAILED</option>
              </select>
            </div>
            <div className="field">
              <label>Payment Reference</label>
              <input className="input" placeholder="e.g. NEFT-202612-001" value={paymentRef} onChange={(e) => setPaymentRef(e.target.value)} />
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}

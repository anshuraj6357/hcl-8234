package salary.example.salary.service.impl;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import salary.example.salary.entity.*;
import salary.example.salary.exception.BadRequestException;
import salary.example.salary.exception.DuplicateResourceException;
import salary.example.salary.exception.ForbiddenException;
import salary.example.salary.exception.ResourceNotFoundException;
import salary.example.salary.repository.PayrollAuditLogRepository;
import salary.example.salary.repository.PayrollRecordRepository;
import salary.example.salary.repository.SalarySlipRepository;
import salary.example.salary.service.SalarySlipService;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class SalarySlipServiceImpl implements SalarySlipService {

    private static final Set<String> AUTHORIZED_ROLES = Set.of("HR", "ADMIN");

    private final SalarySlipRepository slipRepository;
    private final PayrollRecordRepository payrollRepository;
    private final PayrollAuditLogRepository auditLogRepository;

    @Override
    public SalarySlip generateSlip(Long payrollRecordId) {
        if (slipRepository.existsByPayrollRecordId(payrollRecordId)) {
            throw new DuplicateResourceException(
                    "Salary slip already generated for payroll record ID: " + payrollRecordId);
        }

        PayrollRecord payroll = payrollRepository.findById(payrollRecordId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payroll record not found with ID: " + payrollRecordId));

        if (payroll.getStatus() == PayrollStatus.CANCELLED) {
            throw new BadRequestException("Cannot generate salary slip for cancelled payroll");
        }

        SalarySlip slip = new SalarySlip();
        slip.setSlipNumber(String.format("SLIP-%04d%02d-%05d",
                payroll.getPayrollYear(), payroll.getPayrollMonth(), payroll.getId()));
        slip.setPayrollRecordId(payroll.getId());
        slip.setEmployeeId(payroll.getEmployeeId());
        slip.setEmployeeCode(payroll.getEmployeeCode());
        slip.setEmployeeName(payroll.getEmployeeName());
        slip.setPayrollYear(payroll.getPayrollYear());
        slip.setPayrollMonth(payroll.getPayrollMonth());
        slip.setGrossSalary(payroll.getProratedGrossSalary());
        slip.setTotalDeductions(payroll.getTotalDeductions());
        slip.setNetSalary(payroll.getNetSalary());
        slip.setPaymentStatus(payroll.getStatus() == PayrollStatus.PAID
                ? PaymentStatus.PAID
                : PaymentStatus.PENDING);

        return slipRepository.save(slip);
    }

    @Override
    @Transactional(readOnly = true)
    public SalarySlip getSlipById(Long id) {
        return slipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salary slip not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalarySlip> getSlipsByEmployee(Long employeeId) {
        return slipRepository.findByEmployeeIdOrderByPayrollYearDescPayrollMonthDesc(employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public SalarySlip getMonthlySlip(Long employeeId, int year, int month) {
        return slipRepository.findByEmployeeIdAndPayrollYearAndPayrollMonth(employeeId, year, month)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary slip not found for employee " + employeeId + " for " + year + "-" + month));
    }

    @Override
    public SalarySlip updatePaymentStatus(
            Long id, PaymentStatus paymentStatus, String paymentReference, String userRole) {
        if (userRole == null || !AUTHORIZED_ROLES.contains(userRole.trim().toUpperCase())) {
            throw new ForbiddenException("Payment status update requires HR or ADMIN role in X-User-Role header");
        }
        if (paymentStatus == null) {
            throw new BadRequestException("Payment status is required");
        }

        SalarySlip slip = getSlipById(id);
        slip.setPaymentStatus(paymentStatus);
        slip.setPaymentReference(paymentReference);
        if (paymentStatus == PaymentStatus.PAID) {
            slip.setPaidAt(LocalDateTime.now());
            payrollRepository.findById(slip.getPayrollRecordId()).ifPresent(payroll -> {
                payroll.setStatus(PayrollStatus.PAID);
                payrollRepository.save(payroll);
            });
        }

        PayrollAuditLog audit = new PayrollAuditLog();
        audit.setPayrollRecordId(slip.getPayrollRecordId());
        audit.setAction("PAYMENT_" + paymentStatus.name());
        audit.setPreviousNetSalary(slip.getNetSalary());
        audit.setNewNetSalary(slip.getNetSalary());
        audit.setPerformedBy(userRole.trim().toUpperCase());
        audit.setReason(paymentReference != null ? "Ref: " + paymentReference : "Payment status updated");
        auditLogRepository.save(audit);

        return slipRepository.save(slip);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generateSlipPdf(Long id) {
        SalarySlip slip = getSlipById(id);
        PayrollRecord payroll = payrollRepository.findById(slip.getPayrollRecordId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payroll record not found with ID: " + slip.getPayrollRecordId()));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.DARK_GRAY);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.BLACK);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);

            Paragraph title = new Paragraph("HRMS PAYSLIP", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    String.format("Slip No: %s  |  Period: %04d-%02d",
                            slip.getSlipNumber(), slip.getPayrollYear(), slip.getPayrollMonth()),
                    normalFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(14f);
            document.add(subtitle);

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(12f);
            addCell(infoTable, "Employee Name: " + nullSafe(payroll.getEmployeeName()), normalFont);
            addCell(infoTable, "Employee Code: " + nullSafe(payroll.getEmployeeCode()), normalFont);
            addCell(infoTable, "Salary Structure: " + nullSafe(payroll.getStructureName()), normalFont);
            addCell(infoTable, "Payment Status: " + slip.getPaymentStatus().name(), normalFont);
            addCell(infoTable, "Payable Days: " + payroll.getPayableDays() + " / " + payroll.getTotalDaysInMonth(), normalFont);
            addCell(infoTable, "Unpaid Leaves / Absents: " + payroll.getUnpaidLeaves() + " / " + payroll.getAbsentDays(), normalFont);
            document.add(infoTable);

            Paragraph breakdownHeader = new Paragraph("Salary Component Breakdown", sectionFont);
            breakdownHeader.setSpacingAfter(6f);
            document.add(breakdownHeader);

            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{2f, 3f, 2f, 2f});
            addHeaderCell(table, "Code", boldFont);
            addHeaderCell(table, "Component", boldFont);
            addHeaderCell(table, "Type", boldFont);
            addHeaderCell(table, "Amount", boldFont);

            for (PayrollLineItem item : payroll.getLineItems()) {
                addCell(table, item.getComponentCode(), normalFont);
                addCell(table, item.getComponentName(), normalFont);
                addCell(table, item.getComponentType(), normalFont);
                addCell(table, item.getCalculatedAmount().toPlainString(), normalFont);
            }

            if (payroll.getUnpaidLeaveDeduction().signum() > 0) {
                addCell(table, "UNPAID_LEAVE", normalFont);
                addCell(table, "Unpaid Leave Deduction", normalFont);
                addCell(table, "DEDUCTION", normalFont);
                addCell(table, payroll.getUnpaidLeaveDeduction().toPlainString(), normalFont);
            }
            if (payroll.getHalfDayDeduction().signum() > 0) {
                addCell(table, "HALF_DAY", normalFont);
                addCell(table, "Half-Day Deduction", normalFont);
                addCell(table, "DEDUCTION", normalFont);
                addCell(table, payroll.getHalfDayDeduction().toPlainString(), normalFont);
            }
            if (payroll.getAbsentDeduction().signum() > 0) {
                addCell(table, "ABSENT", normalFont);
                addCell(table, "Absent Deduction", normalFont);
                addCell(table, "DEDUCTION", normalFont);
                addCell(table, payroll.getAbsentDeduction().toPlainString(), normalFont);
            }
            table.setSpacingAfter(14f);
            document.add(table);

            PdfPTable summary = new PdfPTable(2);
            summary.setWidthPercentage(100);
            addCell(summary, "Base Gross Salary: " + payroll.getBaseGrossSalary().toPlainString(), boldFont);
            addCell(summary, "Prorated Gross Salary: " + payroll.getProratedGrossSalary().toPlainString(), boldFont);
            addCell(summary, "Total Deductions: " + payroll.getTotalDeductions().toPlainString(), boldFont);
            addCell(summary, "Net Payable Salary: " + payroll.getNetSalary().toPlainString(), boldFont);
            document.add(summary);

            document.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate PDF salary slip", ex);
        }
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(230, 235, 240));
        cell.setPadding(6f);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5f);
        table.addCell(cell);
    }

    private String nullSafe(String value) {
        return value != null ? value : "-";
    }
}

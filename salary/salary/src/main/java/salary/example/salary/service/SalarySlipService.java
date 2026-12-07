package salary.example.salary.service;

import salary.example.salary.entity.PaymentStatus;
import salary.example.salary.entity.SalarySlip;

import java.util.List;

public interface SalarySlipService {

    SalarySlip generateSlip(Long payrollRecordId);

    SalarySlip getSlipById(Long id);

    List<SalarySlip> getSlipsByEmployee(Long employeeId);

    SalarySlip getMonthlySlip(Long employeeId, int year, int month);

    SalarySlip updatePaymentStatus(
            Long id, PaymentStatus paymentStatus, String paymentReference, String userRole);

    byte[] generateSlipPdf(Long id);
}

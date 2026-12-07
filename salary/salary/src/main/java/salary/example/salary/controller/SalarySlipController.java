package salary.example.salary.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import salary.example.salary.entity.PaymentStatus;
import salary.example.salary.entity.SalarySlip;
import salary.example.salary.service.SalarySlipService;

import java.util.List;

@RestController
@RequestMapping("/api/salary-slips")
@RequiredArgsConstructor
public class SalarySlipController {

    private final SalarySlipService slipService;

    @PostMapping("/generate/{payrollRecordId}")
    public ResponseEntity<SalarySlip> generate(@PathVariable Long payrollRecordId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(slipService.generateSlip(payrollRecordId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SalarySlip> getById(@PathVariable Long id) {
        return ResponseEntity.ok(slipService.getSlipById(id));
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<SalarySlip>> getByEmployee(@PathVariable Long employeeId) {
        return ResponseEntity.ok(slipService.getSlipsByEmployee(employeeId));
    }

    @GetMapping("/employee/{employeeId}/monthly")
    public ResponseEntity<SalarySlip> getMonthly(
            @PathVariable Long employeeId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(slipService.getMonthlySlip(employeeId, year, month));
    }

    @PatchMapping("/{id}/payment-status")
    public ResponseEntity<SalarySlip> updatePaymentStatus(
            @PathVariable Long id,
            @RequestParam PaymentStatus paymentStatus,
            @RequestParam(required = false) String paymentReference,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        return ResponseEntity.ok(
                slipService.updatePaymentStatus(id, paymentStatus, paymentReference, userRole));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        SalarySlip slip = slipService.getSlipById(id);
        byte[] pdfBytes = slipService.generateSlipPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + slip.getSlipNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}

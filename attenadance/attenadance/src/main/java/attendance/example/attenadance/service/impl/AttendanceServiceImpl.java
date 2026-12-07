package attendance.example.attenadance.service.impl;

import attendance.example.attenadance.client.EmployeeClient;
import attendance.example.attenadance.config.AttendanceProperties;
import attendance.example.attenadance.entity.Attendance;
import attendance.example.attenadance.entity.AttendanceStatus;
import attendance.example.attenadance.entity.LeaveType;
import attendance.example.attenadance.entity.MonthlyAttendanceSummary;
import attendance.example.attenadance.exception.BadRequestException;
import attendance.example.attenadance.exception.DuplicateResourceException;
import attendance.example.attenadance.exception.ForbiddenException;
import attendance.example.attenadance.exception.ResourceNotFoundException;
import attendance.example.attenadance.repository.AttendanceRepository;
import attendance.example.attenadance.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class AttendanceServiceImpl implements AttendanceService {

    private static final Set<String> AUTHORIZED_ROLES = Set.of("HR", "ADMIN");

    private final AttendanceRepository attendanceRepository;
    private final EmployeeClient employeeClient;
    private final AttendanceProperties properties;

    @Override
    public Attendance checkIn(Attendance request) {
        if (request == null || request.getEmployeeId() == null) {
            throw new BadRequestException("Employee ID is required for check-in");
        }
        employeeClient.getAndValidateEmployee(request.getEmployeeId(), true);

        LocalDateTime checkInTime = request.getCheckInTime() != null
                ? request.getCheckInTime()
                : LocalDateTime.now();
        LocalDate attendanceDate = request.getAttendanceDate() != null
                ? request.getAttendanceDate()
                : checkInTime.toLocalDate();

        if (!checkInTime.toLocalDate().equals(attendanceDate)) {
            throw new BadRequestException("Check-in date must match attendance date");
        }

        attendanceRepository.findByEmployeeIdAndAttendanceDate(request.getEmployeeId(), attendanceDate)
                .ifPresent(existing -> {
                    if (existing.getCheckInTime() != null) {
                        throw new DuplicateResourceException(
                                "Employee has already checked in for date: " + attendanceDate);
                    }
                    throw new DuplicateResourceException(
                            "Attendance record already exists for employee "
                                    + request.getEmployeeId() + " on " + attendanceDate);
                });

        Attendance attendance = new Attendance();
        attendance.setEmployeeId(request.getEmployeeId());
        attendance.setAttendanceDate(attendanceDate);
        attendance.setCheckInTime(checkInTime);
        attendance.setStatus(AttendanceStatus.PRESENT);
        attendance.setLeaveType(LeaveType.NONE);
        attendance.setManualEntry(false);
        attendance.setRemarks(request.getRemarks());
        applyLateCalculation(attendance, checkInTime);
        attendance.setWorkingHours(BigDecimal.ZERO);

        return attendanceRepository.save(attendance);
    }

    @Override
    public Attendance checkOut(Attendance request) {
        if (request == null || request.getEmployeeId() == null) {
            throw new BadRequestException("Employee ID is required for check-out");
        }
        employeeClient.getAndValidateEmployee(request.getEmployeeId(), false);

        LocalDateTime checkOutTime = request.getCheckOutTime() != null
                ? request.getCheckOutTime()
                : LocalDateTime.now();
        LocalDate attendanceDate = request.getAttendanceDate() != null
                ? request.getAttendanceDate()
                : checkOutTime.toLocalDate();

        Attendance existing = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(request.getEmployeeId(), attendanceDate)
                .orElseThrow(() -> new BadRequestException(
                        "Cannot check out without an existing check-in for date: " + attendanceDate));

        if (existing.getCheckInTime() == null) {
            throw new BadRequestException("Cannot check out before check-in");
        }
        if (existing.getCheckOutTime() != null) {
            throw new DuplicateResourceException("Employee has already checked out for date: " + attendanceDate);
        }
        if (checkOutTime.isBefore(existing.getCheckInTime())) {
            throw new BadRequestException("Check-out time cannot be before check-in time");
        }

        existing.setCheckOutTime(checkOutTime);
        BigDecimal workedHours = calculateWorkingHours(existing.getCheckInTime(), checkOutTime);
        existing.setWorkingHours(workedHours);

        if (workedHours.compareTo(properties.getHalfDayThresholdHours()) < 0) {
            existing.setStatus(AttendanceStatus.HALF_DAY);
        } else {
            existing.setStatus(AttendanceStatus.PRESENT);
        }
        if (request.getRemarks() != null && !request.getRemarks().isBlank()) {
            existing.setRemarks(request.getRemarks());
        }

        return attendanceRepository.save(existing);
    }

    @Override
    public Attendance markManualAttendance(Attendance attendance, String userRole) {
        requireHrOrAdmin(userRole);
        if (attendance.getEmployeeId() == null || attendance.getAttendanceDate() == null) {
            throw new BadRequestException("Employee ID and attendance date are required");
        }
        employeeClient.getAndValidateEmployee(attendance.getEmployeeId(), false);

        if (attendanceRepository.existsByEmployeeIdAndAttendanceDate(
                attendance.getEmployeeId(), attendance.getAttendanceDate())) {
            throw new DuplicateResourceException(
                    "Attendance already exists for employee "
                            + attendance.getEmployeeId() + " on " + attendance.getAttendanceDate());
        }

        validateAndNormalizeRecord(attendance);
        attendance.setManualEntry(true);
        if (attendance.getMarkedBy() == null || attendance.getMarkedBy().isBlank()) {
            attendance.setMarkedBy(userRole.trim().toUpperCase());
        }

        return attendanceRepository.save(attendance);
    }

    @Override
    public Attendance updateAttendance(Long id, Attendance updated) {
        Attendance existing = getAttendanceById(id);

        Long targetEmployeeId = updated.getEmployeeId() != null
                ? updated.getEmployeeId() : existing.getEmployeeId();
        LocalDate targetDate = updated.getAttendanceDate() != null
                ? updated.getAttendanceDate() : existing.getAttendanceDate();

        if (!targetEmployeeId.equals(existing.getEmployeeId())) {
            employeeClient.getAndValidateEmployee(targetEmployeeId, false);
        }

        attendanceRepository.findByEmployeeIdAndAttendanceDate(targetEmployeeId, targetDate)
                .ifPresent(found -> {
                    if (!found.getId().equals(id)) {
                        throw new DuplicateResourceException(
                                "Attendance already exists for employee " + targetEmployeeId + " on " + targetDate);
                    }
                });

        existing.setEmployeeId(targetEmployeeId);
        existing.setAttendanceDate(targetDate);
        existing.setCheckInTime(updated.getCheckInTime());
        existing.setCheckOutTime(updated.getCheckOutTime());
        if (updated.getStatus() != null) {
            existing.setStatus(updated.getStatus());
        }
        existing.setLeaveType(updated.getLeaveType() != null ? updated.getLeaveType() : LeaveType.NONE);
        existing.setRemarks(updated.getRemarks());
        existing.setMarkedBy(updated.getMarkedBy());

        validateAndNormalizeRecord(existing);
        return attendanceRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Attendance getAttendanceById(Long id) {
        return attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Attendance> getAllAttendance(Pageable pageable) {
        return attendanceRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Attendance> getEmployeeAttendanceHistory(Long employeeId, Pageable pageable) {
        return attendanceRepository.findByEmployeeIdOrderByAttendanceDateDesc(employeeId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> getEmployeeAttendanceByRange(Long employeeId, LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BadRequestException("End date cannot be before start date");
        }
        return attendanceRepository.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                employeeId, startDate, endDate);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> getDailyAttendance(LocalDate date) {
        return attendanceRepository.findByAttendanceDateOrderByEmployeeIdAsc(date);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Attendance> getMonthlyAttendance(int year, int month, Long employeeId) {
        YearMonth ym = parseYearMonth(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        if (employeeId != null) {
            return attendanceRepository.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                    employeeId, start, end);
        }
        return attendanceRepository.findByAttendanceDateBetweenOrderByAttendanceDateAscEmployeeIdAsc(start, end);
    }

    @Override
    @Transactional(readOnly = true)
    public MonthlyAttendanceSummary getMonthlySummary(Long employeeId, int year, int month) {
        employeeClient.getAndValidateEmployee(employeeId, false);
        YearMonth ym = parseYearMonth(year, month);
        List<Attendance> records = attendanceRepository
                .findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                        employeeId, ym.atDay(1), ym.atEndOfMonth());

        int presentDays = 0;
        int absentDays = 0;
        int halfDays = 0;
        int paidLeaves = 0;
        int unpaidLeaves = 0;
        int holidays = 0;
        int weekOffs = 0;
        int lateDays = 0;
        BigDecimal totalWorkingHours = BigDecimal.ZERO;

        for (Attendance record : records) {
            switch (record.getStatus()) {
                case PRESENT -> presentDays++;
                case ABSENT -> absentDays++;
                case HALF_DAY -> halfDays++;
                case LEAVE -> {
                    if (record.getLeaveType() == LeaveType.UNPAID_LEAVE) {
                        unpaidLeaves++;
                    } else {
                        paidLeaves++;
                    }
                }
                case HOLIDAY -> holidays++;
                case WEEK_OFF -> weekOffs++;
            }
            if (Boolean.TRUE.equals(record.getLateArrival())) {
                lateDays++;
            }
            if (record.getWorkingHours() != null) {
                totalWorkingHours = totalWorkingHours.add(record.getWorkingHours());
            }
        }

        // Payable days = full paid days (present + paid leaves + holidays + week offs) + 0.5 * half days
        BigDecimal payableDays = BigDecimal.valueOf(presentDays + paidLeaves + holidays + weekOffs)
                .add(BigDecimal.valueOf(halfDays).multiply(new BigDecimal("0.5")));

        return new MonthlyAttendanceSummary(
                employeeId,
                year,
                month,
                ym.lengthOfMonth(),
                presentDays,
                absentDays,
                halfDays,
                paidLeaves,
                unpaidLeaves,
                holidays,
                weekOffs,
                lateDays,
                totalWorkingHours.setScale(2, RoundingMode.HALF_UP),
                payableDays.setScale(2, RoundingMode.HALF_UP)
        );
    }

    @Override
    public void deleteAttendance(Long id, String userRole) {
        requireHrOrAdmin(userRole);
        Attendance existing = getAttendanceById(id);
        attendanceRepository.delete(existing);
    }

    private void validateAndNormalizeRecord(Attendance attendance) {
        if (attendance.getStatus() == null) {
            throw new BadRequestException("Attendance status is required");
        }
        if (attendance.getStatus() == AttendanceStatus.LEAVE) {
            if (attendance.getLeaveType() == null || attendance.getLeaveType() == LeaveType.NONE) {
                attendance.setLeaveType(LeaveType.PAID_LEAVE);
            }
        } else {
            attendance.setLeaveType(LeaveType.NONE);
        }

        if (attendance.getCheckOutTime() != null && attendance.getCheckInTime() == null) {
            throw new BadRequestException("Check-out time cannot be set without check-in time");
        }
        if (attendance.getCheckInTime() != null && attendance.getCheckOutTime() != null
                && attendance.getCheckOutTime().isBefore(attendance.getCheckInTime())) {
            throw new BadRequestException("Check-out time cannot be before check-in time");
        }

        if (attendance.getCheckInTime() != null) {
            applyLateCalculation(attendance, attendance.getCheckInTime());
        } else {
            attendance.setLateArrival(false);
            attendance.setLateMinutes(0);
        }

        if (attendance.getCheckInTime() != null && attendance.getCheckOutTime() != null) {
            attendance.setWorkingHours(calculateWorkingHours(
                    attendance.getCheckInTime(), attendance.getCheckOutTime()));
        } else if (attendance.getWorkingHours() == null) {
            attendance.setWorkingHours(BigDecimal.ZERO);
        }
    }

    private void applyLateCalculation(Attendance attendance, LocalDateTime checkInTime) {
        LocalTime checkInLocal = checkInTime.toLocalTime();
        LocalTime graceCutoff = properties.getOfficeStartTime().plusMinutes(properties.getGraceMinutes());
        if (checkInLocal.isAfter(graceCutoff)) {
            attendance.setLateArrival(true);
            int lateMins = (int) Duration.between(properties.getOfficeStartTime(), checkInLocal).toMinutes();
            attendance.setLateMinutes(Math.max(lateMins, 0));
        } else {
            attendance.setLateArrival(false);
            attendance.setLateMinutes(0);
        }
    }

    private BigDecimal calculateWorkingHours(LocalDateTime checkIn, LocalDateTime checkOut) {
        long minutes = Duration.between(checkIn, checkOut).toMinutes();
        return BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    private YearMonth parseYearMonth(int year, int month) {
        if (year < 2000 || year > 2100 || month < 1 || month > 12) {
            throw new BadRequestException("Invalid year or month: " + year + "-" + month);
        }
        return YearMonth.of(year, month);
    }

    private void requireHrOrAdmin(String userRole) {
        if (userRole == null || !AUTHORIZED_ROLES.contains(userRole.trim().toUpperCase())) {
            throw new ForbiddenException("Operation requires HR or ADMIN role in X-User-Role header");
        }
    }
}

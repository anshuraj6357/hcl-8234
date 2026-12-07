package attendance.example.attenadance.service;

import attendance.example.attenadance.entity.Attendance;
import attendance.example.attenadance.entity.MonthlyAttendanceSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

    Attendance checkIn(Attendance request);

    Attendance checkOut(Attendance request);

    Attendance markManualAttendance(Attendance attendance, String userRole);

    Attendance updateAttendance(Long id, Attendance attendance);

    Attendance getAttendanceById(Long id);

    Page<Attendance> getAllAttendance(Pageable pageable);

    Page<Attendance> getEmployeeAttendanceHistory(Long employeeId, Pageable pageable);

    List<Attendance> getEmployeeAttendanceByRange(Long employeeId, LocalDate startDate, LocalDate endDate);

    List<Attendance> getDailyAttendance(LocalDate date);

    List<Attendance> getMonthlyAttendance(int year, int month, Long employeeId);

    MonthlyAttendanceSummary getMonthlySummary(Long employeeId, int year, int month);

    void deleteAttendance(Long id, String userRole);
}

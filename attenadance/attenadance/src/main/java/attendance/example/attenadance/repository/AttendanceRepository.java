package attendance.example.attenadance.repository;

import attendance.example.attenadance.entity.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);

    boolean existsByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);

    Page<Attendance> findByEmployeeIdOrderByAttendanceDateDesc(Long employeeId, Pageable pageable);

    List<Attendance> findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            Long employeeId, LocalDate startDate, LocalDate endDate);

    List<Attendance> findByAttendanceDateOrderByEmployeeIdAsc(LocalDate attendanceDate);

    List<Attendance> findByAttendanceDateBetweenOrderByAttendanceDateAscEmployeeIdAsc(
            LocalDate startDate, LocalDate endDate);
}

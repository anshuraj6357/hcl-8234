CREATE DATABASE IF NOT EXISTS employeedb;
CREATE DATABASE IF NOT EXISTS attendancedb;
CREATE DATABASE IF NOT EXISTS salarydb;

GRANT ALL PRIVILEGES ON employeedb.* TO 'hrmsuser'@'%';
GRANT ALL PRIVILEGES ON attendancedb.* TO 'hrmsuser'@'%';
GRANT ALL PRIVILEGES ON salarydb.* TO 'hrmsuser'@'%';
FLUSH PRIVILEGES;

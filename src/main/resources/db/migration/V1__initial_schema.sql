CREATE TABLE roles (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(30) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_roles_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE users (
  id BIGINT NOT NULL AUTO_INCREMENT,
  active BIT(1) NOT NULL,
  created_at DATETIME(6) DEFAULT NULL,
  email VARCHAR(100) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  password VARCHAR(255) NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_role (role_id),
  CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE departments (
  id BIGINT NOT NULL AUTO_INCREMENT,
  created_at DATETIME(6) NOT NULL,
  description VARCHAR(500) DEFAULT NULL,
  name VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_departments_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE doctors (
  id BIGINT NOT NULL AUTO_INCREMENT,
  available BIT(1) NOT NULL,
  bio VARCHAR(1000) DEFAULT NULL,
  consultation_fee DOUBLE DEFAULT NULL,
  experience_years INT DEFAULT NULL,
  joining_date DATE DEFAULT NULL,
  qualification VARCHAR(100) DEFAULT NULL,
  specialization VARCHAR(150) NOT NULL,
  department_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_doctors_user (user_id),
  KEY idx_doctors_department (department_id),
  CONSTRAINT fk_doctors_user FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT fk_doctors_department FOREIGN KEY (department_id) REFERENCES departments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE patients (
  id BIGINT NOT NULL AUTO_INCREMENT,
  address VARCHAR(500) DEFAULT NULL,
  blood_group VARCHAR(20) DEFAULT NULL,
  date_of_birth DATE DEFAULT NULL,
  gender VARCHAR(15) DEFAULT NULL,
  phone VARCHAR(20) DEFAULT NULL,
  user_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_patients_user (user_id),
  CONSTRAINT fk_patients_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE doctor_availability (
  id BIGINT NOT NULL AUTO_INCREMENT,
  active BIT(1) NOT NULL,
  appointment_duration_minutes INT NOT NULL,
  day_of_week ENUM('FRIDAY','MONDAY','SATURDAY','SUNDAY','THURSDAY','TUESDAY','WEDNESDAY') NOT NULL,
  end_time TIME NOT NULL,
  start_time TIME NOT NULL,
  doctor_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_doctor_availability_doctor (doctor_id),
  CONSTRAINT fk_doctor_availability_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE doctor_breaks (
  id BIGINT NOT NULL AUTO_INCREMENT,
  end_time TIME NOT NULL,
  reason VARCHAR(200) DEFAULT NULL,
  start_time TIME NOT NULL,
  doctor_id BIGINT NOT NULL,
  day_of_week ENUM('FRIDAY','MONDAY','SATURDAY','SUNDAY','THURSDAY','TUESDAY','WEDNESDAY') NOT NULL,
  PRIMARY KEY (id),
  KEY idx_doctor_breaks_doctor (doctor_id),
  CONSTRAINT fk_doctor_breaks_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE appointments (
  id BIGINT NOT NULL AUTO_INCREMENT,
  appointment_date_time DATETIME(6) NOT NULL,
  created_at DATETIME(6) DEFAULT NULL,
  reason VARCHAR(1000) DEFAULT NULL,
  status ENUM('CANCELLED','COMPLETED','CONFIRMED','PENDING','REJECTED') NOT NULL,
  doctor_id BIGINT NOT NULL,
  patient_id BIGINT NOT NULL,
  appointment_duration_minutes INT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_appointments_doctor (doctor_id),
  KEY idx_appointments_patient (patient_id),
  CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
  CONSTRAINT fk_appointments_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE consultations (
  id BIGINT NOT NULL AUTO_INCREMENT,
  consultation_date DATETIME(6) DEFAULT NULL,
  diagnosis VARCHAR(2000) DEFAULT NULL,
  notes VARCHAR(2000) DEFAULT NULL,
  prescription VARCHAR(2000) DEFAULT NULL,
  appointment_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_consultations_appointment (appointment_id),
  CONSTRAINT fk_consultations_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE audit_logs (
  id BIGINT NOT NULL AUTO_INCREMENT,
  action VARCHAR(100) NOT NULL,
  created_at DATETIME(6) DEFAULT NULL,
  description VARCHAR(1000) DEFAULT NULL,
  entity_id BIGINT DEFAULT NULL,
  entity_type VARCHAR(50) DEFAULT NULL,
  user_id BIGINT DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_audit_logs_user (user_id),
  CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE notifications (
  id BIGINT NOT NULL AUTO_INCREMENT,
  created_at DATETIME(6) DEFAULT NULL,
  is_read BIT(1) NOT NULL,
  message VARCHAR(1000) NOT NULL,
  title VARCHAR(200) NOT NULL,
  type VARCHAR(30) NOT NULL,
  user_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_notifications_user (user_id),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

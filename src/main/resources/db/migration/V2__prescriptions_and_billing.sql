CREATE TABLE IF NOT EXISTS prescriptions (
  id BIGINT NOT NULL AUTO_INCREMENT,
  created_at DATETIME(6) NOT NULL,
  dosage VARCHAR(100) NOT NULL,
  duration_days INT NOT NULL,
  instructions VARCHAR(500) DEFAULT NULL,
  medicine_name VARCHAR(150) NOT NULL,
  consultation_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_prescriptions_consultation (consultation_id),
  CONSTRAINT fk_prescriptions_consultation FOREIGN KEY (consultation_id) REFERENCES consultations (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS invoices (
  id BIGINT NOT NULL AUTO_INCREMENT,
  amount DECIMAL(10,2) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  currency VARCHAR(3) NOT NULL,
  status ENUM('PAID','UNPAID') NOT NULL,
  appointment_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_invoices_appointment (appointment_id),
  CONSTRAINT fk_invoices_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS payments (
  id BIGINT NOT NULL AUTO_INCREMENT,
  amount DECIMAL(10,2) NOT NULL,
  method VARCHAR(30) NOT NULL,
  paid_at DATETIME(6) NOT NULL,
  status VARCHAR(20) NOT NULL,
  invoice_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_payments_invoice (invoice_id),
  CONSTRAINT fk_payments_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

package com.medicare.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.medicare.entity.Appointment;
import com.medicare.entity.AppointmentStatus;
import com.medicare.repository.AppointmentRepository;
import com.medicare.repository.NotificationRepository;

@Service
public class AppointmentReminderService {
    private static final String TITLE = "Appointment reminder";
    private final AppointmentRepository appointmentRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;

    public AppointmentReminderService(AppointmentRepository appointmentRepository,
            NotificationRepository notificationRepository, NotificationService notificationService) {
        this.appointmentRepository = appointmentRepository;
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "0 0 * * * *", zone = "${medicare.app.time-zone:Asia/Kolkata}")
    @Transactional
    public void notifyAppointmentsOneDayAhead() {
        LocalDateTime start = LocalDateTime.now().plusHours(24);
        LocalDateTime end = start.plusHours(1);
        List<Appointment> upcoming = appointmentRepository.findByAppointmentDateTimeBetweenAndStatusIn(
                start, end, List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED));
        for (Appointment appointment : upcoming) {
            String message = "Appointment " + appointment.getId() + " is scheduled for "
                    + appointment.getAppointmentDateTime();
            notifyOnce(appointment.getPatient().getUser().getId(), message);
            notifyOnce(appointment.getDoctor().getUser().getId(), message);
        }
    }

    private void notifyOnce(Long userId, String message) {
        if (!notificationRepository.existsByUserIdAndTitleAndMessage(userId, TITLE, message)) {
            notificationService.createForUser(userId, TITLE, message, "REMINDER");
        }
    }
}

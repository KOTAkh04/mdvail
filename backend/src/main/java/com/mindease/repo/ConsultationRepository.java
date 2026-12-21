package com.mindease.repo;

import com.mindease.domain.Consultation;
import com.mindease.domain.ConsultationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {
    List<Consultation> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<Consultation> findByTherapistIdOrderByCreatedAtDesc(Long therapistId);
    List<Consultation> findByPatientIdAndTherapistIdOrderByCreatedAtDesc(Long patientId, Long therapistId);
    List<Consultation> findByOrganizationId(Long organizationId);
    long countByStatus(ConsultationStatus status);
    long countByFromCheckInIdIsNotNull();
    long countByPatientIdAndStatusIn(Long patientId, java.util.Collection<ConsultationStatus> statuses);
}

package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.OtpPurpose;
import com.sufi.getkiver.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

	Optional<OtpVerification> findTopByPhoneAndPurposeOrderByCreatedAtDesc(String phone, OtpPurpose purpose);

	long countByPhoneAndCreatedAtAfter(String phone, LocalDateTime createdAt);

	long countByRequestIpAndCreatedAtAfter(String requestIp, LocalDateTime createdAt);

	List<OtpVerification> findByPhoneAndPurposeAndVerifiedTrue(String phone, OtpPurpose purpose);
}

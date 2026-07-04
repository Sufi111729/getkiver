package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.MobileVerificationRequest;
import com.sufi.getkiver.entity.MobileVerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MobileVerificationRequestRepository extends JpaRepository<MobileVerificationRequest, Long> {

	Optional<MobileVerificationRequest> findByVerificationCode(String verificationCode);

	Optional<MobileVerificationRequest> findTopByPhoneNumberOrderByCreatedAtDesc(String phoneNumber);

	List<MobileVerificationRequest> findByStatusInOrderByCreatedAtDesc(Collection<MobileVerificationStatus> statuses);

	boolean existsByPhoneNumberAndStatusInAndExpiresAtAfter(String phoneNumber, Collection<MobileVerificationStatus> statuses, LocalDateTime expiresAt);
}

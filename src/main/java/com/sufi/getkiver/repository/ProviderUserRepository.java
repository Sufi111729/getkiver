package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.ProviderUserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProviderUserRepository extends JpaRepository<ProviderUser, Long> {

	Optional<ProviderUser> findByPhone(String phone);

	Optional<ProviderUser> findFirstByRole(ProviderUserRole role);
}

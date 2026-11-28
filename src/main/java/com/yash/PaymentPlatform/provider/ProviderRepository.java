package com.yash.paymentplatform.provider;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderRepository extends JpaRepository<Provider, Long> {
Provider findFirstByStatusOrderByIdAsc(ProviderStatus status);
List<Provider> findByStatusOrderByIdAsc(ProviderStatus status);

}

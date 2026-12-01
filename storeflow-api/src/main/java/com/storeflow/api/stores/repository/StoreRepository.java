package com.storeflow.api.stores.repository;

import com.storeflow.api.stores.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreRepository extends JpaRepository<Store, Long> {
    
}

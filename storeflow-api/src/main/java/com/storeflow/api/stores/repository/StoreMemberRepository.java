package com.storeflow.api.stores.repository;

import com.storeflow.api.stores.entity.StoreMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoreMemberRepository extends JpaRepository<StoreMember, Long> {

    List<StoreMember> findByUser_IdAndActiveTrue(Long userId);

    Optional<StoreMember> findByStore_IdAndUser_Id(
        Long storeId, Long userId
    );

}

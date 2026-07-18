package com.bankflow.transfer.repository;

import com.bankflow.transfer.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferRepository extends JpaRepository<Transfer, Long> {

    List<Transfer> findTop50BySenderUserIdOrderByCreatedAtDesc(Long senderUserId);
}

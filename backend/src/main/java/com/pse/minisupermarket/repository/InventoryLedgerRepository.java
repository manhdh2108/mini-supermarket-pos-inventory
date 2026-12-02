package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.InventoryLedger;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

/**
 * Repository sổ cái chỉ cho phép thêm và đọc (append-only theo Mục 1.4).
 */
public interface InventoryLedgerRepository extends Repository<InventoryLedger, Long> {

    InventoryLedger save(InventoryLedger entity);

    Optional<InventoryLedger> findById(Long id);

    List<InventoryLedger> findAll();
}

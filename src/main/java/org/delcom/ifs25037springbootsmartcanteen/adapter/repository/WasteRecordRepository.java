package org.delcom.ifs25037springbootsmartcanteen.adapter.repository;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IWasteRecordRepository;

import java.util.List;

public class WasteRecordRepository extends InMemoryRepository<WasteRecord> implements IWasteRecordRepository {
    @Override
    protected Integer extractId(WasteRecord entity) {
        return entity.getId();
    }

    @Override
    protected WasteRecord assignId(WasteRecord entity, Integer newId) {
        return entity.withId(newId);
    }

    @Override
    public synchronized List<WasteRecord> findByUserId(Integer userId) {
        return storage.values().stream()
                .filter(wasteRecord -> wasteRecord.getUserId().equals(userId))
                .toList();
    }
}

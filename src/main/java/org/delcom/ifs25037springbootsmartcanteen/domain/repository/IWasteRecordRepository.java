package org.delcom.ifs25037springbootsmartcanteen.domain.repository;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WasteRecord;

import java.util.List;

public interface IWasteRecordRepository extends IRepository<WasteRecord, Integer> {
    List<WasteRecord> findByUserId(Integer userId);
}

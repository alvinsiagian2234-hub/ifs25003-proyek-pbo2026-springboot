package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;

import java.util.List;

public interface ActivityLogRepository {
    ActivityLog save(ActivityLog log);

    List<ActivityLog> findRecent(int limit);
}

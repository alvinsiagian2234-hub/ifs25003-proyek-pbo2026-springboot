package org.delcom.ifs25003springbootdefectwise.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.time.ZoneId;

@Configuration
public class DatabaseConfig {

    private final ZoneId appZoneId;

    public DatabaseConfig(@Value("${defectwise.timezone:Asia/Jakarta}") String timezone) {
        this.appZoneId = ZoneId.of(timezone);
    }

    public ZoneId getAppZoneId() {
        return appZoneId;
    }
}

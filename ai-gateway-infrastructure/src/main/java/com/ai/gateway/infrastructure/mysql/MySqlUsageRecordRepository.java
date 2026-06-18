package com.ai.gateway.infrastructure.mysql;

import com.ai.gateway.domain.model.UsageRecord;
import com.ai.gateway.domain.port.UsageRecordRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

@Repository
public class MySqlUsageRecordRepository extends AbstractMySqlRepository implements UsageRecordRepository {
    public MySqlUsageRecordRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public UsageRecord upsertDailyUsage(UsageRecord usageRecord) {
        String sql = """
                insert into usage_record(id, tenant_id, app_id, model_code, stat_date, request_count, prompt_tokens, completion_tokens, total_tokens, total_cost, created_at, updated_at)
                values (:id, :tenantId, :appId, :modelCode, :statDate, :requestCount, :promptTokens, :completionTokens, :totalTokens, :totalCost, :createdAt, :updatedAt)
                on duplicate key update
                  request_count = values(request_count),
                  prompt_tokens = values(prompt_tokens),
                  completion_tokens = values(completion_tokens),
                  total_tokens = values(total_tokens),
                  total_cost = values(total_cost),
                  updated_at = values(updated_at)
                """;
        jdbcTemplate.update(sql, new MapSqlParameterSource()
                .addValue("id", usageRecord.id())
                .addValue("tenantId", usageRecord.tenantId())
                .addValue("appId", usageRecord.appId())
                .addValue("modelCode", usageRecord.modelCode())
                .addValue("statDate", usageRecord.statDate())
                .addValue("requestCount", usageRecord.requestCount())
                .addValue("promptTokens", usageRecord.promptTokens())
                .addValue("completionTokens", usageRecord.completionTokens())
                .addValue("totalTokens", usageRecord.totalTokens())
                .addValue("totalCost", usageRecord.totalCost())
                .addValue("createdAt", usageRecord.createdAt())
                .addValue("updatedAt", usageRecord.updatedAt()));
        return usageRecord;
    }

    @Override
    public Optional<UsageRecord> findByStatDate(Long tenantId, Long appId, String modelCode, LocalDate statDate) {
        String sql = """
                select * from usage_record
                where tenant_id = :tenantId and app_id = :appId and model_code = :modelCode and stat_date = :statDate
                """;
        return queryOne(sql, new MapSqlParameterSource()
                .addValue("tenantId", tenantId)
                .addValue("appId", appId)
                .addValue("modelCode", modelCode)
                .addValue("statDate", statDate), this::map);
    }

    private UsageRecord map(ResultSet rs, int rowNum) throws SQLException {
        BigDecimal cost = rs.getBigDecimal("total_cost");
        return new UsageRecord(
                rs.getLong("id"),
                rs.getLong("tenant_id"),
                rs.getLong("app_id"),
                rs.getString("model_code"),
                rs.getDate("stat_date").toLocalDate(),
                rs.getLong("request_count"),
                rs.getLong("prompt_tokens"),
                rs.getLong("completion_tokens"),
                rs.getLong("total_tokens"),
                cost,
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}


package com.ai.gateway.infrastructure.mysql;

import com.ai.gateway.domain.model.AuditRecord;
import com.ai.gateway.domain.port.AuditRecordRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class MySqlAuditRecordRepository extends AbstractMySqlRepository implements AuditRecordRepository {
    public MySqlAuditRecordRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public AuditRecord save(AuditRecord auditRecord) {
        String sql = """
                insert into ai_request_audit(id, trace_id, request_id, tenant_id, app_id, user_id, scene, provider_code, model_code, request_input, request_output,
                                             prompt_tokens, completion_tokens, total_tokens, cost, latency_ms, result_code, result_msg, safety_flag, created_at)
                values (:id, :traceId, :requestId, :tenantId, :appId, :userId, :scene, :providerCode, :modelCode, :requestInput, :requestOutput,
                        :promptTokens, :completionTokens, :totalTokens, :cost, :latencyMs, :resultCode, :resultMsg, :safetyFlag, :createdAt)
                on duplicate key update
                  request_output = values(request_output),
                  prompt_tokens = values(prompt_tokens),
                  completion_tokens = values(completion_tokens),
                  total_tokens = values(total_tokens),
                  cost = values(cost),
                  latency_ms = values(latency_ms),
                  result_code = values(result_code),
                  result_msg = values(result_msg),
                  safety_flag = values(safety_flag)
                """;
        jdbcTemplate.update(sql, new MapSqlParameterSource()
                .addValue("id", auditRecord.id())
                .addValue("traceId", auditRecord.traceId())
                .addValue("requestId", auditRecord.requestId())
                .addValue("tenantId", auditRecord.tenantId())
                .addValue("appId", auditRecord.appId())
                .addValue("userId", auditRecord.userId())
                .addValue("scene", auditRecord.scene())
                .addValue("providerCode", auditRecord.providerCode())
                .addValue("modelCode", auditRecord.modelCode())
                .addValue("requestInput", auditRecord.requestInput())
                .addValue("requestOutput", auditRecord.requestOutput())
                .addValue("promptTokens", auditRecord.promptTokens())
                .addValue("completionTokens", auditRecord.completionTokens())
                .addValue("totalTokens", auditRecord.totalTokens())
                .addValue("cost", auditRecord.cost())
                .addValue("latencyMs", auditRecord.latencyMs())
                .addValue("resultCode", auditRecord.resultCode())
                .addValue("resultMsg", auditRecord.resultMsg())
                .addValue("safetyFlag", auditRecord.safetyFlag())
                .addValue("createdAt", auditRecord.createdAt()));
        return auditRecord;
    }

    @Override
    public List<AuditRecord> findLatest(int limit) {
        String sql = "select * from ai_request_audit order by created_at desc, id desc limit :limit";
        return queryList(sql, new MapSqlParameterSource("limit", limit), this::map);
    }

    private AuditRecord map(ResultSet rs, int rowNum) throws SQLException {
        BigDecimal cost = rs.getBigDecimal("cost");
        return new AuditRecord(
                rs.getLong("id"),
                rs.getString("trace_id"),
                rs.getString("request_id"),
                rs.getLong("tenant_id"),
                rs.getLong("app_id"),
                rs.getString("user_id"),
                rs.getString("scene"),
                rs.getString("provider_code"),
                rs.getString("model_code"),
                rs.getString("request_input"),
                rs.getString("request_output"),
                rs.getInt("prompt_tokens"),
                rs.getInt("completion_tokens"),
                rs.getInt("total_tokens"),
                cost,
                rs.getInt("latency_ms"),
                rs.getString("result_code"),
                rs.getString("result_msg"),
                rs.getBoolean("safety_flag"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}


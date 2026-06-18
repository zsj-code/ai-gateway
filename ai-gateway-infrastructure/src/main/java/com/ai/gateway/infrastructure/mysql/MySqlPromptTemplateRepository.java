package com.ai.gateway.infrastructure.mysql;

import com.ai.gateway.domain.model.PromptTemplate;
import com.ai.gateway.domain.port.PromptTemplateRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class MySqlPromptTemplateRepository extends AbstractMySqlRepository implements PromptTemplateRepository {
    public MySqlPromptTemplateRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public Optional<PromptTemplate> findLatestByTenantAndCode(Long tenantId, String promptCode) {
        String sql = """
                select * from prompt_template
                where tenant_id = :tenantId and prompt_code = :promptCode
                order by version desc, id desc
                limit 1
                """;
        return queryOne(sql, new MapSqlParameterSource("tenantId", tenantId).addValue("promptCode", promptCode), this::map);
    }

    @Override
    public List<PromptTemplate> findVersions(Long tenantId, String promptCode) {
        String sql = """
                select * from prompt_template
                where tenant_id = :tenantId and prompt_code = :promptCode
                order by version desc, id desc
                """;
        return queryList(sql, new MapSqlParameterSource("tenantId", tenantId).addValue("promptCode", promptCode), this::map);
    }

    @Override
    public PromptTemplate save(PromptTemplate promptTemplate) {
        String sql = """
                insert into prompt_template(id, tenant_id, prompt_code, prompt_name, prompt_type, content, variables, version, status, created_at, updated_at)
                values (:id, :tenantId, :promptCode, :promptName, :promptType, :content, :variables, :version, :status, :createdAt, :updatedAt)
                on duplicate key update
                  prompt_name = values(prompt_name),
                  prompt_type = values(prompt_type),
                  content = values(content),
                  variables = values(variables),
                  status = values(status),
                  updated_at = values(updated_at)
                """;
        jdbcTemplate.update(sql, new MapSqlParameterSource()
                .addValue("id", promptTemplate.id())
                .addValue("tenantId", promptTemplate.tenantId())
                .addValue("promptCode", promptTemplate.promptCode())
                .addValue("promptName", promptTemplate.promptName())
                .addValue("promptType", promptTemplate.promptType())
                .addValue("content", promptTemplate.content())
                .addValue("variables", promptTemplate.variablesJson())
                .addValue("version", promptTemplate.version())
                .addValue("status", promptTemplate.status())
                .addValue("createdAt", promptTemplate.createdAt())
                .addValue("updatedAt", promptTemplate.updatedAt()));
        return promptTemplate;
    }

    private PromptTemplate map(ResultSet rs, int rowNum) throws SQLException {
        return new PromptTemplate(
                rs.getLong("id"),
                rs.getLong("tenant_id"),
                rs.getString("prompt_code"),
                rs.getString("prompt_name"),
                rs.getString("prompt_type"),
                rs.getString("content"),
                rs.getString("variables"),
                rs.getInt("version"),
                rs.getInt("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}


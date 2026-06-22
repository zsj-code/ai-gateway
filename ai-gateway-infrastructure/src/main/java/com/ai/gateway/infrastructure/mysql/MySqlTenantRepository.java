package com.ai.gateway.infrastructure.mysql;

import com.ai.gateway.domain.model.Tenant;
import com.ai.gateway.domain.port.TenantRepository;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class MySqlTenantRepository extends AbstractMySqlRepository implements TenantRepository {
    public MySqlTenantRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public Optional<Tenant> findById(Long id) {
        String sql = "select * from tenant where id = :id";
        return queryOne(sql, new MapSqlParameterSource("id", id), this::map);
    }

    @Override
    public Optional<Tenant> findByCode(String tenantCode) {
        String sql = "select * from tenant where tenant_code = :tenantCode";
        return queryOne(sql, new MapSqlParameterSource("tenantCode", tenantCode), this::map);
    }

    @Override
    public List<Tenant> findAll() {
        return queryList("select * from tenant order by id desc", new MapSqlParameterSource(), this::map);
    }

    @Override
    public List<Tenant> findAllEnabled() {
        String sql = "select * from tenant where status = 1 order by id desc";
        return queryList(sql, new MapSqlParameterSource(), this::map);
    }

    @Override
    public Tenant save(Tenant tenant) {
        String sql = """
                insert into tenant(id, tenant_code, tenant_name, status, daily_budget, monthly_budget, created_at, updated_at)
                values (:id, :tenantCode, :tenantName, :status, :dailyBudget, :monthlyBudget, :createdAt, :updatedAt)
                on duplicate key update
                  tenant_code = values(tenant_code),
                  tenant_name = values(tenant_name),
                  status = values(status),
                  daily_budget = values(daily_budget),
                  monthly_budget = values(monthly_budget),
                  updated_at = values(updated_at)
                """;
        jdbcTemplate.update(sql, paramsFor(tenant));
        return tenant;
    }

    private MapSqlParameterSource paramsFor(Tenant tenant) {
        return new MapSqlParameterSource()
                .addValue("id", tenant.id())
                .addValue("tenantCode", tenant.tenantCode())
                .addValue("tenantName", tenant.tenantName())
                .addValue("status", tenant.status())
                .addValue("dailyBudget", tenant.dailyBudget())
                .addValue("monthlyBudget", tenant.monthlyBudget())
                .addValue("createdAt", tenant.createdAt())
                .addValue("updatedAt", tenant.updatedAt());
    }

    private Tenant map(ResultSet rs, int rowNum) throws SQLException {
        return new Tenant(
                rs.getLong("id"),
                rs.getString("tenant_code"),
                rs.getString("tenant_name"),
                rs.getInt("status"),
                rs.getBigDecimal("daily_budget"),
                rs.getBigDecimal("monthly_budget"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}


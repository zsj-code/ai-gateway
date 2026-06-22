package com.ai.gateway.infrastructure.mysql;

import com.ai.gateway.domain.model.RoutePolicy;
import com.ai.gateway.domain.port.RoutePolicyRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class MySqlRoutePolicyRepository extends AbstractMySqlRepository implements RoutePolicyRepository {
    public MySqlRoutePolicyRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public Optional<RoutePolicy> findActiveByTenantAndScene(Long tenantId, String scene) {
        String sql = """
                select * from route_policy
                where tenant_id = :tenantId and scene = :scene and status = 1
                order by priority desc, id desc
                limit 1
                """;
        return queryOne(sql, new MapSqlParameterSource("tenantId", tenantId).addValue("scene", scene), this::map);
    }

    @Override
    public Optional<RoutePolicy> findById(Long id) {
        return queryOne("select * from route_policy where id = :id", new MapSqlParameterSource("id", id), this::map);
    }

    @Override
    public List<RoutePolicy> findAll() {
        return queryList("select * from route_policy order by tenant_id desc, priority desc, id desc", new MapSqlParameterSource(), this::map);
    }

    @Override
    public List<RoutePolicy> findByTenantId(Long tenantId) {
        return queryList("select * from route_policy where tenant_id = :tenantId order by priority desc, id desc",
                new MapSqlParameterSource("tenantId", tenantId), this::map);
    }

    @Override
    public RoutePolicy save(RoutePolicy routePolicy) {
        String sql = """
                insert into route_policy(id, tenant_id, policy_code, policy_name, scene, priority, route_config, fallback_config, status, version, created_at, updated_at)
                values (:id, :tenantId, :policyCode, :policyName, :scene, :priority, :routeConfig, :fallbackConfig, :status, :version, :createdAt, :updatedAt)
                on duplicate key update
                  policy_name = values(policy_name),
                  scene = values(scene),
                  priority = values(priority),
                  route_config = values(route_config),
                  fallback_config = values(fallback_config),
                  status = values(status),
                  version = values(version),
                  updated_at = values(updated_at)
                """;
        jdbcTemplate.update(sql, new MapSqlParameterSource()
                .addValue("id", routePolicy.id())
                .addValue("tenantId", routePolicy.tenantId())
                .addValue("policyCode", routePolicy.policyCode())
                .addValue("policyName", routePolicy.policyName())
                .addValue("scene", routePolicy.scene())
                .addValue("priority", routePolicy.priority())
                .addValue("routeConfig", routePolicy.routeConfig())
                .addValue("fallbackConfig", routePolicy.fallbackConfig())
                .addValue("status", routePolicy.status())
                .addValue("version", routePolicy.version())
                .addValue("createdAt", routePolicy.createdAt())
                .addValue("updatedAt", routePolicy.updatedAt()));
        return routePolicy;
    }

    private RoutePolicy map(ResultSet rs, int rowNum) throws SQLException {
        return new RoutePolicy(
                rs.getLong("id"),
                rs.getLong("tenant_id"),
                rs.getString("policy_code"),
                rs.getString("policy_name"),
                rs.getString("scene"),
                rs.getInt("priority"),
                rs.getString("route_config"),
                rs.getString("fallback_config"),
                rs.getInt("status"),
                rs.getInt("version"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}


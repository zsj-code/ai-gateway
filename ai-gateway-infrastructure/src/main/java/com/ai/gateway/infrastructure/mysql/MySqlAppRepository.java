package com.ai.gateway.infrastructure.mysql;

import com.ai.gateway.domain.model.App;
import com.ai.gateway.domain.port.AppRepository;
import com.ai.gateway.infrastructure.config.ObjectMapperProvider;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public class MySqlAppRepository extends AbstractMySqlRepository implements AppRepository {
    private final ObjectMapperProvider provider;

    public MySqlAppRepository(NamedParameterJdbcTemplate jdbcTemplate, ObjectMapperProvider provider) {
        super(jdbcTemplate);
        this.provider = provider;
    }

    @Override
    public Optional<App> findById(Long id) {
        return queryOne("select * from app where id = :id", new MapSqlParameterSource("id", id), this::map);
    }

    @Override
    public Optional<App> findByAppCode(String appCode) {
        return queryOne("select * from app where app_code = :appCode", new MapSqlParameterSource("appCode", appCode), this::map);
    }

    @Override
    public Optional<App> findByApiKeyHash(String apiKeyHash) {
        return queryOne("select * from app where api_key_hash = :apiKeyHash", new MapSqlParameterSource("apiKeyHash", apiKeyHash), this::map);
    }

    @Override
    public List<App> findAll() {
        return queryList("select * from app order by id desc", new MapSqlParameterSource(), this::map);
    }

    @Override
    public List<App> findByTenantId(Long tenantId) {
        return queryList("select * from app where tenant_id = :tenantId order by id desc", new MapSqlParameterSource("tenantId", tenantId), this::map);
    }

    @Override
    public App save(App app) {
        String sql = """
                insert into app(id, tenant_id, app_code, app_name, api_key_hash, api_secret_hash,
                                status, rate_limit_qps, daily_quota, allowed_models, created_at, updated_at)
                values (:id, :tenantId, :appCode, :appName, :apiKeyHash, :apiSecretHash,
                        :status, :rateLimitQps, :dailyQuota, :allowedModels, :createdAt, :updatedAt)
                on duplicate key update
                  tenant_id = values(tenant_id),
                  app_name = values(app_name),
                  api_key_hash = values(api_key_hash),
                  api_secret_hash = values(api_secret_hash),
                  status = values(status),
                  rate_limit_qps = values(rate_limit_qps),
                  daily_quota = values(daily_quota),
                  allowed_models = values(allowed_models),
                  updated_at = values(updated_at)
                """;
        jdbcTemplate.update(sql, new MapSqlParameterSource()
                .addValue("id", app.id())
                .addValue("tenantId", app.tenantId())
                .addValue("appCode", app.appCode())
                .addValue("appName", app.appName())
                .addValue("apiKeyHash", app.apiKeyHash())
                .addValue("apiSecretHash", app.apiSecretHash())
                .addValue("status", app.status())
                .addValue("rateLimitQps", app.rateLimitQps())
                .addValue("dailyQuota", app.dailyQuota())
                .addValue("allowedModels", provider.toJson(app.allowedModels()))
                .addValue("createdAt", app.createdAt())
                .addValue("updatedAt", app.updatedAt()));
        return app;
    }

    private App map(ResultSet rs, int rowNum) throws SQLException {
        String allowedModelsJson = rs.getString("allowed_models");
        Set<String> allowedModels = provider.toStringSet(allowedModelsJson);
        return new App(
                rs.getLong("id"),
                rs.getLong("tenant_id"),
                rs.getString("app_code"),
                rs.getString("app_name"),
                rs.getString("api_key_hash"),
                rs.getString("api_secret_hash"),
                rs.getInt("status"),
                rs.getInt("rate_limit_qps"),
                rs.getInt("daily_quota"),
                allowedModels,
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}

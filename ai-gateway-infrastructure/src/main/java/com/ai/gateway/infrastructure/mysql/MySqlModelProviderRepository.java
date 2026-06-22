package com.ai.gateway.infrastructure.mysql;

import com.ai.gateway.domain.model.ModelProvider;
import com.ai.gateway.domain.port.ModelProviderRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class MySqlModelProviderRepository extends AbstractMySqlRepository implements ModelProviderRepository {
    public MySqlModelProviderRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public Optional<ModelProvider> findByCode(String providerCode) {
        return queryOne("select * from model_provider where provider_code = :providerCode",
                new MapSqlParameterSource("providerCode", providerCode), this::map);
    }

    @Override
    public Optional<ModelProvider> findById(Long id) {
        return queryOne("select * from model_provider where id = :id", new MapSqlParameterSource("id", id), this::map);
    }

    @Override
    public List<ModelProvider> findAll() {
        return queryList("select * from model_provider order by id desc", new MapSqlParameterSource(), this::map);
    }

    @Override
    public List<ModelProvider> findAllEnabled() {
        return queryList("select * from model_provider where status = 1 order by id desc", new MapSqlParameterSource(), this::map);
    }

    @Override
    public ModelProvider save(ModelProvider provider) {
        String sql = """
                insert into model_provider(id, provider_code, provider_name, provider_type, base_url, auth_type, auth_config, status, created_at, updated_at)
                values (:id, :providerCode, :providerName, :providerType, :baseUrl, :authType, :authConfig, :status, :createdAt, :updatedAt)
                on duplicate key update
                  provider_name = values(provider_name),
                  provider_type = values(provider_type),
                  base_url = values(base_url),
                  auth_type = values(auth_type),
                  auth_config = values(auth_config),
                  status = values(status),
                  updated_at = values(updated_at)
                """;
        jdbcTemplate.update(sql, new MapSqlParameterSource()
                .addValue("id", provider.id())
                .addValue("providerCode", provider.providerCode())
                .addValue("providerName", provider.providerName())
                .addValue("providerType", provider.providerType())
                .addValue("baseUrl", provider.baseUrl())
                .addValue("authType", provider.authType())
                .addValue("authConfig", provider.authConfig())
                .addValue("status", provider.status())
                .addValue("createdAt", provider.createdAt())
                .addValue("updatedAt", provider.updatedAt()));
        return provider;
    }

    private ModelProvider map(ResultSet rs, int rowNum) throws SQLException {
        return new ModelProvider(
                rs.getLong("id"),
                rs.getString("provider_code"),
                rs.getString("provider_name"),
                rs.getString("provider_type"),
                rs.getString("base_url"),
                rs.getString("auth_type"),
                rs.getString("auth_config"),
                rs.getInt("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}


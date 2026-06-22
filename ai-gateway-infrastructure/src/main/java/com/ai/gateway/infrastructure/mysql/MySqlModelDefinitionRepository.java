package com.ai.gateway.infrastructure.mysql;

import com.ai.gateway.domain.model.ModelDefinition;
import com.ai.gateway.domain.model.CurrencyCode;
import com.ai.gateway.domain.port.ModelDefinitionRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class MySqlModelDefinitionRepository extends AbstractMySqlRepository implements ModelDefinitionRepository {
    public MySqlModelDefinitionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public Optional<ModelDefinition> findByCode(String modelCode) {
        return queryOne("select * from model where model_code = :modelCode",
                new MapSqlParameterSource("modelCode", modelCode), this::map);
    }

    @Override
    public Optional<ModelDefinition> findById(Long id) {
        return queryOne("select * from model where id = :id", new MapSqlParameterSource("id", id), this::map);
    }

    @Override
    public List<ModelDefinition> findAll() {
        return queryList("select * from model order by id desc", new MapSqlParameterSource(), this::map);
    }

    @Override
    public List<ModelDefinition> findEnabledByProviderCode(String providerCode) {
        String sql = """
                select m.*
                from model m
                join model_provider p on m.provider_id = p.id
                where p.provider_code = :providerCode and m.status = 1 and p.status = 1
                order by m.id desc
                """;
        return queryList(sql, new MapSqlParameterSource("providerCode", providerCode), this::map);
    }

    @Override
    public List<ModelDefinition> findAvailableByScene(String scene) {
        String sql = "select * from model where status = 1 and model_type = 'CHAT' order by id desc";
        return queryList(sql, new MapSqlParameterSource(), this::map);
    }

    @Override
    public ModelDefinition save(ModelDefinition modelDefinition) {
        String sql = """
                insert into model(id, provider_id, model_code, model_name, model_type, context_window, max_output_tokens, supports_streaming, supports_tools, supports_embeddings, currency_code, input_token_price, output_token_price, status, created_at, updated_at)
                values (:id, :providerId, :modelCode, :modelName, :modelType, :contextWindow, :maxOutputTokens, :supportsStreaming, :supportsTools, :supportsEmbeddings, :currencyCode, :inputTokenPrice, :outputTokenPrice, :status, :createdAt, :updatedAt)
                on duplicate key update
                  provider_id = values(provider_id),
                  model_name = values(model_name),
                  model_type = values(model_type),
                  context_window = values(context_window),
                  max_output_tokens = values(max_output_tokens),
                  supports_streaming = values(supports_streaming),
                  supports_tools = values(supports_tools),
                  supports_embeddings = values(supports_embeddings),
                  currency_code = values(currency_code),
                  input_token_price = values(input_token_price),
                  output_token_price = values(output_token_price),
                  status = values(status),
                  updated_at = values(updated_at)
                """;
        jdbcTemplate.update(sql, new MapSqlParameterSource()
                .addValue("id", modelDefinition.id())
                .addValue("providerId", modelDefinition.providerId())
                .addValue("modelCode", modelDefinition.modelCode())
                .addValue("modelName", modelDefinition.modelName())
                .addValue("modelType", modelDefinition.modelType())
                .addValue("contextWindow", modelDefinition.contextWindow())
                .addValue("maxOutputTokens", modelDefinition.maxOutputTokens())
                .addValue("supportsStreaming", modelDefinition.supportsStreaming())
                .addValue("supportsTools", modelDefinition.supportsTools())
                .addValue("supportsEmbeddings", modelDefinition.supportsEmbeddings())
                .addValue("currencyCode", modelDefinition.currencyCode())
                .addValue("inputTokenPrice", modelDefinition.inputTokenPrice())
                .addValue("outputTokenPrice", modelDefinition.outputTokenPrice())
                .addValue("status", modelDefinition.status())
                .addValue("createdAt", modelDefinition.createdAt())
                .addValue("updatedAt", modelDefinition.updatedAt()));
        return modelDefinition;
    }

    private ModelDefinition map(ResultSet rs, int rowNum) throws SQLException {
        return new ModelDefinition(
                rs.getLong("id"),
                rs.getLong("provider_id"),
                rs.getString("model_code"),
                rs.getString("model_name"),
                rs.getString("model_type"),
                rs.getInt("context_window"),
                rs.getInt("max_output_tokens"),
                rs.getBoolean("supports_streaming"),
                rs.getBoolean("supports_tools"),
                rs.getBoolean("supports_embeddings"),
                CurrencyCode.fromCode(rs.getString("currency_code")).code(),
                CurrencyCode.fromCode(rs.getString("currency_code")).currencyName(),
                rs.getBigDecimal("input_token_price") == null ? BigDecimal.ZERO : rs.getBigDecimal("input_token_price"),
                rs.getBigDecimal("output_token_price") == null ? BigDecimal.ZERO : rs.getBigDecimal("output_token_price"),
                rs.getInt("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}


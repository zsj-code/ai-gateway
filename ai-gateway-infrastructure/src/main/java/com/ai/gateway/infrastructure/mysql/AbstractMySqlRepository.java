package com.ai.gateway.infrastructure.mysql;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.List;
import java.util.Optional;

abstract class AbstractMySqlRepository {
    protected final NamedParameterJdbcTemplate jdbcTemplate;

    protected AbstractMySqlRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    protected <T> Optional<T> queryOne(String sql, MapSqlParameterSource params, RowMapper<T> rowMapper) {
        List<T> list = jdbcTemplate.query(sql, params, rowMapper);
        return list.stream().findFirst();
    }

    protected <T> List<T> queryList(String sql, MapSqlParameterSource params, RowMapper<T> rowMapper) {
        return jdbcTemplate.query(sql, params, rowMapper);
    }
}


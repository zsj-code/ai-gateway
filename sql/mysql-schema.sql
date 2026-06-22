-- AI Gateway MySQL schema
-- This schema matches the tables currently used by the codebase.
-- Planned-but-not-implemented tables are intentionally omitted.

CREATE DATABASE IF NOT EXISTS ai_gateway
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE ai_gateway;

CREATE TABLE IF NOT EXISTS tenant (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_code VARCHAR(64) NOT NULL,
  tenant_name VARCHAR(128) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  daily_budget DECIMAL(18,4) DEFAULT 0,
  monthly_budget DECIMAL(18,4) DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tenant_code (tenant_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS model_provider (
  id BIGINT NOT NULL AUTO_INCREMENT,
  provider_code VARCHAR(64) NOT NULL,
  provider_name VARCHAR(128) NOT NULL,
  provider_type VARCHAR(32) NOT NULL,
  base_url VARCHAR(512) NOT NULL,
  auth_type VARCHAR(32) NOT NULL,
  auth_config JSON DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_provider_code (provider_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS model (
  id BIGINT NOT NULL AUTO_INCREMENT,
  provider_id BIGINT NOT NULL,
  model_code VARCHAR(64) NOT NULL,
  model_name VARCHAR(128) NOT NULL,
  model_type VARCHAR(32) NOT NULL,
  context_window INT NOT NULL DEFAULT 0,
  max_output_tokens INT NOT NULL DEFAULT 0,
  supports_streaming TINYINT(1) NOT NULL DEFAULT 1,
  supports_tools TINYINT(1) NOT NULL DEFAULT 0,
  supports_embeddings TINYINT(1) NOT NULL DEFAULT 0,
  currency_code VARCHAR(8) NOT NULL DEFAULT 'CNY',
  input_token_price DECIMAL(18,6) NOT NULL DEFAULT 0,
  output_token_price DECIMAL(18,6) NOT NULL DEFAULT 0,
  pricing_config JSON DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_model_code (model_code),
  KEY idx_provider_id (provider_id),
  CONSTRAINT fk_model_provider
    FOREIGN KEY (provider_id) REFERENCES model_provider (id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS app (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  app_code VARCHAR(64) NOT NULL,
  app_name VARCHAR(128) NOT NULL,
  api_key_hash VARCHAR(256) NOT NULL,
  api_secret_hash VARCHAR(256) DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  rate_limit_qps INT NOT NULL DEFAULT 0,
  daily_quota INT NOT NULL DEFAULT 0,
  allowed_models JSON DEFAULT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_app_code (app_code),
  UNIQUE KEY uk_api_key_hash (api_key_hash),
  KEY idx_app_tenant_id (tenant_id),
  CONSTRAINT fk_app_tenant
    FOREIGN KEY (tenant_id) REFERENCES tenant (id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS route_policy (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  policy_code VARCHAR(64) NOT NULL,
  policy_name VARCHAR(128) NOT NULL,
  scene VARCHAR(64) NOT NULL,
  priority INT NOT NULL DEFAULT 0,
  route_config JSON NOT NULL,
  fallback_config JSON DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_policy_code (policy_code),
  KEY idx_tenant_scene (tenant_id, scene),
  CONSTRAINT fk_route_policy_tenant
    FOREIGN KEY (tenant_id) REFERENCES tenant (id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS prompt_template (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  prompt_code VARCHAR(64) NOT NULL,
  prompt_name VARCHAR(128) NOT NULL,
  prompt_type VARCHAR(32) NOT NULL,
  content TEXT NOT NULL,
  variables JSON DEFAULT NULL,
  version INT NOT NULL DEFAULT 1,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tenant_prompt_version (tenant_id, prompt_code, version),
  KEY idx_tenant_prompt (tenant_id, prompt_code),
  CONSTRAINT fk_prompt_template_tenant
    FOREIGN KEY (tenant_id) REFERENCES tenant (id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS usage_record (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  app_id BIGINT NOT NULL,
  model_code VARCHAR(64) NOT NULL,
  stat_date DATE NOT NULL,
  request_count BIGINT NOT NULL DEFAULT 0,
  prompt_tokens BIGINT NOT NULL DEFAULT 0,
  completion_tokens BIGINT NOT NULL DEFAULT 0,
  total_tokens BIGINT NOT NULL DEFAULT 0,
  total_cost DECIMAL(18,6) NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_stat (tenant_id, app_id, model_code, stat_date),
  KEY idx_tenant_date (tenant_id, stat_date),
  CONSTRAINT fk_usage_tenant
    FOREIGN KEY (tenant_id) REFERENCES tenant (id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  CONSTRAINT fk_usage_app
    FOREIGN KEY (app_id) REFERENCES app (id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS ai_request_audit (
  id BIGINT NOT NULL AUTO_INCREMENT,
  trace_id VARCHAR(64) NOT NULL,
  request_id VARCHAR(64) NOT NULL,
  tenant_id BIGINT NOT NULL,
  app_id BIGINT NOT NULL,
  user_id VARCHAR(64) DEFAULT NULL,
  scene VARCHAR(64) NOT NULL,
  provider_code VARCHAR(64) DEFAULT NULL,
  model_code VARCHAR(64) DEFAULT NULL,
  request_input LONGTEXT,
  request_output LONGTEXT,
  prompt_tokens INT NOT NULL DEFAULT 0,
  completion_tokens INT NOT NULL DEFAULT 0,
  total_tokens INT NOT NULL DEFAULT 0,
  cost DECIMAL(18,6) NOT NULL DEFAULT 0,
  latency_ms INT NOT NULL DEFAULT 0,
  result_code VARCHAR(32) DEFAULT NULL,
  result_msg VARCHAR(512) DEFAULT NULL,
  safety_flag TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_request_id (request_id),
  KEY idx_trace_id (trace_id),
  KEY idx_tenant_created (tenant_id, created_at),
  KEY idx_app_created (app_id, created_at),
  KEY idx_model_created (model_code, created_at),
  CONSTRAINT fk_audit_tenant
    FOREIGN KEY (tenant_id) REFERENCES tenant (id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  CONSTRAINT fk_audit_app
    FOREIGN KEY (app_id) REFERENCES app (id)
    ON UPDATE CASCADE
    ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

# 数据库设计

## 1. 设计原则

1. 核心业务数据放 MySQL
2. 高频读写、短期状态放 Redis
3. 大体量调用日志可做分表或冷热分离
4. 所有关键配置支持版本化、状态化、可回滚
5. 审计、计费、统计与主业务表解耦

## 2. 核心表

### `tenant`

```sql
CREATE TABLE tenant (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_code VARCHAR(64) NOT NULL UNIQUE,
  tenant_name VARCHAR(128) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  daily_budget DECIMAL(18,4) DEFAULT 0,
  monthly_budget DECIMAL(18,4) DEFAULT 0,
  remark VARCHAR(512),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
);
```

### `app`

```sql
CREATE TABLE app (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  app_code VARCHAR(64) NOT NULL UNIQUE,
  app_name VARCHAR(128) NOT NULL,
  api_key_hash VARCHAR(256) NOT NULL,
  api_secret_hash VARCHAR(256),
  status TINYINT NOT NULL DEFAULT 1,
  rate_limit_qps INT DEFAULT 0,
  daily_quota INT DEFAULT 0,
  allowed_models JSON,
  remark VARCHAR(512),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  INDEX idx_tenant_id (tenant_id)
);
```

### `model_provider`

```sql
CREATE TABLE model_provider (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  provider_code VARCHAR(64) NOT NULL UNIQUE,
  provider_name VARCHAR(128) NOT NULL,
  provider_type VARCHAR(32) NOT NULL,
  base_url VARCHAR(512) NOT NULL,
  auth_type VARCHAR(32) NOT NULL,
  auth_config JSON,
  status TINYINT NOT NULL DEFAULT 1,
  remark VARCHAR(512),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL
);
```

### `model`

```sql
CREATE TABLE model (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  provider_id BIGINT NOT NULL,
  model_code VARCHAR(64) NOT NULL UNIQUE,
  model_name VARCHAR(128) NOT NULL,
  model_type VARCHAR(32) NOT NULL,
  context_window INT DEFAULT 0,
  max_output_tokens INT DEFAULT 0,
  supports_streaming TINYINT NOT NULL DEFAULT 1,
  supports_tools TINYINT NOT NULL DEFAULT 0,
  supports_embeddings TINYINT NOT NULL DEFAULT 0,
  currency_code VARCHAR(8) NOT NULL DEFAULT 'CNY',
  pricing_config JSON,
  status TINYINT NOT NULL DEFAULT 1,
  remark VARCHAR(512),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  INDEX idx_provider_id (provider_id)
);
```

`currency_code` currently uses a fixed code set:

- `CNY`: RMB, default
- `USD`: USD

### `route_policy`

```sql
CREATE TABLE route_policy (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  policy_code VARCHAR(64) NOT NULL UNIQUE,
  policy_name VARCHAR(128) NOT NULL,
  scene VARCHAR(64) NOT NULL,
  priority INT NOT NULL DEFAULT 0,
  route_config JSON NOT NULL,
  fallback_config JSON,
  status TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 1,
  remark VARCHAR(512),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  INDEX idx_tenant_scene (tenant_id, scene)
);
```

### `prompt_template`

```sql
CREATE TABLE prompt_template (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  prompt_code VARCHAR(64) NOT NULL,
  prompt_name VARCHAR(128) NOT NULL,
  prompt_type VARCHAR(32) NOT NULL,
  content TEXT NOT NULL,
  variables JSON,
  version INT NOT NULL DEFAULT 1,
  status TINYINT NOT NULL DEFAULT 1,
  remark VARCHAR(512),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_tenant_prompt_version (tenant_id, prompt_code, version),
  INDEX idx_tenant_prompt (tenant_id, prompt_code)
);
```

### `prompt_release`

```sql
CREATE TABLE prompt_release (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  prompt_code VARCHAR(64) NOT NULL,
  release_version INT NOT NULL,
  target_version INT NOT NULL,
  status TINYINT NOT NULL DEFAULT 0,
  released_by VARCHAR(64),
  released_at DATETIME,
  remark VARCHAR(512),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_release (tenant_id, prompt_code, release_version)
);
```

### `safety_rule`

```sql
CREATE TABLE safety_rule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  rule_code VARCHAR(64) NOT NULL UNIQUE,
  rule_name VARCHAR(128) NOT NULL,
  rule_type VARCHAR(32) NOT NULL,
  rule_config JSON NOT NULL,
  action_type VARCHAR(32) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  INDEX idx_tenant_rule (tenant_id, rule_type)
);
```

### `ai_request_audit`

```sql
CREATE TABLE ai_request_audit (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  trace_id VARCHAR(64) NOT NULL,
  request_id VARCHAR(64) NOT NULL UNIQUE,
  tenant_id BIGINT NOT NULL,
  app_id BIGINT NOT NULL,
  user_id VARCHAR(64),
  scene VARCHAR(64) NOT NULL,
  provider_code VARCHAR(64),
  model_code VARCHAR(64),
  request_input LONGTEXT,
  request_output LONGTEXT,
  prompt_tokens INT DEFAULT 0,
  completion_tokens INT DEFAULT 0,
  total_tokens INT DEFAULT 0,
  cost DECIMAL(18,6) DEFAULT 0,
  latency_ms INT DEFAULT 0,
  result_code VARCHAR(32),
  result_msg VARCHAR(512),
  safety_flag TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  INDEX idx_trace_id (trace_id),
  INDEX idx_tenant_created (tenant_id, created_at),
  INDEX idx_app_created (app_id, created_at),
  INDEX idx_model_created (model_code, created_at)
);
```

### `usage_record`

```sql
CREATE TABLE usage_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  app_id BIGINT NOT NULL,
  model_code VARCHAR(64) NOT NULL,
  stat_date DATE NOT NULL,
  request_count BIGINT NOT NULL DEFAULT 0,
  prompt_tokens BIGINT NOT NULL DEFAULT 0,
  completion_tokens BIGINT NOT NULL DEFAULT 0,
  total_tokens BIGINT NOT NULL DEFAULT 0,
  total_cost DECIMAL(18,6) NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_stat (tenant_id, app_id, model_code, stat_date),
  INDEX idx_tenant_date (tenant_id, stat_date)
);
```

### `quota_record`

```sql
CREATE TABLE quota_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  app_id BIGINT NOT NULL,
  quota_type VARCHAR(32) NOT NULL,
  quota_date DATE NOT NULL,
  used_amount BIGINT NOT NULL DEFAULT 0,
  limit_amount BIGINT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  UNIQUE KEY uk_quota (tenant_id, app_id, quota_type, quota_date)
);
```

### `mq_event_log`

```sql
CREATE TABLE mq_event_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  event_id VARCHAR(64) NOT NULL UNIQUE,
  event_type VARCHAR(64) NOT NULL,
  business_id VARCHAR(64),
  payload JSON NOT NULL,
  status TINYINT NOT NULL DEFAULT 0,
  retry_count INT NOT NULL DEFAULT 0,
  next_retry_at DATETIME,
  last_error VARCHAR(1024),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  INDEX idx_event_type (event_type),
  INDEX idx_status_retry (status, next_retry_at)
);
```

### `alarm_rule`

```sql
CREATE TABLE alarm_rule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL,
  rule_code VARCHAR(64) NOT NULL UNIQUE,
  rule_name VARCHAR(128) NOT NULL,
  metric_type VARCHAR(32) NOT NULL,
  threshold_config JSON NOT NULL,
  notify_config JSON NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  INDEX idx_tenant_metric (tenant_id, metric_type)
);
```

### `operator_log`

```sql
CREATE TABLE operator_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  operator_id VARCHAR(64) NOT NULL,
  operator_name VARCHAR(128),
  tenant_id BIGINT,
  action VARCHAR(128) NOT NULL,
  target_type VARCHAR(64),
  target_id VARCHAR(64),
  before_data JSON,
  after_data JSON,
  result_status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL,
  INDEX idx_operator_created (operator_id, created_at)
);
```

## 3. 建议分表

以下表建议后期做月分表或冷热分离：

- `ai_request_audit`
- `mq_event_log`
- `operator_log`
- `usage_record` 在高并发场景也可按月分区

## 4. 第一阶段建议先落的表

1. `tenant`
2. `app`
3. `model_provider`
4. `model`
5. `route_policy`
6. `prompt_template`
7. `ai_request_audit`
8. `usage_record`


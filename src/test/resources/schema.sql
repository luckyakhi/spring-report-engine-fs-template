CREATE TABLE IF NOT EXISTS report_config (
    id BIGSERIAL  PRIMARY KEY,
    report_code VARCHAR(255) NOT NULL,
    version VARCHAR(255) NOT NULL,
    yaml_config TEXT  NOT NULL,
    template_bytes BYTEA
);

CREATE TABLE IF NOT EXISTS accounts (
    id INT PRIMARY KEY,
    name VARCHAR(64),
    balance DECIMAL(18,2)
);

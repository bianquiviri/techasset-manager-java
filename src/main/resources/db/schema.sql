-- Identity Reconciliation & Convergence Engine MVP schema (PostgreSQL compatible)

CREATE TABLE IF NOT EXISTS data_sources (
    id UUID PRIMARY KEY,
    source_code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_data_sources_source_code UNIQUE (source_code)
);

CREATE TABLE IF NOT EXISTS identity_records (
    id UUID PRIMARY KEY,
    source_id UUID NOT NULL REFERENCES data_sources(id),
    external_identifier VARCHAR(255) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    attributes_json TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_identity_records_source_external UNIQUE (source_id, external_identifier)
);

CREATE INDEX IF NOT EXISTS idx_identity_records_source_id ON identity_records(source_id);

CREATE TABLE IF NOT EXISTS identity_references (
    id UUID PRIMARY KEY,
    record_id UUID NOT NULL REFERENCES identity_records(id) ON DELETE CASCADE,
    reference_type VARCHAR(100) NOT NULL,
    namespace VARCHAR(100) NOT NULL,
    reference_value VARCHAR(500) NOT NULL,
    verified BOOLEAN NOT NULL,
    CONSTRAINT uk_identity_reference UNIQUE (record_id, reference_type, namespace, reference_value)
);

CREATE INDEX IF NOT EXISTS idx_identity_references_match
    ON identity_references(verified, namespace, reference_type, reference_value);
CREATE INDEX IF NOT EXISTS idx_identity_references_record_id ON identity_references(record_id);

CREATE TABLE IF NOT EXISTS reconciliation_runs (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    record_count INTEGER NOT NULL,
    matched_record_count INTEGER NOT NULL,
    cluster_count INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS identity_clusters (
    id UUID PRIMARY KEY,
    run_id UUID NOT NULL REFERENCES reconciliation_runs(id) ON DELETE CASCADE,
    cluster_key VARCHAR(200) NOT NULL,
    member_count INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_identity_clusters_run_id ON identity_clusters(run_id);

CREATE TABLE IF NOT EXISTS cluster_members (
    cluster_id UUID NOT NULL REFERENCES identity_clusters(id) ON DELETE CASCADE,
    record_id UUID NOT NULL REFERENCES identity_records(id),
    PRIMARY KEY (cluster_id, record_id)
);

CREATE TABLE IF NOT EXISTS cluster_evidence (
    id UUID PRIMARY KEY,
    cluster_id UUID NOT NULL REFERENCES identity_clusters(id) ON DELETE CASCADE,
    left_record_id UUID NOT NULL REFERENCES identity_records(id),
    right_record_id UUID NOT NULL REFERENCES identity_records(id),
    namespace VARCHAR(100) NOT NULL,
    reference_type VARCHAR(100) NOT NULL,
    reference_value VARCHAR(500) NOT NULL,
    rule VARCHAR(100) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_cluster_evidence_cluster_id ON cluster_evidence(cluster_id);

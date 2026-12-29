# APIForge Database Design

Schema managed by Flyway (`backend/src/main/resources/db/migration/V1__init_schema.sql`).

## Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o{ projects : owns
    users ||--o{ project_members : belongs_to
    users ||--o{ api_keys : creates
    users ||--o{ audit_logs : performs
    projects ||--o{ environments : contains
    projects ||--o{ api_keys : scopes
    projects ||--o{ project_members : has
    projects ||--o{ api_usage_logs : records
    projects ||--o{ audit_logs : tracks
    environments ||--o{ api_keys : scopes
    environments ||--o{ api_usage_logs : records
    api_keys ||--o{ api_key_scopes : has
    api_keys ||--o{ api_usage_logs : authenticates

    users {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar global_role
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }
    projects {
        bigint id PK
        varchar name
        varchar slug UK
        text description
        bigint owner_id FK
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }
    environments {
        bigint id PK
        bigint project_id FK
        varchar name
        varchar environment_type
        varchar base_url
        integer rate_limit
        varchar status
    }
    api_keys {
        bigint id PK
        bigint project_id FK
        bigint environment_id FK
        varchar name
        varchar key_prefix UK
        varchar key_hash
        varchar status
        timestamptz expires_at
        timestamptz last_used_at
        bigint created_by FK
    }
    api_key_scopes {
        bigint id PK
        bigint api_key_id FK
        varchar scope
    }
    project_members {
        bigint id PK
        bigint project_id FK
        bigint user_id FK
        varchar role
        timestamptz assigned_at
    }
    api_usage_logs {
        bigint id PK
        bigint project_id FK
        bigint environment_id FK
        bigint api_key_id FK
        varchar request_id
        varchar http_method
        varchar endpoint
        integer status_code
        bigint response_time_ms
        boolean success
        varchar error_category
        timestamptz created_at
    }
    audit_logs {
        bigint id PK
        bigint actor_user_id FK
        bigint project_id FK
        varchar action
        varchar resource_type
        varchar resource_id
        text description
        timestamptz created_at
    }
```

package com.apiforge.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "api_key_scopes", uniqueConstraints = {
    @UniqueConstraint(name = "uq_api_key_scope", columnNames = {"api_key_id", "scope"})
})
public class ApiKeyScope {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "api_key_id", nullable = false)
    private ApiKey apiKey;

    @Column(nullable = false, length = 60)
    private String scope;

    public ApiKeyScope() {}
    public ApiKeyScope(ApiKey apiKey, String scope) {
        this.apiKey = apiKey;
        this.scope = scope;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ApiKey getApiKey() { return apiKey; }
    public void setApiKey(ApiKey apiKey) { this.apiKey = apiKey; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
}

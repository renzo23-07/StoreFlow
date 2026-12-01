package com.storeflow.api.stores.entity;

import com.storeflow.api.identity.entity.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "stores")
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false) /*un usuario puede tener varias tiendas o stores*/
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdBy;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "trade_name", length = 160)
    private String tradeName;

    @Column(length = 250)
    private String address;

    @Column(name = "currency_code", nullable = false, length = 3, columnDefinition = "CHAR(3)")
    private String currencyCode = "PEN";

    @Column(name = "time_zone", nullable = false, length = 60)
    private String timeZone = "America/Lima";

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Store() {

    }

    public Store(User createdBy, String name)
    {
        this.createdBy = createdBy;
        this.name = name;
    }

    @PrePersist
    protected void onCreate()
    {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate()
    {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public String getName() {
        return name;
    }

    public String getTradeName() {
        return tradeName;
    }

    public String getAddress() {
        return address;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public boolean isActive() {
        return active;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setTradeName(String tradeName) {
        this.tradeName = tradeName;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public void deactivate()
    {
        this.active = false;
    }
}

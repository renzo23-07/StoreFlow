package com.storeflow.api.stores.entity;


import com.storeflow.api.identity.entity.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "store_members",
        uniqueConstraints = {
                @UniqueConstraint(
                    name = "uq_store_members",
                    columnNames = {"store_id","user_id"}
                )
        }
) /*referncia a que user_id y store_id dentro de esta tabla la relacion deber ser unica es como decir UNIQUE('user_id', 'store_id')*/

public class StoreMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StoreRole role;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    protected StoreMember() {}

    public StoreMember(Store store, User user, StoreRole role) {
        this.store = store;
        this.user = user;
        this.role = role;
    }

    @PrePersist
    protected void onCreate()
    {
        this.joinedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Store getStore() {
        return store;
    }

    public User getUser() {
        return user;
    }

    public StoreRole getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public void changeRole(StoreRole role) {
        this.role = role;
    }

    public void deactivate()
    {
        this.active = false;
    }
}

package com.istock.system.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigInteger;

@Entity
@Table(name = "pastille_sku_sequence")
public class PastilleSkuSequence {

    @Id
    private Long id;

    @Column(name = "last_sequence", nullable = false, precision = 26, scale = 0)
    private BigInteger lastSequence;

    protected PastilleSkuSequence() {}

    public PastilleSkuSequence(Long id, BigInteger lastSequence) {
        this.id = id;
        this.lastSequence = lastSequence;
    }

    public Long getId() {
        return id;
    }

    public BigInteger getLastSequence() {
        return lastSequence;
    }

    public void setLastSequence(BigInteger lastSequence) {
        this.lastSequence = lastSequence;
    }
}

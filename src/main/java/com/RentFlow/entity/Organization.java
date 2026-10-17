
package com.RentFlow.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.Index;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import com.RentFlow.enums.OrganizationStatus;

@Entity
@Table(
        name = "organizations",
        indexes = {
                @Index(
                        name = "idx_organization_status",
                        columnList = "status"
                )
        }
)
public class Organization extends BaseEntity {

    @Column(
            nullable = false,
            length = 100
    )
    private String name;

    @Column(length = 255)
    private String description;

    @Column(
            nullable = false,
            unique = true,
            length = 100
    )
    private String slug;

    /*
     * Organization lifecycle.
     *
     * ACTIVE    -> normal operation
     * SUSPENDED -> temporarily blocked
     * CLOSED    -> permanently closed
     */
    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            length = 20
    )
    private OrganizationStatus status =
            OrganizationStatus.ACTIVE;

    /*
     * Primary business owner/contact.
     *
     * This is NOT the authorization boundary.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    public Organization() {
    }

    public Organization(
            String name,
            String description,
            String slug) {

        this.name = name;
        this.description = description;
        this.slug = slug;
        this.status = OrganizationStatus.ACTIVE;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(
            String description) {

        this.description = description;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public OrganizationStatus getStatus() {
        return status;
    }

    public void setStatus(
            OrganizationStatus status) {

        this.status = status;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }
}


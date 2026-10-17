
package com.RentFlow.entity;

import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

import com.RentFlow.enums.PropertyAccessStatus;
import com.RentFlow.enums.PropertyAccessType;

@Entity
@Table(name = "property_access", uniqueConstraints = {
		@UniqueConstraint(name = "uk_property_access_user", columnNames = { "property_id", "user_id" }) })
public class PropertyAccess extends BaseEntity {

	// =========================================================
	// Property
	// =========================================================

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "property_id", nullable = false)
	private Property property;

	// =========================================================
	// Organization
	// =========================================================

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organization_id", nullable = false)
	private Organization organization;

	// =========================================================
	// User
	// =========================================================

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	// =========================================================
	// Access Type
	// =========================================================

	@Enumerated(EnumType.STRING)
	@Column(name = "access_type", nullable = false, length = 30)
	private PropertyAccessType accessType;

	// =========================================================
	// Access Status
	// =========================================================

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 30)
	private PropertyAccessStatus status = PropertyAccessStatus.ACTIVE;

	// =========================================================
	// Granted At
	// =========================================================

	@Column(name = "granted_at", nullable = false)
	private LocalDateTime grantedAt;

	// =========================================================
	// Revoked At
	// =========================================================

	@Column(name = "revoked_at")
	private LocalDateTime revokedAt;

	// =========================================================
	// Constructor
	// =========================================================

	public PropertyAccess() {
	}

	// =========================================================
	// Getters and Setters
	// =========================================================

	public Property getProperty() {
		return property;
	}

	public void setProperty(Property property) {
		this.property = property;
	}

	public Organization getOrganization() {
		return organization;
	}

	public void setOrganization(Organization organization) {

		this.organization = organization;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public PropertyAccessType getAccessType() {
		return accessType;
	}

	public void setAccessType(PropertyAccessType accessType) {

		this.accessType = accessType;
	}

	public PropertyAccessStatus getStatus() {
		return status;
	}

	public void setStatus(PropertyAccessStatus status) {

		this.status = status;
	}

	public LocalDateTime getGrantedAt() {
		return grantedAt;
	}

	public void setGrantedAt(LocalDateTime grantedAt) {

		this.grantedAt = grantedAt;
	}

	public LocalDateTime getRevokedAt() {
		return revokedAt;
	}

	public void setRevokedAt(LocalDateTime revokedAt) {

		this.revokedAt = revokedAt;
	}
}

package com.cyberseva.model;

import java.time.LocalDateTime;

public class ServiceRequest {
    private long id;
    private String requestNumber;
    private long customerId;
    private long serviceId;
    private Long assignedCafeId;
    private Long assignedBy;
    private LocalDateTime assignedAt;
    private RequestStatus status;
    private String customerNotes;
    private String adminRemarks;
    private String cafeRemarks;
    private LocalDateTime retentionExpiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;
    // Joined display fields
    private String customerName;
    private String customerEmail;
    private String customerMobile;
    private long customerUserId;
    private String serviceName;
    private String serviceCode;
    private String assignedCafeName;
    private String assignedCafeCity;
    private String assignedCafeAddress;
    private String assignedCafeMobile;
    private Long assignedCafeOwnerUserId;
    private boolean hasAcknowledgement;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getRequestNumber() { return requestNumber; }
    public void setRequestNumber(String requestNumber) { this.requestNumber = requestNumber; }

    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }

    public long getServiceId() { return serviceId; }
    public void setServiceId(long serviceId) { this.serviceId = serviceId; }

    public Long getAssignedCafeId() { return assignedCafeId; }
    public void setAssignedCafeId(Long assignedCafeId) { this.assignedCafeId = assignedCafeId; }

    public Long getAssignedBy() { return assignedBy; }
    public void setAssignedBy(Long assignedBy) { this.assignedBy = assignedBy; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }

    public String getCustomerNotes() { return customerNotes; }
    public void setCustomerNotes(String customerNotes) { this.customerNotes = customerNotes; }

    public String getAdminRemarks() { return adminRemarks; }
    public void setAdminRemarks(String adminRemarks) { this.adminRemarks = adminRemarks; }

    public String getCafeRemarks() { return cafeRemarks; }
    public void setCafeRemarks(String cafeRemarks) { this.cafeRemarks = cafeRemarks; }

    public LocalDateTime getRetentionExpiresAt() { return retentionExpiresAt; }
    public void setRetentionExpiresAt(LocalDateTime retentionExpiresAt) { this.retentionExpiresAt = retentionExpiresAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

    public String getCustomerMobile() { return customerMobile; }
    public void setCustomerMobile(String customerMobile) { this.customerMobile = customerMobile; }

    public long getCustomerUserId() { return customerUserId; }
    public void setCustomerUserId(long customerUserId) { this.customerUserId = customerUserId; }

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getServiceCode() { return serviceCode; }
    public void setServiceCode(String serviceCode) { this.serviceCode = serviceCode; }

    public String getAssignedCafeName() { return assignedCafeName; }
    public void setAssignedCafeName(String assignedCafeName) { this.assignedCafeName = assignedCafeName; }

    public String getAssignedCafeCity() { return assignedCafeCity; }
    public void setAssignedCafeCity(String assignedCafeCity) { this.assignedCafeCity = assignedCafeCity; }

    public String getAssignedCafeAddress() { return assignedCafeAddress; }
    public void setAssignedCafeAddress(String assignedCafeAddress) { this.assignedCafeAddress = assignedCafeAddress; }

    public String getAssignedCafeMobile() { return assignedCafeMobile; }
    public void setAssignedCafeMobile(String assignedCafeMobile) { this.assignedCafeMobile = assignedCafeMobile; }

    public Long getAssignedCafeOwnerUserId() { return assignedCafeOwnerUserId; }
    public void setAssignedCafeOwnerUserId(Long assignedCafeOwnerUserId) { this.assignedCafeOwnerUserId = assignedCafeOwnerUserId; }

    public boolean isHasAcknowledgement() { return hasAcknowledgement; }
    public void setHasAcknowledgement(boolean hasAcknowledgement) { this.hasAcknowledgement = hasAcknowledgement; }
}

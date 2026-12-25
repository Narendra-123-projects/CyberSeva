<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="My Profile"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="row justify-content-center">
    <div class="col-lg-8">
        <div class="cs-card p-4">
            <h1 class="h4 fw-bold mb-1">Profile Settings</h1>
            <p class="text-muted small mb-4">
                Account Role: <strong><c:out value="${sessionScope.authUserRole}"/></strong>
                (roles and approval statuses cannot be modified by users).
            </p>

            <c:if test="${sessionScope.authUserRole == 'CUSTOMER'}">
                <form method="post" action="<c:url value='/profile'/>">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <div class="row g-3">
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Full Name</label>
                            <input type="text" class="form-control" name="fullName" required maxlength="120" value="<c:out value='${customer.fullName}'/>">
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Email (Read-Only)</label>
                            <input type="email" class="form-control" value="<c:out value='${customer.email}'/>" disabled>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Mobile</label>
                            <input type="tel" class="form-control" name="mobile" required pattern="[6-9][0-9]{9}" value="<c:out value='${customer.mobile}'/>">
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Date of Birth</label>
                            <input type="date" class="form-control" name="dateOfBirth" value="<c:out value='${customer.dateOfBirth}'/>">
                        </div>
                        <div class="col-12">
                            <label class="form-label fw-semibold">Address</label>
                            <input type="text" class="form-control" name="address" maxlength="255" value="<c:out value='${customer.address}'/>">
                        </div>
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">City</label>
                            <input type="text" class="form-control" name="city" maxlength="80" value="<c:out value='${customer.city}'/>">
                        </div>
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">State</label>
                            <input type="text" class="form-control" name="state" maxlength="80" value="<c:out value='${customer.state}'/>">
                        </div>
                        <div class="col-md-4">
                            <label class="form-label fw-semibold">PIN Code</label>
                            <input type="text" class="form-control" name="pincode" pattern="[1-9][0-9]{5}" value="<c:out value='${customer.pincode}'/>">
                        </div>
                    </div>
                    <button type="submit" class="btn btn-primary mt-4">Save Changes</button>
                </form>
            </c:if>

            <c:if test="${sessionScope.authUserRole == 'CAFE_OWNER'}">
                <form method="post" action="<c:url value='/profile'/>">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <div class="mb-3">
                        <span class="cs-badge cs-badge-${cafe.approvalStatus}"><c:out value="${cafe.approvalStatus}"/></span>
                        <span class="small text-muted ms-2">Approval status managed exclusively by administrators.</span>
                    </div>
                    <div class="row g-3">
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Owner Name</label>
                            <input type="text" class="form-control" name="ownerName" required maxlength="120" value="<c:out value='${cafe.ownerName}'/>">
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Cyber Café Name</label>
                            <input type="text" class="form-control" name="cafeName" required maxlength="150" value="<c:out value='${cafe.cafeName}'/>">
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Email (Read-Only)</label>
                            <input type="email" class="form-control" value="<c:out value='${cafe.ownerEmail}'/>" disabled>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">Mobile</label>
                            <input type="tel" class="form-control" name="mobile" required pattern="[6-9][0-9]{9}" value="<c:out value='${cafe.ownerMobile}'/>">
                        </div>
                        <div class="col-12">
                            <label class="form-label fw-semibold">Business Address</label>
                            <input type="text" class="form-control" name="businessAddress" required maxlength="255" value="<c:out value='${cafe.businessAddress}'/>">
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">City</label>
                            <input type="text" class="form-control" name="city" required maxlength="80" value="<c:out value='${cafe.city}'/>">
                        </div>
                        <div class="col-md-6">
                            <label class="form-label fw-semibold">PIN Code</label>
                            <input type="text" class="form-control" name="pincode" required pattern="[1-9][0-9]{5}" value="<c:out value='${cafe.pincode}'/>">
                        </div>
                        <div class="col-12">
                            <label class="form-label fw-semibold">Available Services</label>
                            <input type="text" class="form-control" name="availableServices" required maxlength="500" value="<c:out value='${cafe.availableServices}'/>">
                        </div>
                    </div>
                    <button type="submit" class="btn btn-primary mt-4">Update Business Profile</button>
                </form>
            </c:if>

            <c:if test="${sessionScope.authUserRole == 'ADMIN'}">
                <dl class="row mb-0">
                    <dt class="col-sm-3">Name</dt>
                    <dd class="col-sm-9"><c:out value="${sessionScope.authUserName}"/></dd>
                    <dt class="col-sm-3">Email</dt>
                    <dd class="col-sm-9"><c:out value="${sessionScope.authUserEmail}"/></dd>
                    <dt class="col-sm-3">Role</dt>
                    <dd class="col-sm-9"><span class="badge bg-primary">ADMIN</span></dd>
                </dl>
            </c:if>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

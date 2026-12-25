<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Cyber Café Owner Registration"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="row justify-content-center">
    <div class="col-lg-9">
        <div class="cs-card p-4">
            <h1 class="h4 fw-bold mb-1">Register Your Cyber Café</h1>
            <p class="text-muted small mb-4">
                All new registrations start with status <strong>PENDING</strong> and must be verified and approved by an Administrator
                before logging in or receiving service requests.
            </p>

            <form method="post" action="<c:url value='/cafe-register'/>" data-validate-password="true">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <div class="row g-3">
                    <div class="col-md-6">
                        <label for="ownerName" class="form-label fw-semibold">Owner Full Name *</label>
                        <input type="text" class="form-control" id="ownerName" name="ownerName" required maxlength="120"
                               value="<c:out value='${ownerName}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="cafeName" class="form-label fw-semibold">Cyber Café Name *</label>
                        <input type="text" class="form-control" id="cafeName" name="cafeName" required maxlength="150"
                               value="<c:out value='${cafeName}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="email" class="form-label fw-semibold">Business Email *</label>
                        <input type="email" class="form-control" id="email" name="email" required maxlength="150"
                               value="<c:out value='${email}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="mobile" class="form-label fw-semibold">Mobile Number (10-digit) *</label>
                        <input type="tel" class="form-control" id="mobile" name="mobile" required pattern="[6-9][0-9]{9}"
                               value="<c:out value='${mobile}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="password" class="form-label fw-semibold">Password *</label>
                        <input type="password" class="form-control" id="password" name="password" required minlength="8" maxlength="72">
                        <div class="form-text">8+ chars, uppercase, lowercase, digit &amp; special char.</div>
                    </div>
                    <div class="col-md-6">
                        <label for="confirmPassword" class="form-label fw-semibold">Confirm Password *</label>
                        <input type="password" class="form-control" id="confirmPassword" name="confirmPassword" required minlength="8" maxlength="72">
                    </div>
                    <div class="col-12">
                        <label for="businessAddress" class="form-label fw-semibold">Business Address *</label>
                        <input type="text" class="form-control" id="businessAddress" name="businessAddress" required maxlength="255"
                               value="<c:out value='${businessAddress}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="city" class="form-label fw-semibold">City *</label>
                        <input type="text" class="form-control" id="city" name="city" required maxlength="80"
                               value="<c:out value='${city}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="pincode" class="form-label fw-semibold">PIN Code *</label>
                        <input type="text" class="form-control" id="pincode" name="pincode" required pattern="[1-9][0-9]{5}"
                               value="<c:out value='${pincode}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="licenseNumber" class="form-label fw-semibold">Shop Act / License Number</label>
                        <input type="text" class="form-control" id="licenseNumber" name="licenseNumber" maxlength="80"
                               value="<c:out value='${licenseNumber}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="availableServices" class="form-label fw-semibold">Available Services *</label>
                        <input type="text" class="form-control" id="availableServices" name="availableServices" required maxlength="500"
                               value="<c:out value='${availableServices}'/>"
                               placeholder="MahaDBT, PAN, Aadhaar Assistance, Scanning, Printing">
                    </div>
                    <div class="col-12">
                        <label for="verificationInfo" class="form-label fw-semibold">Business Verification Information *</label>
                        <textarea class="form-control" id="verificationInfo" name="verificationInfo" rows="3" required maxlength="500"
                                  placeholder="Provide Shop Act / CSC / GST / local business proof details for admin review."><c:out value="${verificationInfo}"/></textarea>
                    </div>
                </div>
                <div class="mt-4 d-flex gap-2">
                    <button type="submit" class="btn btn-primary px-4">Submit for Admin Approval</button>
                    <a href="<c:url value='/login?portal=cafe'/>" class="btn btn-outline-secondary">Café Login</a>
                </div>
            </form>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

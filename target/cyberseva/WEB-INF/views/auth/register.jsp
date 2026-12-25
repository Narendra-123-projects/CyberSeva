<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Customer Registration"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="row justify-content-center">
    <div class="col-lg-8">
        <div class="cs-card p-4">
            <h1 class="h4 fw-bold mb-1">Create Customer Account</h1>
            <p class="text-muted small mb-4">Your account role is strictly assigned as <strong>CUSTOMER</strong> on the server.</p>

            <form method="post" action="<c:url value='/register'/>" data-validate-password="true">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <div class="row g-3">
                    <div class="col-md-6">
                        <label for="fullName" class="form-label fw-semibold">Full Name *</label>
                        <input type="text" class="form-control" id="fullName" name="fullName" required maxlength="120"
                               value="<c:out value='${fullName}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="email" class="form-label fw-semibold">Email Address *</label>
                        <input type="email" class="form-control" id="email" name="email" required maxlength="150"
                               value="<c:out value='${email}'/>">
                    </div>
                    <div class="col-md-6">
                        <label for="mobile" class="form-label fw-semibold">Mobile Number (10-digit) *</label>
                        <input type="tel" class="form-control" id="mobile" name="mobile" required pattern="[6-9][0-9]{9}"
                               value="<c:out value='${mobile}'/>" placeholder="9876543210">
                    </div>
                    <div class="col-md-6">
                        <label for="dateOfBirth" class="form-label fw-semibold">Date of Birth</label>
                        <input type="date" class="form-control" id="dateOfBirth" name="dateOfBirth"
                               value="<c:out value='${dateOfBirth}'/>">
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
                        <label for="address" class="form-label fw-semibold">Address</label>
                        <input type="text" class="form-control" id="address" name="address" maxlength="255"
                               value="<c:out value='${address}'/>">
                    </div>
                    <div class="col-md-4">
                        <label for="city" class="form-label fw-semibold">City</label>
                        <input type="text" class="form-control" id="city" name="city" maxlength="80"
                               value="<c:out value='${city}'/>">
                    </div>
                    <div class="col-md-4">
                        <label for="state" class="form-label fw-semibold">State</label>
                        <input type="text" class="form-control" id="state" name="state" maxlength="80"
                               value="<c:out value='${state}'/>">
                    </div>
                    <div class="col-md-4">
                        <label for="pincode" class="form-label fw-semibold">PIN Code</label>
                        <input type="text" class="form-control" id="pincode" name="pincode" pattern="[1-9][0-9]{5}"
                               value="<c:out value='${pincode}'/>" placeholder="411001">
                    </div>
                </div>
                <div class="mt-4 d-flex gap-2">
                    <button type="submit" class="btn btn-primary px-4">Register Account</button>
                    <a href="<c:url value='/login?portal=customer'/>" class="btn btn-outline-secondary">Already registered? Sign In</a>
                </div>
            </form>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Welcome"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="cs-hero px-4 px-md-5 mb-4">
    <div class="row align-items-center g-4">
        <div class="col-lg-8">
            <h1 class="display-5 fw-bold mb-3">CyberSeva: Secure Online Cyber Café Assistance</h1>
            <p class="lead mb-4">
                Submit documents safely online, get assigned to a verified local cyber café, track progress in real time,
                and download your completion acknowledgement &mdash; all protected by enterprise-grade application security.
            </p>
            <div class="d-flex flex-wrap gap-2">
                <a href="<c:url value='/services'/>" class="btn btn-light btn-lg text-primary fw-semibold">Explore Services</a>
                <a href="<c:url value='/register'/>" class="btn btn-outline-light btn-lg">Customer Sign Up</a>
                <a href="<c:url value='/cafe-register'/>" class="btn btn-outline-light btn-lg">Register Cyber Café</a>
            </div>
        </div>
        <div class="col-lg-4">
            <div class="bg-white text-dark rounded-3 p-3 shadow-sm">
                <h2 class="h6 fw-bold text-primary mb-2">How It Works</h2>
                <ol class="small mb-0 ps-3">
                    <li class="mb-1">Customer picks a service &amp; views dynamic document checklist.</li>
                    <li class="mb-1">Mandatory &amp; optional documents are securely uploaded outside the web root.</li>
                    <li class="mb-1">Admin verifies and assigns the request to an approved cyber café.</li>
                    <li>Café processes the request and uploads an acknowledgement for download.</li>
                </ol>
            </div>
        </div>
    </div>
</section>

<c:if test="${not empty dbWarning}">
    <div class="alert alert-warning"><c:out value="${dbWarning}"/></div>
</c:if>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h2 class="h4 fw-bold mb-0">Popular Assisted Services</h2>
    <a href="<c:url value='/services'/>" class="btn btn-outline-primary btn-sm">View All Services</a>
</div>

<div class="row g-3 mb-4">
    <c:forEach var="svc" items="${services}">
        <div class="col-md-6 col-lg-4">
            <div class="cs-card p-3 h-100 d-flex flex-column">
                <div class="d-flex justify-content-between align-items-start mb-2">
                    <span class="badge bg-info-subtle text-info-emphasis"><c:out value="${svc.category}"/></span>
                    <span class="fw-bold text-primary">₹<c:out value="${svc.serviceFee}"/></span>
                </div>
                <h3 class="h5 fw-bold"><c:out value="${svc.name}"/></h3>
                <p class="small text-muted flex-grow-1"><c:out value="${svc.description}"/></p>
                <div class="small text-secondary mb-3">
                    Est. <c:out value="${svc.estimatedDays}"/> day(s) &bull;
                    <c:out value="${svc.requiredDocuments.size()}"/> required/optional document(s)
                </div>
                <div class="d-flex gap-2">
                    <a href="<c:url value='/service-details?id=${svc.id}'/>" class="btn btn-outline-primary btn-sm flex-grow-1">View Checklist</a>
                    <a href="<c:url value='/customer/requests/new?serviceId=${svc.id}'/>" class="btn btn-primary btn-sm flex-grow-1">Apply Now</a>
                </div>
            </div>
        </div>
    </c:forEach>
</div>

<div class="cs-card p-4">
    <h2 class="h5 fw-bold mb-3">Built with Real Application Security Controls</h2>
    <div class="row g-3 small">
        <div class="col-md-4"><strong>SQL Injection Defense:</strong> 100% JDBC PreparedStatements and allowlisted identifiers.</div>
        <div class="col-md-4"><strong>Document Security:</strong> Magic-byte checks, UUID names, outside-webroot storage, path-traversal protection &amp; expiry.</div>
        <div class="col-md-4"><strong>Access Control:</strong> Server-side RBAC, ownership checks (IDOR prevention), BCrypt, CSRF tokens &amp; rate limiting.</div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

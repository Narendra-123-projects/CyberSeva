<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${service.name}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<nav aria-label="breadcrumb" class="mb-3">
    <ol class="breadcrumb">
        <li class="breadcrumb-item"><a href="<c:url value='/services'/>">Services</a></li>
        <li class="breadcrumb-item active"><c:out value="${service.name}"/></li>
    </ol>
</nav>

<div class="row g-4">
    <div class="col-lg-8">
        <div class="cs-card p-4 mb-4">
            <span class="badge bg-info-subtle text-info-emphasis mb-2"><c:out value="${service.category}"/></span>
            <h1 class="h3 fw-bold"><c:out value="${service.name}"/></h1>
            <p class="text-muted"><c:out value="${service.description}"/></p>
            <hr>
            <h2 class="h6 fw-bold">Eligibility Criteria</h2>
            <p><c:out value="${service.eligibilityCriteria}"/></p>
            <h2 class="h6 fw-bold">Service Instructions</h2>
            <p><c:out value="${service.instructions}"/></p>
        </div>

        <div class="cs-card p-4">
            <h2 class="h5 fw-bold mb-3">Required &amp; Optional Documents Checklist</h2>
            <div class="table-responsive">
                <table class="table table-hover align-middle">
                    <thead class="table-light">
                    <tr>
                        <th>Document</th>
                        <th>Requirement</th>
                        <th>Allowed Types</th>
                        <th>Max Size</th>
                        <th>Instructions</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="doc" items="${service.requiredDocuments}">
                        <tr>
                            <td class="fw-semibold"><c:out value="${doc.documentName}"/></td>
                            <td>
                                <span class="badge ${doc.mandatory ? 'bg-danger' : 'bg-secondary'}">
                                    <c:out value="${doc.mandatory ? 'Mandatory' : 'Optional'}"/>
                                </span>
                            </td>
                            <td><span class="cs-mono"><c:out value="${doc.allowedTypes}"/></span></td>
                            <td><c:out value="${doc.maxSizeKb}"/> KB</td>
                            <td class="small text-muted"><c:out value="${doc.instructions}"/></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty service.requiredDocuments}">
                        <tr><td colspan="5" class="text-center text-muted">No documents configured.</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <div class="col-lg-4">
        <div class="cs-card p-4">
            <h2 class="h5 fw-bold mb-3">Service Summary</h2>
            <dl class="row small mb-4">
                <dt class="col-6 text-muted">Service Code</dt>
                <dd class="col-6 cs-mono"><c:out value="${service.code}"/></dd>
                <dt class="col-6 text-muted">Assisted Fee</dt>
                <dd class="col-6 fw-bold text-success">₹<c:out value="${service.serviceFee}"/></dd>
                <dt class="col-6 text-muted">Est. Turnaround</dt>
                <dd class="col-6"><c:out value="${service.estimatedDays}"/> working day(s)</dd>
            </dl>
            <a href="<c:url value='/customer/requests/new?serviceId=${service.id}'/>" class="btn btn-primary w-100">
                Upload Documents &amp; Submit Request
            </a>
            <p class="small text-muted mt-3 mb-0">
                Reminder: This request is processed by a CyberSeva-approved cyber café operator; it is not directly submitted to a government portal.
            </p>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

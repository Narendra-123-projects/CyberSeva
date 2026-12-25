<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Available Services"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-4">
    <div>
        <h1 class="h3 fw-bold mb-1">Assisted Digital Services</h1>
        <p class="text-muted mb-0">Every service's required document checklist is loaded dynamically from MySQL.</p>
    </div>
</div>

<div class="row g-3">
    <c:forEach var="svc" items="${services}">
        <div class="col-md-6">
            <div class="cs-card p-4 h-100 d-flex flex-column">
                <div class="d-flex justify-content-between mb-2">
                    <span class="badge bg-primary-subtle text-primary"><c:out value="${svc.category}"/></span>
                    <span class="fw-bold text-success">Service Fee: ₹<c:out value="${svc.serviceFee}"/></span>
                </div>
                <h2 class="h5 fw-bold"><c:out value="${svc.name}"/></h2>
                <p class="text-muted small"><c:out value="${svc.description}"/></p>
                <div class="small mb-2"><strong>Eligibility:</strong> <c:out value="${svc.eligibilityCriteria}"/></div>
                <div class="small mb-3">
                    <strong>Documents Required (<c:out value="${svc.requiredDocuments.size()}"/>):</strong>
                    <ul class="mb-0 mt-1">
                        <c:forEach var="doc" items="${svc.requiredDocuments}">
                            <li>
                                <c:out value="${doc.documentName}"/>
                                <span class="badge ${doc.mandatory ? 'bg-danger' : 'bg-secondary'} ms-1">
                                    <c:out value="${doc.mandatory ? 'Mandatory' : 'Optional'}"/>
                                </span>
                            </li>
                        </c:forEach>
                    </ul>
                </div>
                <div class="mt-auto d-flex gap-2">
                    <a href="<c:url value='/service-details?id=${svc.id}'/>" class="btn btn-outline-primary btn-sm">Full Details</a>
                    <a href="<c:url value='/customer/requests/new?serviceId=${svc.id}'/>" class="btn btn-primary btn-sm">Submit Request</a>
                </div>
            </div>
        </div>
    </c:forEach>
    <c:if test="${empty services}">
        <div class="col-12"><div class="alert alert-info">No active services are configured yet.</div></div>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

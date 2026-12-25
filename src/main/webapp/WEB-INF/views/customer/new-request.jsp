<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="New Service Request"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h1 class="h3 fw-bold mb-1">Submit New Service Request</h1>
<p class="text-muted small mb-4">Select a service to dynamically load its required &amp; optional documents from MySQL. Allowed formats are validated by file signature (magic bytes), not just extension.</p>

<div class="cs-card p-4">
    <form method="post" action="<c:url value='/customer/requests/new'/>" enctype="multipart/form-data">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

        <div class="mb-4">
            <label for="serviceSelect" class="form-label fw-semibold">Select Service *</label>
            <select id="serviceSelect" name="serviceId" class="form-select" required>
                <c:forEach var="svc" items="${services}">
                    <option value="${svc.id}" ${selectedService.id == svc.id ? 'selected' : ''}>
                        <c:out value="${svc.name}"/> (₹<c:out value="${svc.serviceFee}"/>)
                    </option>
                </c:forEach>
            </select>
        </div>

        <h2 class="h5 fw-bold mb-3">Required Documents Checklist</h2>
        <div id="dynamicChecklistContainer" data-checklist-url="<c:url value='/services'/>" class="mb-4">
            <c:forEach var="doc" items="${selectedService.requiredDocuments}">
                <div class="cs-doc-item ${doc.mandatory ? 'mandatory' : ''}">
                    <div class="d-flex justify-content-between align-items-center mb-2 flex-wrap gap-2">
                        <label class="form-label fw-semibold mb-0" for="doc_${doc.id}"><c:out value="${doc.documentName}"/></label>
                        <span class="badge ${doc.mandatory ? 'bg-danger' : 'bg-secondary'}">
                            <c:out value="${doc.mandatory ? 'Mandatory' : 'Optional'}"/>
                        </span>
                    </div>
                    <c:if test="${not empty doc.instructions}">
                        <div class="text-muted small mb-2"><c:out value="${doc.instructions}"/></div>
                    </c:if>
                    <input type="file" class="form-control" id="doc_${doc.id}" name="doc_${doc.id}"
                           ${doc.mandatory ? 'required' : ''} accept=".pdf,.jpg,.jpeg,.png">
                    <div class="form-text">Allowed: <c:out value="${doc.allowedTypes}"/> | Max size: <c:out value="${doc.maxSizeKb}"/> KB</div>
                </div>
            </c:forEach>
        </div>

        <div class="mb-4">
            <label for="customerNotes" class="form-label fw-semibold">Additional Notes (Optional)</label>
            <textarea id="customerNotes" name="customerNotes" class="form-control" rows="3" maxlength="1000"
                      placeholder="Any helpful context for the cyber café operator..."></textarea>
        </div>

        <div class="d-flex gap-2">
            <button type="submit" class="btn btn-primary px-4">Submit Request Securely</button>
            <a href="<c:url value='/customer/dashboard'/>" class="btn btn-outline-secondary">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

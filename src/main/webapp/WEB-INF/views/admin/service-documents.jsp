<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Document Checklist - ${service.name}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<nav aria-label="breadcrumb" class="mb-3">
    <ol class="breadcrumb">
        <li class="breadcrumb-item"><a href="<c:url value='/admin/services'/>">Services</a></li>
        <li class="breadcrumb-item active"><c:out value="${service.name}"/> Documents</li>
    </ol>
</nav>

<h1 class="h3 fw-bold mb-3">Configure Documents: <c:out value="${service.name}"/></h1>

<div class="cs-card p-4 mb-4">
    <h2 class="h5 fw-bold mb-3">Add Document Requirement</h2>
    <form method="post" action="<c:url value='/admin/service-documents'/>">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="action" value="add">
        <input type="hidden" name="serviceId" value="${service.id}">
        <div class="row g-3">
            <div class="col-md-3">
                <label class="form-label small fw-semibold">Document Code *</label>
                <input type="text" name="documentCode" class="form-control form-control-sm" required maxlength="40" placeholder="AADHAAR_CARD">
            </div>
            <div class="col-md-4">
                <label class="form-label small fw-semibold">Document Name *</label>
                <input type="text" name="documentName" class="form-control form-control-sm" required maxlength="150" placeholder="Aadhaar Card">
            </div>
            <div class="col-md-3">
                <label class="form-label small fw-semibold">Allowed Types</label>
                <input type="text" name="allowedTypes" class="form-control form-control-sm" value="PDF,JPG,PNG" required>
            </div>
            <div class="col-md-2">
                <label class="form-label small fw-semibold">Max Size (KB)</label>
                <input type="number" name="maxSizeKb" class="form-control form-control-sm" value="2048" min="50" max="5120" required>
            </div>
            <div class="col-md-7">
                <label class="form-label small fw-semibold">Instructions</label>
                <input type="text" name="instructions" class="form-control form-control-sm" maxlength="500" placeholder="Clear scanned front and back copy.">
            </div>
            <div class="col-md-2">
                <label class="form-label small fw-semibold">Order</label>
                <input type="number" name="displayOrder" class="form-control form-control-sm" value="1" min="1" max="100" required>
            </div>
            <div class="col-md-3 d-flex align-items-end">
                <div class="form-check">
                    <input class="form-check-input" type="checkbox" id="mandatoryAdd" name="mandatory" checked>
                    <label class="form-check-label small fw-semibold" for="mandatoryAdd">Mandatory Document</label>
                </div>
            </div>
        </div>
        <button type="submit" class="btn btn-primary btn-sm mt-3">Add Requirement</button>
    </form>
</div>

<div class="cs-card p-3">
    <h2 class="h5 fw-bold mb-3">Configured Document Requirements</h2>
    <div class="table-responsive">
        <table class="table table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Order</th>
                <th>Code</th>
                <th>Name</th>
                <th>Mandatory</th>
                <th>Types / Max</th>
                <th>Instructions</th>
                <th>Status</th>
                <th>Action</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="d" items="${service.requiredDocuments}">
                <tr>
                    <td><c:out value="${d.displayOrder}"/></td>
                    <td class="cs-mono"><c:out value="${d.documentCode}"/></td>
                    <td class="fw-semibold"><c:out value="${d.documentName}"/></td>
                    <td>
                        <span class="badge ${d.mandatory ? 'bg-danger' : 'bg-secondary'}">
                            <c:out value="${d.mandatory ? 'Mandatory' : 'Optional'}"/>
                        </span>
                    </td>
                    <td><span class="cs-mono"><c:out value="${d.allowedTypes}"/></span> / <c:out value="${d.maxSizeKb}"/> KB</td>
                    <td class="text-muted"><c:out value="${d.instructions}"/></td>
                    <td>
                        <span class="badge ${d.active ? 'bg-success' : 'bg-secondary'}">
                            <c:out value="${d.active ? 'ACTIVE' : 'INACTIVE'}"/>
                        </span>
                    </td>
                    <td>
                        <form method="post" action="<c:url value='/admin/service-documents'/>">
                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="action" value="toggle">
                            <input type="hidden" name="serviceId" value="${service.id}">
                            <input type="hidden" name="docId" value="${d.id}">
                            <input type="hidden" name="active" value="${!d.active}">
                            <button type="submit" class="btn btn-outline-secondary btn-sm">
                                <c:out value="${d.active ? 'Deactivate' : 'Activate'}"/>
                            </button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty service.requiredDocuments}">
                <tr><td colspan="8" class="text-center text-muted py-3">No documents configured for this service yet.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

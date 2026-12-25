<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Manage Services"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h1 class="h3 fw-bold mb-3">Service Catalog Management</h1>

<div class="cs-card p-4 mb-4">
    <h2 class="h5 fw-bold mb-3">Add New Service</h2>
    <form method="post" action="<c:url value='/admin/services'/>">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="action" value="create">
        <div class="row g-3">
            <div class="col-md-3">
                <label class="form-label small fw-semibold">Service Code *</label>
                <input type="text" name="code" class="form-control form-control-sm" required maxlength="40" placeholder="PASSPORT_ASSIST">
            </div>
            <div class="col-md-5">
                <label class="form-label small fw-semibold">Service Name *</label>
                <input type="text" name="name" class="form-control form-control-sm" required maxlength="150">
            </div>
            <div class="col-md-4">
                <label class="form-label small fw-semibold">Category *</label>
                <input type="text" name="category" class="form-control form-control-sm" required maxlength="80" placeholder="Scholarship / Identity / Forms">
            </div>
            <div class="col-md-6">
                <label class="form-label small fw-semibold">Description *</label>
                <textarea name="description" class="form-control form-control-sm" rows="2" required maxlength="2000"></textarea>
            </div>
            <div class="col-md-6">
                <label class="form-label small fw-semibold">Eligibility Criteria *</label>
                <textarea name="eligibilityCriteria" class="form-control form-control-sm" rows="2" required maxlength="2000"></textarea>
            </div>
            <div class="col-md-6">
                <label class="form-label small fw-semibold">Service Instructions *</label>
                <textarea name="instructions" class="form-control form-control-sm" rows="2" required maxlength="2000"></textarea>
            </div>
            <div class="col-md-3">
                <label class="form-label small fw-semibold">Service Fee (₹) *</label>
                <input type="number" step="0.01" min="0" name="serviceFee" class="form-control form-control-sm" required value="50.00">
            </div>
            <div class="col-md-3">
                <label class="form-label small fw-semibold">Estimated Days *</label>
                <input type="number" min="1" max="90" name="estimatedDays" class="form-control form-control-sm" required value="3">
            </div>
        </div>
        <button type="submit" class="btn btn-primary btn-sm mt-3">Create Service</button>
    </form>
</div>

<div class="cs-card p-3">
    <h2 class="h5 fw-bold mb-3">Existing Services</h2>
    <div class="table-responsive">
        <table class="table table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Code</th>
                <th>Service</th>
                <th>Category</th>
                <th>Fee</th>
                <th>Docs</th>
                <th>Status</th>
                <th>Actions</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="s" items="${services}">
                <tr>
                    <td class="cs-mono"><c:out value="${s.code}"/></td>
                    <td class="fw-semibold"><c:out value="${s.name}"/></td>
                    <td><c:out value="${s.category}"/></td>
                    <td>₹<c:out value="${s.serviceFee}"/></td>
                    <td><c:out value="${s.requiredDocuments.size()}"/></td>
                    <td>
                        <span class="badge ${s.active ? 'bg-success' : 'bg-secondary'}">
                            <c:out value="${s.active ? 'ACTIVE' : 'INACTIVE'}"/>
                        </span>
                    </td>
                    <td>
                        <div class="d-flex gap-1">
                            <a href="<c:url value='/admin/service-documents?serviceId=${s.id}'/>" class="btn btn-primary btn-sm">Configure Docs</a>
                            <form method="post" action="<c:url value='/admin/services'/>">
                                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="action" value="toggle">
                                <input type="hidden" name="serviceId" value="${s.id}">
                                <input type="hidden" name="active" value="${!s.active}">
                                <button type="submit" class="btn btn-outline-secondary btn-sm">
                                    <c:out value="${s.active ? 'Deactivate' : 'Activate'}"/>
                                </button>
                            </form>
                        </div>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="All Service Requests"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
    <h1 class="h3 fw-bold mb-0">All Customer Service Requests</h1>
    <form method="get" action="<c:url value='/admin/requests'/>" class="d-flex gap-2">
        <select name="status" class="form-select form-select-sm">
            <option value="">All Statuses</option>
            <option value="PENDING" ${filterStatus == 'PENDING' ? 'selected' : ''}>PENDING</option>
            <option value="UNDER_REVIEW" ${filterStatus == 'UNDER_REVIEW' ? 'selected' : ''}>UNDER_REVIEW</option>
            <option value="APPROVED" ${filterStatus == 'APPROVED' ? 'selected' : ''}>APPROVED</option>
            <option value="ASSIGNED" ${filterStatus == 'ASSIGNED' ? 'selected' : ''}>ASSIGNED</option>
            <option value="IN_PROGRESS" ${filterStatus == 'IN_PROGRESS' ? 'selected' : ''}>IN_PROGRESS</option>
            <option value="COMPLETED" ${filterStatus == 'COMPLETED' ? 'selected' : ''}>COMPLETED</option>
            <option value="REJECTED" ${filterStatus == 'REJECTED' ? 'selected' : ''}>REJECTED</option>
        </select>
        <button type="submit" class="btn btn-outline-primary btn-sm">Filter</button>
    </form>
</div>

<div class="cs-card p-3">
    <div class="table-responsive">
        <table class="table table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Request #</th>
                <th>Customer</th>
                <th>Service</th>
                <th>Assigned Café</th>
                <th>Status</th>
                <th>Submitted</th>
                <th>Action</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="r" items="${requests}">
                <tr>
                    <td class="cs-mono fw-semibold"><c:out value="${r.requestNumber}"/></td>
                    <td><c:out value="${r.customerName}"/></td>
                    <td><c:out value="${r.serviceName}"/></td>
                    <td><c:out value="${not empty r.assignedCafeName ? r.assignedCafeName : 'Unassigned'}"/></td>
                    <td><span class="cs-badge cs-badge-${r.status}"><c:out value="${r.status}"/></span></td>
                    <td><c:out value="${r.createdAt}"/></td>
                    <td><a href="<c:url value='/requests/view?id=${r.id}'/>" class="btn btn-primary btn-sm">Manage</a></td>
                </tr>
            </c:forEach>
            <c:if test="${empty requests}">
                <tr><td colspan="7" class="text-center text-muted py-4">No requests match this filter.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

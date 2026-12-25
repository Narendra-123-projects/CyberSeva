<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Cyber Café Dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
    <div>
        <h1 class="h3 fw-bold mb-0"><c:out value="${cafe.cafeName}"/></h1>
        <p class="text-muted small mb-0">
            Owner: <c:out value="${cafe.ownerName}"/> &bull; <c:out value="${cafe.city}"/> (<c:out value="${cafe.pincode}"/>) &bull;
            <span class="cs-badge cs-badge-${cafe.approvalStatus}"><c:out value="${cafe.approvalStatus}"/></span>
        </p>
    </div>
    <a href="<c:url value='/cafe/requests'/>" class="btn btn-primary">Manage Assigned Requests</a>
</div>

<div class="row g-3 mb-4">
    <div class="col-md-3">
        <div class="cs-stat-card">
            <div class="cs-stat-value"><c:out value="${assignedCount}"/></div>
            <div class="cs-stat-label">Total Assigned</div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="cs-stat-card warning">
            <div class="cs-stat-value"><c:out value="${pendingCount}"/></div>
            <div class="cs-stat-label">Awaiting Processing</div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="cs-stat-card accent">
            <div class="cs-stat-value"><c:out value="${inProgressCount}"/></div>
            <div class="cs-stat-label">In Progress</div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="cs-stat-card success">
            <div class="cs-stat-value"><c:out value="${completedCount}"/></div>
            <div class="cs-stat-label">Completed</div>
        </div>
    </div>
</div>

<div class="row g-4">
    <div class="col-lg-8">
        <div class="cs-card p-4">
            <h2 class="h5 fw-bold mb-3">Assigned Customer Requests</h2>
            <div class="table-responsive">
                <table class="table table-hover align-middle small">
                    <thead class="table-light">
                    <tr>
                        <th>Request #</th>
                        <th>Customer</th>
                        <th>Service</th>
                        <th>Status</th>
                        <th>Action</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="r" items="${requests}">
                        <tr>
                            <td class="cs-mono fw-semibold"><c:out value="${r.requestNumber}"/></td>
                            <td><c:out value="${r.customerName}"/></td>
                            <td><c:out value="${r.serviceName}"/></td>
                            <td><span class="cs-badge cs-badge-${r.status}"><c:out value="${r.status}"/></span></td>
                            <td><a href="<c:url value='/requests/view?id=${r.id}'/>" class="btn btn-outline-primary btn-sm">Process</a></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty requests}">
                        <tr><td colspan="5" class="text-center text-muted py-3">No service requests assigned to your café yet.</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
    <div class="col-lg-4">
        <div class="cs-card p-4">
            <h2 class="h6 fw-bold mb-3">Notifications (<c:out value="${unreadCount}"/> unread)</h2>
            <c:forEach var="n" items="${notifications}">
                <div class="border-bottom pb-2 mb-2 small">
                    <div class="fw-semibold"><c:out value="${n.title}"/></div>
                    <div class="text-muted"><c:out value="${n.message}"/></div>
                </div>
            </c:forEach>
            <c:if test="${empty notifications}">
                <p class="small text-muted mb-0">No notifications yet.</p>
            </c:if>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

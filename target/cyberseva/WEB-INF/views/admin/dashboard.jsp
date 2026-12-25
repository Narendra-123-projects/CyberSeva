<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Admin Dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-2">
    <div>
        <h1 class="h3 fw-bold mb-0">Administrator Dashboard</h1>
        <p class="text-muted small mb-0">Verify cyber cafés, configure dynamic service document checklists, assign requests, and monitor security logs.</p>
    </div>
    <div class="d-flex gap-2">
        <a href="<c:url value='/admin/cafes'/>" class="btn btn-outline-primary btn-sm">Review Cafés</a>
        <a href="<c:url value='/admin/services'/>" class="btn btn-primary btn-sm">Manage Services</a>
    </div>
</div>

<div class="row g-3 mb-4">
    <div class="col-md-4 col-lg-2">
        <div class="cs-stat-card">
            <div class="cs-stat-value"><c:out value="${customerCount}"/></div>
            <div class="cs-stat-label">Customers</div>
        </div>
    </div>
    <div class="col-md-4 col-lg-2">
        <div class="cs-stat-card warning">
            <div class="cs-stat-value"><c:out value="${pendingCafesCount}"/></div>
            <div class="cs-stat-label">Pending Cafés</div>
        </div>
    </div>
    <div class="col-md-4 col-lg-2">
        <div class="cs-stat-card accent">
            <div class="cs-stat-value"><c:out value="${approvedCafesCount}"/></div>
            <div class="cs-stat-label">Approved Cafés</div>
        </div>
    </div>
    <div class="col-md-4 col-lg-2">
        <div class="cs-stat-card">
            <div class="cs-stat-value"><c:out value="${activeServicesCount}"/></div>
            <div class="cs-stat-label">Active Services</div>
        </div>
    </div>
    <div class="col-md-4 col-lg-2">
        <div class="cs-stat-card warning">
            <div class="cs-stat-value"><c:out value="${pendingRequestsCount}"/></div>
            <div class="cs-stat-label">Pending Requests</div>
        </div>
    </div>
    <div class="col-md-4 col-lg-2">
        <div class="cs-stat-card success">
            <div class="cs-stat-value"><c:out value="${completedRequestsCount}"/></div>
            <div class="cs-stat-label">Completed</div>
        </div>
    </div>
</div>

<div class="row g-4">
    <div class="col-lg-7">
        <div class="cs-card p-4 mb-4">
            <div class="d-flex justify-content-between align-items-center mb-3">
                <h2 class="h5 fw-bold mb-0">Recent Service Requests</h2>
                <a href="<c:url value='/admin/requests'/>" class="btn btn-outline-primary btn-sm">View All</a>
            </div>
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
                    <c:forEach var="r" items="${requests}" end="7">
                        <tr>
                            <td class="cs-mono fw-semibold"><c:out value="${r.requestNumber}"/></td>
                            <td><c:out value="${r.customerName}"/></td>
                            <td><c:out value="${r.serviceName}"/></td>
                            <td><span class="cs-badge cs-badge-${r.status}"><c:out value="${r.status}"/></span></td>
                            <td><a href="<c:url value='/requests/view?id=${r.id}'/>" class="btn btn-outline-primary btn-sm">Review</a></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty requests}">
                        <tr><td colspan="5" class="text-center text-muted">No requests submitted yet.</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <div class="col-lg-5">
        <div class="cs-card p-4">
            <div class="d-flex justify-content-between align-items-center mb-3">
                <h2 class="h5 fw-bold mb-0">Recent Security &amp; Audit Logs</h2>
                <a href="<c:url value='/admin/logs'/>" class="btn btn-outline-secondary btn-sm">All Logs</a>
            </div>
            <div class="small">
                <c:forEach var="log" items="${recentLogs}">
                    <div class="border-bottom py-2">
                        <div class="d-flex justify-content-between">
                            <span class="cs-mono fw-semibold text-primary"><c:out value="${log.action}"/></span>
                            <span class="text-muted"><c:out value="${log.ipAddress}"/></span>
                        </div>
                        <div class="text-muted"><c:out value="${log.actorEmail}"/> &mdash; <c:out value="${log.details}"/></div>
                    </div>
                </c:forEach>
                <c:if test="${empty recentLogs}">
                    <p class="text-muted mb-0">No activity recorded yet.</p>
                </c:if>
            </div>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

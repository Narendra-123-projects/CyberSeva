<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Security & Activity Logs"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
    <h1 class="h3 fw-bold mb-0">Security &amp; Activity Audit Logs</h1>
    <div class="d-flex gap-2">
        <form method="get" action="<c:url value='/admin/logs'/>" class="d-flex gap-2">
            <input type="text" name="actionFilter" class="form-control form-control-sm"
                   value="<c:out value='${actionFilter}'/>" placeholder="Filter action (e.g. CSRF_BLOCKED)">
            <button type="submit" class="btn btn-outline-primary btn-sm">Filter</button>
        </form>
        <form method="post" action="<c:url value='/admin/logs'/>" data-confirm="Purge all expired document files from disk now?">
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <button type="submit" class="btn btn-warning btn-sm">Run Retention Purge</button>
        </form>
    </div>
</div>

<div class="cs-card p-3">
    <div class="table-responsive">
        <table class="table table-sm table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Time</th>
                <th>Action</th>
                <th>Actor</th>
                <th>Entity</th>
                <th>IP</th>
                <th>Details</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="l" items="${logs}">
                <tr>
                    <td class="text-nowrap"><c:out value="${l.createdAt}"/></td>
                    <td class="cs-mono fw-semibold text-primary"><c:out value="${l.action}"/></td>
                    <td><c:out value="${l.actorEmail}"/></td>
                    <td class="cs-mono"><c:out value="${l.entityType}"/>#<c:out value="${l.entityId}"/></td>
                    <td class="cs-mono"><c:out value="${l.ipAddress}"/></td>
                    <td class="text-muted"><c:out value="${l.details}"/></td>
                </tr>
            </c:forEach>
            <c:if test="${empty logs}">
                <tr><td colspan="6" class="text-center text-muted py-4">No audit log records found.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

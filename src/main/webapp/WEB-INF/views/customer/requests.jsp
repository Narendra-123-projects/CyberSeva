<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="My Service Requests"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h1 class="h3 fw-bold mb-0">My Service Requests</h1>
    <a href="<c:url value='/customer/requests/new'/>" class="btn btn-primary btn-sm">+ New Request</a>
</div>

<div class="cs-card p-3">
    <div class="table-responsive">
        <table class="table table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Request #</th>
                <th>Service</th>
                <th>Assigned Café</th>
                <th>Status</th>
                <th>Submitted</th>
                <th>Acknowledgement</th>
                <th>Action</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="r" items="${requests}">
                <tr>
                    <td class="cs-mono fw-semibold"><c:out value="${r.requestNumber}"/></td>
                    <td><c:out value="${r.serviceName}"/></td>
                    <td><c:out value="${not empty r.assignedCafeName ? r.assignedCafeName : 'Pending assignment'}"/></td>
                    <td><span class="cs-badge cs-badge-${r.status}"><c:out value="${r.status}"/></span></td>
                    <td><c:out value="${r.createdAt}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${r.hasAcknowledgement}"><span class="badge bg-success">Ready</span></c:when>
                            <c:otherwise><span class="text-muted">-</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td><a href="<c:url value='/requests/view?id=${r.id}'/>" class="btn btn-outline-primary btn-sm">Open</a></td>
                </tr>
            </c:forEach>
            <c:if test="${empty requests}">
                <tr><td colspan="7" class="text-center text-muted py-4">You have not submitted any service requests yet.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

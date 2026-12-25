<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Assigned Requests"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h1 class="h3 fw-bold mb-3">Assigned Service Requests</h1>
<div class="cs-card p-3">
    <div class="table-responsive">
        <table class="table table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Request #</th>
                <th>Customer</th>
                <th>Service</th>
                <th>Assigned On</th>
                <th>Status</th>
                <th>Acknowledgement</th>
                <th>Action</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="r" items="${requests}">
                <tr>
                    <td class="cs-mono fw-semibold"><c:out value="${r.requestNumber}"/></td>
                    <td><c:out value="${r.customerName}"/></td>
                    <td><c:out value="${r.serviceName}"/></td>
                    <td><c:out value="${r.assignedAt}"/></td>
                    <td><span class="cs-badge cs-badge-${r.status}"><c:out value="${r.status}"/></span></td>
                    <td>
                        <c:choose>
                            <c:when test="${r.hasAcknowledgement}"><span class="badge bg-success">Uploaded</span></c:when>
                            <c:otherwise><span class="text-muted">Pending</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td><a href="<c:url value='/requests/view?id=${r.id}'/>" class="btn btn-primary btn-sm">Open &amp; Process</a></td>
                </tr>
            </c:forEach>
            <c:if test="${empty requests}">
                <tr><td colspan="7" class="text-center text-muted py-4">No requests are currently assigned to your café.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

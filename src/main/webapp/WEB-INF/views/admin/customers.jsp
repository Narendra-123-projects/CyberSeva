<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Registered Customers"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h1 class="h3 fw-bold mb-3">Registered Customers</h1>
<div class="cs-card p-3">
    <div class="table-responsive">
        <table class="table table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Mobile</th>
                <th>City / State</th>
                <th>PIN</th>
                <th>Status</th>
                <th>Joined</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="c" items="${customers}">
                <tr>
                    <td class="fw-semibold"><c:out value="${c.fullName}"/></td>
                    <td><c:out value="${c.email}"/></td>
                    <td><c:out value="${c.mobile}"/></td>
                    <td><c:out value="${c.city}"/> <c:out value="${c.state}"/></td>
                    <td><c:out value="${c.pincode}"/></td>
                    <td><span class="cs-badge cs-badge-${c.status}"><c:out value="${c.status}"/></span></td>
                    <td><c:out value="${c.createdAt}"/></td>
                </tr>
            </c:forEach>
            <c:if test="${empty customers}">
                <tr><td colspan="7" class="text-center text-muted py-4">No customers registered yet.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

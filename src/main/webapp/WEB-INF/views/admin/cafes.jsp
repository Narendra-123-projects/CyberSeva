<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Cyber Café Registrations"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h1 class="h3 fw-bold mb-3">Cyber Café Registrations &amp; Approval</h1>
<div class="cs-card p-3">
    <div class="table-responsive">
        <table class="table table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Café Details</th>
                <th>Owner</th>
                <th>Location</th>
                <th>Services &amp; Verification</th>
                <th>Status</th>
                <th>Admin Decision</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="c" items="${cafes}">
                <tr>
                    <td>
                        <div class="fw-bold"><c:out value="${c.cafeName}"/></div>
                        <div class="text-muted">Lic: <c:out value="${not empty c.licenseNumber ? c.licenseNumber : 'N/A'}"/></div>
                    </td>
                    <td>
                        <div><c:out value="${c.ownerName}"/></div>
                        <div class="text-muted"><c:out value="${c.ownerEmail}"/></div>
                        <div class="text-muted"><c:out value="${c.ownerMobile}"/></div>
                    </td>
                    <td>
                        <c:out value="${c.businessAddress}"/><br>
                        <c:out value="${c.city}"/> - <c:out value="${c.pincode}"/>
                    </td>
                    <td>
                        <div><strong>Services:</strong> <c:out value="${c.availableServices}"/></div>
                        <div class="text-muted"><strong>Proof:</strong> <c:out value="${c.verificationInfo}"/></div>
                    </td>
                    <td>
                        <span class="cs-badge cs-badge-${c.approvalStatus}"><c:out value="${c.approvalStatus}"/></span>
                        <c:if test="${not empty c.rejectionReason}">
                            <div class="text-danger small mt-1"><c:out value="${c.rejectionReason}"/></div>
                        </c:if>
                    </td>
                    <td>
                        <c:if test="${c.approvalStatus == 'PENDING' || c.approvalStatus == 'REJECTED'}">
                            <form method="post" action="<c:url value='/admin/cafes'/>" class="mb-1">
                                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="cafeId" value="${c.id}">
                                <input type="hidden" name="action" value="approve">
                                <button type="submit" class="btn btn-success btn-sm w-100">Approve</button>
                            </form>
                        </c:if>
                        <c:if test="${c.approvalStatus == 'PENDING' || c.approvalStatus == 'APPROVED'}">
                            <form method="post" action="<c:url value='/admin/cafes'/>">
                                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="cafeId" value="${c.id}">
                                <input type="hidden" name="action" value="reject">
                                <input type="text" name="rejectionReason" class="form-control form-control-sm mb-1" placeholder="Rejection reason" required maxlength="255">
                                <button type="submit" class="btn btn-outline-danger btn-sm w-100">Reject</button>
                            </form>
                        </c:if>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty cafes}">
                <tr><td colspan="6" class="text-center text-muted py-4">No cyber café registrations yet.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

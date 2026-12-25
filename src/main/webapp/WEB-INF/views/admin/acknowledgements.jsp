<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Acknowledgements"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<h1 class="h3 fw-bold mb-3">Uploaded Acknowledgements</h1>
<div class="cs-card p-3">
    <div class="table-responsive">
        <table class="table table-hover align-middle small">
            <thead class="table-light">
            <tr>
                <th>Request #</th>
                <th>Service</th>
                <th>Cyber Café</th>
                <th>Ref #</th>
                <th>Uploaded</th>
                <th>Download</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="a" items="${acknowledgements}">
                <tr>
                    <td class="cs-mono"><c:out value="${a.requestNumber}"/></td>
                    <td><c:out value="${a.serviceName}"/></td>
                    <td><c:out value="${a.cafeName}"/></td>
                    <td class="cs-mono fw-semibold"><c:out value="${a.referenceNumber}"/></td>
                    <td><c:out value="${a.uploadedAt}"/></td>
                    <td>
                        <a href="<c:url value='/acknowledgements/download?id=${a.id}'/>" class="btn btn-outline-success btn-sm">Download</a>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty acknowledgements}">
                <tr><td colspan="6" class="text-center text-muted py-4">No acknowledgements uploaded yet.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

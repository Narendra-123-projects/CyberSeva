<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="403 Access Denied"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="cs-card cs-error-card p-5 text-center mx-auto my-5">
    <div class="cs-error-code">403</div>
    <h2 class="h4 mb-3">Access Denied</h2>
    <p class="text-muted">
        <c:out value="${not empty errorMessage ? errorMessage : 'You do not have permission to access this resource or your security token expired.'}"/>
    </p>
    <a href="<c:url value='/home'/>" class="btn btn-primary mt-2">Return Home</a>
</div>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>

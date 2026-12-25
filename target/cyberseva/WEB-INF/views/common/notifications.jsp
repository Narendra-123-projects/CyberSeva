<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Notifications"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h1 class="h3 fw-bold mb-0">Notifications <span class="badge bg-primary ms-1"><c:out value="${unreadCount}"/> unread</span></h1>
    <form method="post" action="<c:url value='/notifications'/>">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="action" value="readAll">
        <button type="submit" class="btn btn-outline-primary btn-sm">Mark All Read</button>
    </form>
</div>

<div class="cs-card divide-y">
    <c:forEach var="n" items="${notifications}">
        <div class="p-3 border-bottom ${n.read ? '' : 'bg-light'}">
            <div class="d-flex justify-content-between align-items-start gap-2">
                <div>
                    <div class="fw-semibold">
                        <c:if test="${not n.read}"><span class="badge bg-danger me-1">NEW</span></c:if>
                        <c:out value="${n.title}"/>
                    </div>
                    <div class="small text-muted mt-1"><c:out value="${n.message}"/></div>
                    <div class="small text-secondary mt-1"><c:out value="${n.createdAt}"/></div>
                </div>
                <div class="d-flex gap-2">
                    <c:if test="${not empty n.requestId}">
                        <a href="<c:url value='/requests/view?id=${n.requestId}'/>" class="btn btn-outline-secondary btn-sm">View Request</a>
                    </c:if>
                    <c:if test="${not n.read}">
                        <form method="post" action="<c:url value='/notifications'/>">
                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="id" value="${n.id}">
                            <button type="submit" class="btn btn-primary btn-sm">Mark Read</button>
                        </form>
                    </c:if>
                </div>
            </div>
        </div>
    </c:forEach>
    <c:if test="${empty notifications}">
        <div class="p-4 text-center text-muted">No notifications yet.</div>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>

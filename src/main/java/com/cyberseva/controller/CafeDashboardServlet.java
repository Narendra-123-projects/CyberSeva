package com.cyberseva.controller;

import com.cyberseva.model.CyberCafe;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.ServiceRequest;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.CafeService;
import com.cyberseva.service.NotificationService;
import com.cyberseva.service.ServiceRequestService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/cafe/dashboard"})
public class CafeDashboardServlet extends HttpServlet {
    private final CafeService cafeService = new CafeService();
    private final ServiceRequestService requestService = new ServiceRequestService();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        long userId = SessionUtil.getUserId(req);
        long cafeId = SessionUtil.getCafeId(req);

        CyberCafe cafe = cafeService.getByOwnerUserId(userId);
        List<ServiceRequest> assigned = requestService.listForCafe(cafeId);
        long pendingCount = assigned.stream().filter(r -> r.getStatus() == RequestStatus.ASSIGNED).count();
        long inProgressCount = assigned.stream().filter(r -> r.getStatus() == RequestStatus.IN_PROGRESS).count();
        long completedCount = assigned.stream().filter(r -> r.getStatus() == RequestStatus.COMPLETED).count();

        req.setAttribute("cafe", cafe);
        req.setAttribute("requests", assigned);
        req.setAttribute("assignedCount", assigned.size());
        req.setAttribute("pendingCount", pendingCount);
        req.setAttribute("inProgressCount", inProgressCount);
        req.setAttribute("completedCount", completedCount);
        try {
            req.setAttribute("unreadCount", notificationService.countUnread(userId));
            req.setAttribute("notifications", notificationService.getForUser(userId, 5));
        } catch (Exception ignored) {
            req.setAttribute("unreadCount", 0L);
            req.setAttribute("notifications", List.of());
        }
        req.getRequestDispatcher("/WEB-INF/views/cafe/dashboard.jsp").forward(req, resp);
    }
}

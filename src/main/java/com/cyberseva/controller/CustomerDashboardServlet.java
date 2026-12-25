package com.cyberseva.controller;

import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.ServiceRequest;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.NotificationService;
import com.cyberseva.service.ServiceCatalogService;
import com.cyberseva.service.ServiceRequestService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/customer/dashboard"})
public class CustomerDashboardServlet extends HttpServlet {
    private final ServiceRequestService requestService = new ServiceRequestService();
    private final ServiceCatalogService catalogService = new ServiceCatalogService();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        long customerId = SessionUtil.getCustomerId(req);
        long userId = SessionUtil.getUserId(req);

        List<ServiceRequest> requests = requestService.listForCustomer(customerId);
        long completed = requests.stream().filter(r -> r.getStatus() == RequestStatus.COMPLETED).count();
        long active = requests.stream()
                .filter(r -> r.getStatus() != RequestStatus.COMPLETED && r.getStatus() != RequestStatus.REJECTED).count();

        req.setAttribute("requests", requests);
        req.setAttribute("totalCount", requests.size());
        req.setAttribute("activeCount", active);
        req.setAttribute("completedCount", completed);
        req.setAttribute("services", catalogService.listActiveServices());
        try {
            req.setAttribute("unreadCount", notificationService.countUnread(userId));
            req.setAttribute("notifications", notificationService.getForUser(userId, 5));
        } catch (Exception ignored) {
            req.setAttribute("unreadCount", 0L);
            req.setAttribute("notifications", List.of());
        }
        req.getRequestDispatcher("/WEB-INF/views/customer/dashboard.jsp").forward(req, resp);
    }
}

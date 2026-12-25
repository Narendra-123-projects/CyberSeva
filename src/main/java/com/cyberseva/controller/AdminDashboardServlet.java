package com.cyberseva.controller;

import com.cyberseva.dao.ActivityLogDao;
import com.cyberseva.dao.CustomerDao;
import com.cyberseva.dao.CyberCafeDao;
import com.cyberseva.dao.ServiceDao;
import com.cyberseva.dao.ServiceRequestDao;
import com.cyberseva.model.ApprovalStatus;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.AcknowledgementService;
import com.cyberseva.service.CafeService;
import com.cyberseva.service.ServiceCatalogService;
import com.cyberseva.service.ServiceRequestService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/admin/dashboard"})
public class AdminDashboardServlet extends HttpServlet {
    private final CustomerDao customerDao = new CustomerDao();
    private final CyberCafeDao cafeDao = new CyberCafeDao();
    private final ServiceDao serviceDao = new ServiceDao();
    private final ServiceRequestDao requestDao = new ServiceRequestDao();
    private final ActivityLogDao logDao = new ActivityLogDao();
    private final CafeService cafeService = new CafeService();
    private final ServiceRequestService requestService = new ServiceRequestService();
    private final ServiceCatalogService catalogService = new ServiceCatalogService();
    private final AcknowledgementService ackService = new AcknowledgementService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        try {
            req.setAttribute("customerCount", customerDao.countAll());
            req.setAttribute("pendingCafesCount", cafeDao.countByStatus(ApprovalStatus.PENDING));
            req.setAttribute("approvedCafesCount", cafeDao.countByStatus(ApprovalStatus.APPROVED));
            req.setAttribute("activeServicesCount", serviceDao.countActive());
            req.setAttribute("totalRequestsCount", requestDao.countByStatus(null));
            req.setAttribute("pendingRequestsCount", requestDao.countByStatus(RequestStatus.PENDING));
            req.setAttribute("completedRequestsCount", requestDao.countByStatus(RequestStatus.COMPLETED));
            req.setAttribute("recentLogs", logDao.findRecent(null, 10));
        } catch (Exception ex) {
            req.setAttribute("recentLogs", List.of());
            req.setAttribute("errorMessage", "Unable to fetch dashboard metrics.");
        }
        req.setAttribute("cafes", cafeService.listAll());
        req.setAttribute("approvedCafes", cafeService.listApproved());
        req.setAttribute("requests", requestService.listAllForAdmin(null));
        req.setAttribute("services", catalogService.listAllServicesForAdmin());
        req.setAttribute("acknowledgements", ackService.listAllForAdmin(SessionUtil.getUserRole(req)));
        req.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp").forward(req, resp);
    }
}

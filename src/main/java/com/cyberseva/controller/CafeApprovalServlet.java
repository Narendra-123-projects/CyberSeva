package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.model.ApprovalStatus;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.CafeService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/admin/cafes"})
public class CafeApprovalServlet extends HttpServlet {
    private final CafeService cafeService = new CafeService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        req.setAttribute("cafes", cafeService.listAll());
        req.getRequestDispatcher("/WEB-INF/views/admin/cafes.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long cafeId = InputValidator.requirePositiveLong(req.getParameter("cafeId"), "café ID");
            String action = req.getParameter("action");
            ApprovalStatus decision = "approve".equalsIgnoreCase(action)
                    ? ApprovalStatus.APPROVED
                    : ApprovalStatus.REJECTED;
            cafeService.reviewCafe(
                    SessionUtil.getUserRole(req),
                    SessionUtil.getUserId(req),
                    SessionUtil.getAdminId(req),
                    SessionUtil.getUserEmail(req),
                    cafeId,
                    decision,
                    req.getParameter("rejectionReason"),
                    SessionUtil.getClientIp(req),
                    SessionUtil.getUserAgent(req)
            );
            SessionUtil.setFlashSuccess(req, "Cyber café status updated to " + decision + ".");
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
        }
        resp.sendRedirect(req.getContextPath() + "/admin/cafes");
    }
}

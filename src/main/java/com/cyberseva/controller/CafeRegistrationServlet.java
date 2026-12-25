package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/cafe-register"})
public class CafeRegistrationServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        req.getRequestDispatcher("/WEB-INF/views/auth/cafe-register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            // approval_status is strictly forced to PENDING server-side
            authService.registerCafeOwner(
                    req.getParameter("ownerName"),
                    req.getParameter("cafeName"),
                    req.getParameter("email"),
                    req.getParameter("mobile"),
                    req.getParameter("password"),
                    req.getParameter("confirmPassword"),
                    req.getParameter("businessAddress"),
                    req.getParameter("city"),
                    req.getParameter("pincode"),
                    req.getParameter("availableServices"),
                    req.getParameter("verificationInfo"),
                    req.getParameter("licenseNumber"),
                    SessionUtil.getClientIp(req),
                    SessionUtil.getUserAgent(req)
            );
            SessionUtil.setFlashSuccess(req,
                    "Cyber café registration submitted! Status is PENDING admin review. You can sign in once approved.");
            resp.sendRedirect(req.getContextPath() + "/login?portal=cafe");
        } catch (CyberSevaException ex) {
            req.setAttribute("errorMessage", ex.getMessage());
            req.setAttribute("ownerName", req.getParameter("ownerName"));
            req.setAttribute("cafeName", req.getParameter("cafeName"));
            req.setAttribute("email", req.getParameter("email"));
            req.setAttribute("mobile", req.getParameter("mobile"));
            req.setAttribute("businessAddress", req.getParameter("businessAddress"));
            req.setAttribute("city", req.getParameter("city"));
            req.setAttribute("pincode", req.getParameter("pincode"));
            req.setAttribute("availableServices", req.getParameter("availableServices"));
            req.setAttribute("verificationInfo", req.getParameter("verificationInfo"));
            req.setAttribute("licenseNumber", req.getParameter("licenseNumber"));
            resp.setStatus(ex.getHttpStatus() >= 400 ? ex.getHttpStatus() : 400);
            req.getRequestDispatcher("/WEB-INF/views/auth/cafe-register.jsp").forward(req, resp);
        }
    }
}

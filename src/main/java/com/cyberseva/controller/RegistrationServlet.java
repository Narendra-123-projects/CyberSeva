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

@WebServlet(urlPatterns = {"/register"})
public class RegistrationServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            // Note: Any 'role' or 'status' field forged by the client is completely ignored.
            authService.registerCustomer(
                    req.getParameter("fullName"),
                    req.getParameter("email"),
                    req.getParameter("mobile"),
                    req.getParameter("password"),
                    req.getParameter("confirmPassword"),
                    req.getParameter("address"),
                    req.getParameter("city"),
                    req.getParameter("state"),
                    req.getParameter("pincode"),
                    req.getParameter("dateOfBirth"),
                    SessionUtil.getClientIp(req),
                    SessionUtil.getUserAgent(req)
            );
            SessionUtil.setFlashSuccess(req, "Registration successful! You can now sign in to your customer account.");
            resp.sendRedirect(req.getContextPath() + "/login?portal=customer");
        } catch (CyberSevaException ex) {
            req.setAttribute("errorMessage", ex.getMessage());
            req.setAttribute("fullName", req.getParameter("fullName"));
            req.setAttribute("email", req.getParameter("email"));
            req.setAttribute("mobile", req.getParameter("mobile"));
            req.setAttribute("address", req.getParameter("address"));
            req.setAttribute("city", req.getParameter("city"));
            req.setAttribute("state", req.getParameter("state"));
            req.setAttribute("pincode", req.getParameter("pincode"));
            req.setAttribute("dateOfBirth", req.getParameter("dateOfBirth"));
            resp.setStatus(ex.getHttpStatus() >= 400 ? ex.getHttpStatus() : 400);
            req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
        }
    }
}

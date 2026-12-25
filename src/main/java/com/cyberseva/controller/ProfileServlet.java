package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.model.Role;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.CafeService;
import com.cyberseva.service.CustomerService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/profile"})
public class ProfileServlet extends HttpServlet {
    private final CustomerService customerService = new CustomerService();
    private final CafeService cafeService = new CafeService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        Role role = SessionUtil.getUserRole(req);
        long userId = SessionUtil.getUserId(req);

        if (role == Role.CUSTOMER) {
            req.setAttribute("customer", customerService.getByUserId(userId));
        } else if (role == Role.CAFE_OWNER) {
            req.setAttribute("cafe", cafeService.getByOwnerUserId(userId));
        }
        req.getRequestDispatcher("/WEB-INF/views/common/profile.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Role role = SessionUtil.getUserRole(req);
        long userId = SessionUtil.getUserId(req);
        String email = SessionUtil.getUserEmail(req);
        String ip = SessionUtil.getClientIp(req);
        String ua = SessionUtil.getUserAgent(req);

        try {
            if (role == Role.CUSTOMER) {
                customerService.updateProfile(
                        userId, email,
                        req.getParameter("fullName"),
                        req.getParameter("mobile"),
                        req.getParameter("address"),
                        req.getParameter("city"),
                        req.getParameter("state"),
                        req.getParameter("pincode"),
                        req.getParameter("dateOfBirth"),
                        ip, ua
                );
                req.getSession().setAttribute(SessionUtil.ATTR_USER_NAME, req.getParameter("fullName").trim());
            } else if (role == Role.CAFE_OWNER) {
                cafeService.updateOwnProfile(
                        userId, email,
                        req.getParameter("ownerName"),
                        req.getParameter("mobile"),
                        req.getParameter("cafeName"),
                        req.getParameter("businessAddress"),
                        req.getParameter("city"),
                        req.getParameter("pincode"),
                        req.getParameter("availableServices"),
                        ip, ua
                );
                req.getSession().setAttribute(SessionUtil.ATTR_USER_NAME, req.getParameter("ownerName").trim());
            }
            SessionUtil.setFlashSuccess(req, "Profile updated successfully.");
            resp.sendRedirect(req.getContextPath() + "/profile");
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
            resp.sendRedirect(req.getContextPath() + "/profile");
        }
    }
}

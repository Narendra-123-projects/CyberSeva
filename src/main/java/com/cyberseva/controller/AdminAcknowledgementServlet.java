package com.cyberseva.controller;

import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.AcknowledgementService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/admin/acknowledgements"})
public class AdminAcknowledgementServlet extends HttpServlet {
    private final AcknowledgementService ackService = new AcknowledgementService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("acknowledgements", ackService.listAllForAdmin(SessionUtil.getUserRole(req)));
        req.getRequestDispatcher("/WEB-INF/views/admin/acknowledgements.jsp").forward(req, resp);
    }
}

package com.cyberseva.controller;

import com.cyberseva.service.ServiceCatalogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/home"})
public class HomeServlet extends HttpServlet {
    private final ServiceCatalogService catalogService = new ServiceCatalogService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("services", catalogService.listActiveServices());
        } catch (Exception ex) {
            req.setAttribute("services", java.util.List.of());
            req.setAttribute("dbWarning", "Service catalog is currently unavailable. Please verify MySQL connectivity.");
        }
        req.getRequestDispatcher("/WEB-INF/views/public/home.jsp").forward(req, resp);
    }
}

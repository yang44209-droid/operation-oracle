package com.ee5805.oracle.web;

import com.ee5805.oracle.dao.UserDao;
import com.ee5805.oracle.model.User;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/dashboard")
public final class DashboardServlet extends HttpServlet {
    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Object userId = request.getSession(false).getAttribute("userId");
        try {
            Optional<User> user = userDao.findById((Long) userId);
            if (user.isEmpty()) {
                request.getSession(false).invalidate();
                response.sendRedirect(request.getContextPath() + "/login");
                return;
            }
            request.setAttribute("user", user.get());
            ViewSupport.exposeCsrfToken(request);
            request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(request, response);
        } catch (SQLException | IllegalStateException exception) {
            throw new ServletException("Dashboard service is unavailable.");
        }
    }
}

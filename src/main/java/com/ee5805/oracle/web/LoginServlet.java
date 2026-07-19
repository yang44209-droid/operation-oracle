package com.ee5805.oracle.web;

import com.ee5805.oracle.dao.UserDao;
import com.ee5805.oracle.model.User;
import com.ee5805.oracle.security.AuthSessionManager;
import com.ee5805.oracle.security.PasswordHasher;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/login")
public final class LoginServlet extends HttpServlet {
    private static final String INVALID_LOGIN = "Invalid username or password.";
    private final UserDao userDao = new UserDao();
    private final PasswordHasher passwordHasher = new PasswordHasher();
    private final AuthSessionManager sessions = new AuthSessionManager();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ViewSupport.exposeCsrfToken(request);
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String username = request.getParameter("username") == null ? "" : request.getParameter("username").trim();
        String password = request.getParameter("password") == null ? "" : request.getParameter("password");
        try {
            Optional<User> found = userDao.findByUsername(username);
            if (found.isEmpty() || !passwordHasher.verify(password.toCharArray(), found.get().getPasswordHash())) {
                request.setAttribute("loginError", INVALID_LOGIN);
                request.setAttribute("username", username);
                ViewSupport.exposeCsrfToken(request);
                request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
                return;
            }
            sessions.establish(request, found.get());
            response.sendRedirect(request.getContextPath() + "/dashboard");
        } catch (SQLException | IllegalStateException exception) {
            throw new ServletException("Login service is unavailable.");
        }
    }
}

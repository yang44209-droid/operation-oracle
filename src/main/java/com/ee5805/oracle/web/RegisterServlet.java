package com.ee5805.oracle.web;

import com.ee5805.oracle.dao.UserDao;
import com.ee5805.oracle.model.User;
import com.ee5805.oracle.security.PasswordHasher;
import com.ee5805.oracle.validation.RegistrationData;
import com.ee5805.oracle.validation.RegistrationValidator;
import java.io.IOException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/register")
public final class RegisterServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(RegisterServlet.class.getName());
    private final UserDao userDao = new UserDao();
    private final PasswordHasher passwordHasher = new PasswordHasher();
    private final RegistrationValidator validator = new RegistrationValidator();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        exposeTimeZones(request);
        ViewSupport.exposeCsrfToken(request);
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        RegistrationData data = readData(request);
        Map<String, String> errors = validator.validate(data);
        try {
            if (!errors.containsKey("username") && userDao.usernameExists(data.getUsername())) {
                errors.put("username", "That username is already registered.");
            }
            if (!errors.isEmpty()) {
                showForm(request, response, data, errors);
                return;
            }
            String hash = passwordHasher.hash(data.getPassword().toCharArray());
            userDao.create(new User(0, data.getUsername(), hash, data.getBirthPlace(),
                    data.parsedBirthDate(), data.parsedBirthTime(), data.getBirthZoneId()));
            response.sendRedirect(request.getContextPath() + "/login?registered=1");
        } catch (SQLIntegrityConstraintViolationException exception) {
            errors.put("username", "That username is already registered.");
            showForm(request, response, data, errors);
        } catch (SQLException | IllegalStateException exception) {
            if (exception instanceof SQLException) {
                SQLException sqlException = (SQLException) exception;
                LOGGER.log(Level.SEVERE,
                        "Registration database failure: type={0}, SQLState={1}, errorCode={2}",
                        new Object[] {sqlException.getClass().getSimpleName(), sqlException.getSQLState(),
                                sqlException.getErrorCode()});
            } else {
                LOGGER.log(Level.SEVERE, "Registration configuration failure: {0}",
                        exception.getClass().getSimpleName());
            }
            throw new ServletException("Registration service is unavailable.");
        }
    }

    private RegistrationData readData(HttpServletRequest request) {
        return new RegistrationData(request.getParameter("username"), request.getParameter("password"),
                request.getParameter("confirmPassword"), request.getParameter("birthPlace"),
                request.getParameter("birthDate"), request.getParameter("birthTime"),
                request.getParameter("birthZoneId"));
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, RegistrationData data,
                          Map<String, String> errors) throws ServletException, IOException {
        request.setAttribute("errors", errors);
        request.setAttribute("form", data);
        exposeTimeZones(request);
        ViewSupport.exposeCsrfToken(request);
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    private void exposeTimeZones(HttpServletRequest request) {
        request.setAttribute("commonTimeZones", TimeZoneOptions.common());
        request.setAttribute("remainingTimeZones", TimeZoneOptions.remaining());
    }
}

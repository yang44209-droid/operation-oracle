package com.ee5805.oracle.web;

import com.ee5805.oracle.application.FortuneApplicationService;
import com.ee5805.oracle.application.GenerateFortuneCommand;
import com.ee5805.oracle.application.GenerateFortuneResult;
import com.ee5805.oracle.application.FortuneNotFoundException;
import com.ee5805.oracle.dao.FortunePersistenceException;
import com.ee5805.oracle.dao.JdbcFortuneCatalog;
import com.ee5805.oracle.dao.JdbcFortuneReadingSink;
import com.ee5805.oracle.dao.UserDao;
import com.ee5805.oracle.model.BirthProfile;
import com.ee5805.oracle.model.Interest;
import com.ee5805.oracle.model.ResponseLanguage;
import com.ee5805.oracle.model.User;
import com.ee5805.oracle.service.FortuneNumberCalculator;
import com.ee5805.oracle.service.MockAiService;
import com.ee5805.oracle.web.filter.UiLanguageFilter;
import java.io.IOException;
import java.sql.SQLException;
import java.time.Clock;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/fortune")
public final class FortuneServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(FortuneServlet.class.getName());
    private static final String FORM_VIEW = "/WEB-INF/views/fortune-form.jsp";
    private static final String RESULT_VIEW = "/WEB-INF/views/fortune-result.jsp";
    private final UserDao users;
    private final FortuneApplicationService service;

    public FortuneServlet() {
        this(new UserDao(), new FortuneApplicationService(new MockAiService(), new FortuneNumberCalculator(),
                new JdbcFortuneCatalog(), new JdbcFortuneReadingSink(), Clock.systemDefaultZone()));
    }

    public FortuneServlet(UserDao users, FortuneApplicationService service) {
        this.users = users;
        this.service = service;
    }

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Optional<User> user = authenticatedUser(request, response);
        if (user.isEmpty()) return;
        showForm(request, response, user.get());
    }

    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        Optional<User> found = authenticatedUser(request, response);
        if (found.isEmpty()) return;
        User user = found.get();
        Set<Interest> interests;
        ResponseLanguage language;
        try {
            interests = parseInterests(request.getParameterValues("interests"));
            language = parseLanguage(request.getParameter("language"));
            request.getSession(true).setAttribute(UiLanguageFilter.SESSION_ATTRIBUTE, language);
            request.setAttribute("ui", UiMessages.forLanguage(language));
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("formError", exception.getMessage());
            request.setAttribute("selectedInterests", safeSelections(request.getParameterValues("interests")));
            request.setAttribute("selectedLanguage", request.getParameter("language"));
            showForm(request, response, user);
            return;
        }
        try {
            BirthProfile birth = new BirthProfile(user.getBirthDate(), user.getBirthTime(), user.getBirthZoneId());
            GenerateFortuneResult result = service.generate(
                    new GenerateFortuneCommand(user.getUserId(), birth, interests, language));
            request.setAttribute("view", new FortuneResultViewModel(result));
            request.getRequestDispatcher(RESULT_VIEW).forward(request, response);
        } catch (FortunePersistenceException exception) {
            logPersistenceFailure(exception);
            throw new ServletException("Fortune service is unavailable.");
        } catch (IllegalArgumentException | IllegalStateException | FortuneNotFoundException exception) {
            LOGGER.log(Level.WARNING, "Fortune request rejected: type={0}", exception.getClass().getSimpleName());
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("formError", "The fortune could not be generated from the saved profile.");
            request.setAttribute("selectedInterests", interests);
            request.setAttribute("selectedLanguage", language.getCode());
            showForm(request, response, user);
        }
    }

    private Optional<User> authenticatedUser(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Object value = session == null ? null : session.getAttribute("userId");
        if (!(value instanceof Long)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return Optional.empty();
        }
        try {
            Optional<User> user = users.findById((Long) value);
            if (user.isEmpty()) {
                session.invalidate();
                response.sendRedirect(request.getContextPath() + "/login");
            }
            return user;
        } catch (SQLException | IllegalStateException exception) {
            logDatabaseFailure(exception);
            throw new ServletException("Fortune service is unavailable.");
        }
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {
        request.setAttribute("user", user);
        if (request.getAttribute("selectedInterests") == null) {
            request.setAttribute("selectedInterests", Collections.emptySet());
        }
        if (request.getAttribute("selectedLanguage") == null) {
            Object saved = request.getSession(false).getAttribute(UiLanguageFilter.SESSION_ATTRIBUTE);
            ResponseLanguage language = saved instanceof ResponseLanguage ? (ResponseLanguage) saved : ResponseLanguage.ZH_CN;
            request.setAttribute("selectedLanguage", language.getCode());
        }
        request.setAttribute("interestOptions", Interest.values());
        request.setAttribute("languageOptions", ResponseLanguage.values());
        ViewSupport.exposeCsrfToken(request);
        request.getRequestDispatcher(FORM_VIEW).forward(request, response);
    }

    static Set<Interest> parseInterests(String[] values) {
        if (values == null || values.length == 0) throw new IllegalArgumentException("Select at least one interest.");
        EnumSet<Interest> parsed = EnumSet.noneOf(Interest.class);
        for (String value : values) {
            Interest match = null;
            for (Interest option : Interest.values()) if (option.getCode().equals(value)) match = option;
            if (match == null) throw new IllegalArgumentException("One or more selected interests are invalid.");
            parsed.add(match);
        }
        return parsed;
    }

    static ResponseLanguage parseLanguage(String value) {
        for (ResponseLanguage language : ResponseLanguage.values()) {
            if (language.getCode().equals(value)) return language;
        }
        throw new IllegalArgumentException("Select a valid response language.");
    }

    private static Set<String> safeSelections(String[] values) {
        if (values == null) return Collections.emptySet();
        Set<String> safe = new LinkedHashSet<>();
        for (String value : values) for (Interest option : Interest.values())
            if (option.getCode().equals(value)) safe.add(value);
        return safe;
    }

    private static void logDatabaseFailure(Exception exception) {
        if (exception instanceof SQLException) {
            SQLException sql = (SQLException) exception;
            LOGGER.log(Level.SEVERE, "Fortune database failure: type={0}, SQLState={1}, errorCode={2}",
                    new Object[]{sql.getClass().getSimpleName(), sql.getSQLState(), sql.getErrorCode()});
        } else LOGGER.log(Level.SEVERE, "Fortune configuration failure: type={0}", exception.getClass().getSimpleName());
    }

    private static void logPersistenceFailure(FortunePersistenceException exception) {
        Throwable cause = exception.getCause();
        if (cause instanceof SQLException) logDatabaseFailure((SQLException) cause);
        else LOGGER.log(Level.SEVERE, "Fortune persistence failure: type={0}", cause == null ? "unknown" : cause.getClass().getSimpleName());
    }
}

package com.devilstrial.auth;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.devilstrial.db.ApiIO;
import com.google.gson.JsonObject;

/** GET /auth/me : tells the browser who is signed in, so a page refresh keeps the login. */
public class MeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer userId = ApiIO.userId(request);
        if (userId == null) {
            ApiIO.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, ApiIO.error("Not signed in."));
            return;
        }
        HttpSession session = request.getSession(false);
        JsonObject result = ApiIO.ok();
        result.addProperty("user_id", userId);
        result.addProperty("name", text(session, ApiIO.SESSION_USER_NAME));
        result.addProperty("email", text(session, ApiIO.SESSION_USER_EMAIL));
        result.addProperty("picture", text(session, ApiIO.SESSION_USER_PICTURE));
        ApiIO.writeJson(response, HttpServletResponse.SC_OK, result);
    }

    private static String text(HttpSession session, String key) {
        Object value = session == null ? null : session.getAttribute(key);
        return value == null ? "" : value.toString();
    }
}

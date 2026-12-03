package com.devilstrial.game;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.devilstrial.db.ApiIO;
import com.devilstrial.db.DBConnection;
import com.devilstrial.game.TrialStore.SessionState;
import com.google.gson.JsonObject;

/**
 * POST /game/progress
 *
 * The server is the only authority on HP, level, status and score
 * (ValidateAnswerServlet changes them). This servlet therefore IGNORES any
 * heroHp, devilHp, currentLevel, status or victory sent by the browser, so a
 * player cannot fake a win or a leaderboard score. It only supports:
 *   - newTrial: true       -> abandon the running trial and start a fresh one
 *   - totalTimeTaken: n    -> record elapsed seconds (can only go up)
 */
public class SaveProgressServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer userId = ApiIO.userId(request);
        if (userId == null) {
            ApiIO.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, ApiIO.error("Sign in required."));
            return;
        }

        JsonObject body = ApiIO.readJson(request);
        boolean newTrial = body.has("newTrial") && ApiIO.jsonString(body, "newTrial", "false").equalsIgnoreCase("true");

        try {
            SessionState state;
            if (newTrial) {
                abandonPlaying(userId.intValue());
                state = TrialStore.requirePlaying(userId.intValue());
            } else {
                SessionState latest = TrialStore.loadLatest(userId.intValue());
                if (latest != null && !"PLAYING".equals(latest.status)) {
                    // Trial already finished: report it, never reopen or change it.
                    writeState(response, latest);
                    return;
                }
                state = TrialStore.requirePlaying(userId.intValue());
                if (body.has("totalTimeTaken")) {
                    int reported = Math.max(0, ApiIO.jsonInt(body, "totalTimeTaken", state.totalTimeTaken));
                    state.totalTimeTaken = Math.max(state.totalTimeTaken, reported);
                    TrialStore.save(state);
                }
            }
            writeState(response, state);
        } catch (SQLException e) {
            log("Unable to save progress", e);
            ApiIO.writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiIO.error("Unable to save progress."));
        }
    }

    private static void writeState(HttpServletResponse response, SessionState state) throws IOException {
        JsonObject result = ApiIO.ok();
        result.add("session", TrialStore.toJson(state));
        if ("WON".equals(state.status)) {
            result.addProperty("score", state.heroHp * 10);
        }
        ApiIO.writeJson(response, HttpServletResponse.SC_OK, result);
    }

    private static void abandonPlaying(int userId) throws SQLException {
        Connection connection = null;
        try {
            connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(
                    "UPDATE game_sessions SET status = 'FAILED', ended_at = CURRENT_TIMESTAMP "
                            + "WHERE user_id = ? AND status = 'PLAYING'");
            statement.setInt(1, userId);
            statement.executeUpdate();
            statement.close();
        } finally {
            DBConnection.releaseConnection(connection);
        }
    }
}

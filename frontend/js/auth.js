(function initTrialAuth(global) {
  "use strict";

  var CLIENT_ID = "253613009870-gknpla6p4p0kq46nlepqi17ilg84487p.apps.googleusercontent.com";

  function apiRoot() {
    if (global.TRIAL_API_BASE) {
      return String(global.TRIAL_API_BASE).replace(/\/$/, "");
    }
    if (global.location.protocol === "file:") {
      return "http://localhost:8080/TheDevilsTrial";
    }
    if (global.location.port === "8080") {
      return global.location.origin + "/TheDevilsTrial";
    }
    return "http://localhost:8080/TheDevilsTrial";
  }

  function apiUrl(path) {
    return apiRoot() + path;
  }

  var auth = {
    userId: null,
    name: "",
    email: "",
    picture: "",
    apiUrl: apiUrl,
    apiRoot: apiRoot,
    restore: restore,
    isSignedIn: function () {
      return auth.userId !== null;
    }
  };

  function showProfile() {
    var hud = document.getElementById("user-profile-hud");
    var name = document.getElementById("user-name");
    var avatar = document.getElementById("user-avatar");
    var widget = document.getElementById("g_id_signin");
    if (name) {
      name.textContent = auth.name || "Summoner";
    }
    if (avatar && auth.picture) {
      avatar.src = auth.picture;
    }
    if (hud) {
      hud.hidden = false;
    }
    if (widget) {
      widget.hidden = true;
    }
  }

  function applyUser(data) {
    auth.userId = data.user_id;
    auth.name = data.name || "";
    auth.email = data.email || "";
    auth.picture = data.picture || "";
  }

  // Read the JSON body even for error statuses so the real reason is shown.
  function readJsonResponse(res) {
    return res
      .json()
      .catch(function () {
        return {};
      })
      .then(function (data) {
        if (!res.ok || data.ok === false) {
          var err = new Error(data.error || "HTTP " + res.status);
          err.status = res.status;
          throw err;
        }
        return data;
      });
  }

  function handleGoogleCredential(response) {
    var credential = response && response.credential;
    if (!credential) {
      return;
    }
    fetch(apiUrl("/auth/google"), {
      method: "POST",
      credentials: "include",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify({ idToken: credential })
    })
      .then(readJsonResponse)
      .then(function (data) {
        applyUser(data);
        showProfile();
        if (typeof global.initGame === "function") {
          global.initGame();
        }
      })
      .catch(function (err) {
        console.error("Google sign-in failed:", err);
        if (err && err.status) {
          window.alert("Google sign-in failed (" + err.status + "): " + err.message);
        } else {
          window.alert("Could not reach the Tomcat API. Confirm Tomcat is running at " + apiRoot());
        }
      });
  }

  // Ask the server whether a session already exists (called once on page load).
  function restore() {
    return fetch(apiUrl("/auth/me"), {
      credentials: "include",
      headers: { Accept: "application/json" }
    })
      .then(function (res) {
        if (!res.ok) {
          return null;
        }
        return res.json();
      })
      .then(function (data) {
        if (data && data.ok && data.user_id) {
          applyUser(data);
          showProfile();
        }
      })
      .catch(function () {
        return null;
      });
  }

  function configureGsi() {
    var onload = document.getElementById("g_id_onload");
    if (onload && CLIENT_ID && CLIENT_ID !== "YOUR_GOOGLE_CLIENT_ID") {
      onload.setAttribute("data-client_id", CLIENT_ID);
    }
  }

  global.handleGoogleCredential = handleGoogleCredential;
  global.TrialAuth = auth;

  document.addEventListener("DOMContentLoaded", configureGsi);
})(window);

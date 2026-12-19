// Keep the callback out of subsequent page navigation and build only a package-specific intent.
const params = new URLSearchParams(location.search);
history.replaceState(null, "", location.pathname);
const state = params.get("state");
const denied = params.has("error");
const query = new URLSearchParams({state});
if (denied) query.set("error", "access_denied");
else query.set("code", params.get("code"));
const link = document.getElementById("return-to-app");
link.href = "intent://" + location.host + location.pathname + "?" + query.toString()
    + "#Intent;scheme=https;package=org.balanceproof.connect;end";
link.hidden = false;

// Styled confirmation dialog shown before the admin session is ended.
function showAdminConfirm(message, confirmText) {
    return new Promise(function (resolve) {
        if (document.querySelector(".velora-confirm-overlay")) {
            resolve(false);
            return;
        }

        if (!document.getElementById("velora-confirm-style")) {
            var style = document.createElement("style");
            style.id = "velora-confirm-style";
            style.textContent =
                ".velora-confirm-overlay{position:fixed;inset:0;z-index:9999;display:flex;align-items:center;justify-content:center;background:rgba(3,2,12,.75);padding:16px;}" +
                ".velora-confirm-card{width:100%;max-width:400px;background:rgba(15,12,41,.97);border:1px solid #05d9e8;border-radius:12px;box-shadow:0 0 30px rgba(5,217,232,.3);padding:28px 26px;text-align:center;color:#fff;font-family:'Rajdhani',sans-serif;}" +
                ".velora-confirm-title{color:#05d9e8;font-size:22px;font-weight:700;letter-spacing:1px;text-shadow:0 0 10px rgba(5,217,232,.6);margin-bottom:12px;}" +
                ".velora-confirm-message{color:#fff;font-size:16px;font-weight:500;line-height:1.6;margin:0 0 24px;}" +
                ".velora-confirm-actions{display:flex;gap:12px;justify-content:center;}" +
                ".velora-confirm-cancel,.velora-confirm-ok{padding:12px 22px;border-radius:10px;font-family:'Rajdhani',sans-serif;font-size:15px;font-weight:700;letter-spacing:1px;text-transform:uppercase;cursor:pointer;transition:transform .2s ease,filter .2s ease,box-shadow .2s ease;}" +
                ".velora-confirm-cancel{background:transparent;border:2px solid #05d9e8;color:#05d9e8;}" +
                ".velora-confirm-cancel:hover{background:rgba(5,217,232,.12);transform:translateY(-2px);}" +
                ".velora-confirm-ok{background:linear-gradient(135deg,#ff2a6d,#d300c5);border:0;color:#fff;box-shadow:0 8px 20px rgba(255,42,109,.35);}" +
                ".velora-confirm-ok:hover{filter:brightness(1.1);transform:translateY(-2px);}";
            document.head.appendChild(style);
        }

        var overlay = document.createElement("div");
        overlay.className = "velora-confirm-overlay";
        overlay.innerHTML =
            '<div class="velora-confirm-card" role="dialog" aria-modal="true" aria-label="Confirm Logout">' +
            '<div class="velora-confirm-title">Confirm Logout</div>' +
            '<p class="velora-confirm-message"></p>' +
            '<div class="velora-confirm-actions">' +
            '<button type="button" class="velora-confirm-cancel">Cancel</button>' +
            '<button type="button" class="velora-confirm-ok"></button>' +
            "</div></div>";
        overlay.querySelector(".velora-confirm-message").textContent = message;
        overlay.querySelector(".velora-confirm-ok").textContent = confirmText || "Confirm";
        document.body.appendChild(overlay);

        function onKeyDown(event) {
            if (event.key === "Escape") {
                cleanup(false);
            }
        }
        function cleanup(result) {
            document.removeEventListener("keydown", onKeyDown);
            overlay.remove();
            resolve(result);
        }

        overlay.querySelector(".velora-confirm-cancel").addEventListener("click", function () { cleanup(false); });
        overlay.querySelector(".velora-confirm-ok").addEventListener("click", function () { cleanup(true); });
        overlay.addEventListener("click", function (event) {
            if (event.target === overlay) {
                cleanup(false);
            }
        });
        document.addEventListener("keydown", onKeyDown);
        overlay.querySelector(".velora-confirm-cancel").focus();
    });
}

async function signOut() {
    const confirmed = await showAdminConfirm("Do you need to logout?", "Yes, Logout");
    if (!confirmed) {
        return;
    }

    const response = await fetch("AdminSignOut");
        if (response.ok) {
            const json = await response.json();
            if (json.status) {
                window.location = "admin-sign-in.html";
            } else {
                window.location.reload();
            }
        } else {
            console.log("Logout Failed!");
        }
}

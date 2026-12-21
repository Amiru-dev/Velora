let resetToken = "";

function showResetMessage(text, success) {
    const message = document.getElementById("message");
    message.textContent = text;
    message.classList.toggle("auth-message-success", !!success);
    message.style.display = "block";
}

async function initResetPassword() {
    const checking = document.getElementById("linkChecking");
    const form = document.getElementById("resetForm");
    const requestNew = document.getElementById("requestNewLink");
    const token = new URLSearchParams(window.location.search).get("token");

    if (!token || !token.trim()) {
        checking.style.display = "none";
        requestNew.style.display = "block";
        showResetMessage("This password reset link is invalid or has expired. Please request a new one.", false);
        return;
    }
    resetToken = token.trim();

    try {
        const response = await fetch("ResetPassword?token=" + encodeURIComponent(resetToken), {
            headers: {
                "Accept": "application/json"
            }
        });
        const json = response.ok ? await response.json() : null;
        checking.style.display = "none";

        if (json && json.status) {
            form.style.display = "block";
            document.getElementById("password").focus();
        } else {
            requestNew.style.display = "block";
            showResetMessage((json && json.message) || "This password reset link is invalid or has expired. Please request a new one.", false);
        }
    } catch (error) {
        checking.style.display = "none";
        requestNew.style.display = "block";
        showResetMessage("Unable to verify the reset link. Please try again.", false);
    }
}

async function resetPassword() {
    const passwordInput = document.getElementById("password");
    const confirmInput = document.getElementById("confirmPassword");
    const button = document.getElementById("resetBtn");
    const requestNew = document.getElementById("requestNewLink");
    const password = passwordInput.value;
    const confirmPassword = confirmInput.value;

    const message = document.getElementById("message");
    message.style.display = "none";
    message.classList.remove("auth-message-success");

    if (!password || !confirmPassword) {
        showResetMessage("Please enter and confirm your new password.", false);
        return;
    }
    if (password !== confirmPassword) {
        showResetMessage("Passwords do not match.", false);
        confirmInput.focus();
        return;
    }

    const originalHtml = button.innerHTML;
    button.disabled = true;
    button.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Resetting...';

    try {
        const response = await fetch("ResetPassword", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                token: resetToken,
                password: password,
                confirmPassword: confirmPassword
            })
        });
        const json = response.ok ? await response.json() : null;

        if (json && json.status) {
            document.getElementById("resetForm").style.display = "none";
            requestNew.style.display = "none";
            showResetMessage(json.message || "Password reset successful. Redirecting to sign in...", true);
            window.setTimeout(function () {
                window.location = "sign-in.html?reset=success";
            }, 1400);
            return;
        }

        showResetMessage((json && json.message) || "Password reset failed. Please try again.", false);
        if (json && json.message && json.message.indexOf("link") !== -1) {
            requestNew.style.display = "block";
        }
    } catch (error) {
        showResetMessage("Password reset failed. Please try again.", false);
    }

    button.disabled = false;
    button.innerHTML = originalHtml;
}

document.addEventListener("DOMContentLoaded", initResetPassword);

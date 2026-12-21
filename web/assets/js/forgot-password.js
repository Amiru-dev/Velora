async function requestPasswordReset() {
    const emailInput = document.getElementById("email");
    const button = document.getElementById("sendResetBtn");
    const message = document.getElementById("message");
    const email = emailInput.value.trim();

    message.style.display = "none";
    message.classList.remove("auth-message-success");

    if (!email) {
        showMessage("Please enter your email address.", false);
        emailInput.focus();
        return;
    }

    const originalHtml = button.innerHTML;
    button.disabled = true;
    button.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Sending...';

    try {
        const response = await fetch("ForgotPassword", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({email: email})
        });

        const json = response.ok ? await response.json() : null;
        if (json && json.status) {
            showMessage(
                    json.message || "If an account with that email exists, a password reset link has been sent. Please check your inbox.",
                    true);
        } else {
            showMessage((json && json.message) || "We could not send the reset link. Please try again.", false);
        }
    } catch (error) {
        showMessage("We could not send the reset link. Please try again.", false);
    } finally {
        button.disabled = false;
        button.innerHTML = originalHtml;
    }
}

function showMessage(text, success) {
    const message = document.getElementById("message");
    message.textContent = text;
    message.classList.toggle("auth-message-success", !!success);
    message.style.display = "block";
}

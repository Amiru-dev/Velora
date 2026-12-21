document.addEventListener("DOMContentLoaded", function () {
    var form = document.getElementById("contactForm");
    if (!form) {
        return;
    }

    var statusBox = document.getElementById("contactStatus");
    var submitButton = document.getElementById("contactSubmitBtn");

    function showStatus(message, success) {
        statusBox.textContent = message;
        statusBox.style.display = "block";
        statusBox.style.border = success
            ? "1px solid rgba(0, 247, 255, 0.55)"
            : "1px solid rgba(255, 42, 109, 0.55)";
        statusBox.style.borderLeft = success ? "4px solid #00f7ff" : "4px solid #ff2a6d";
        statusBox.style.background = success
            ? "rgba(0, 247, 255, 0.1)"
            : "rgba(255, 42, 109, 0.12)";
        statusBox.style.color = "#ffffff";
    }

    form.addEventListener("submit", async function (event) {
        event.preventDefault();

        var name = document.getElementById("contactName").value.trim();
        var email = document.getElementById("contactEmail").value.trim();
        var subject = document.getElementById("contactSubject").value.trim();
        var message = document.getElementById("contactMessage").value.trim();

        if (name.length < 2) {
            showStatus("Please enter your name.", false);
            return;
        }
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
            showStatus("Please enter a valid email address.", false);
            return;
        }
        if (message.length < 10) {
            showStatus("Please write a message of at least 10 characters.", false);
            return;
        }

        submitButton.disabled = true;
        var originalLabel = submitButton.innerHTML;
        submitButton.innerHTML = '<i class="fas fa-spinner fa-spin"></i> SENDING...';

        try {
            var response = await fetch("SendContactMessage", {
                method: "POST",
                headers: {"Content-Type": "application/json"},
                body: JSON.stringify({
                    name: name,
                    email: email,
                    subject: subject,
                    message: message
                })
            });

            if (!response.ok) {
                throw new Error("Network response was not ok");
            }

            var json = await response.json();
            showStatus(json.message || "Something went wrong. Please try again.", json.status);
            if (json.status) {
                form.reset();
            }
        } catch (error) {
            showStatus("We could not send your message right now. Please email us at support@velora.lk.", false);
        } finally {
            submitButton.disabled = false;
            submitButton.innerHTML = originalLabel;
        }
    });
});

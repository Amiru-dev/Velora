async function verifyAccount() {
    const verificationCode = document.getElementById("verificationCode").value;
    console.log(verificationCode);
    const verifyCode = {
        verificationCode: verificationCode
    };
    const verifyCodeJSON = JSON.stringify(verifyCode);

    const response = await fetch("VerifyAccount",
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: verifyCodeJSON
            });

    if (response.ok) {
        const json = await response.json();
        if (json.status) {
            window.location = "index.html";
        } else {
            if (json.message === "1") { // Email not found
                window.location = "sign-in.html";
            } else {
                document.getElementById("message").textContent = json.message;
                document.getElementById("message").style.display = "block";

                setTimeout(() => {
                    message.style.display = "none";
                }, 5000);
            }
        }
    } else {
        document.getElementById("message").innerHTML = "Verification failed! Please try again";
        document.getElementById("message").style.display = "block";

        setTimeout(() => {
            message.style.display = "none";
        }, 5000);
    }
}
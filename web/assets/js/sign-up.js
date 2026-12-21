async function signUp() {
    const firstName = document.getElementById("firstName").value;
    const lastName = document.getElementById("lastName").value;
    const email = document.getElementById("email").value;
    const password = document.getElementById("password").value;

    const user = {
        firstName: firstName,
        lastName: lastName,
        email: email,
        password: password
    };
    const userJSON = JSON.stringify(user);

    const response = await fetch("SignUp", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: userJSON
    });


    if (response.ok) { // success
        const json = await response.json();
        if (json.status) {
            window.location = "verify-account.html";
        } else {// when status false
            document.getElementById("message").textContent = json.message;
            document.getElementById("message").style.display = "block";
            setTimeout(() => {
                message.style.display = "none";
            }, 5000);
        }
    } else {
        document.getElementById("message").innerHTML = "Registration failed. Please try again";
        document.getElementById("message").style.display = "block";

        setTimeout(() => {
            message.style.display = "none";
        }, 5000);
    }
}
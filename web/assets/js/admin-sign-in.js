async function signIn() {

    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value.trim();

    const signInObject = {
        email: email,
        password: password
    };
    const signInJSON = JSON.stringify(signInObject);
    const response = await fetch("AdminSignIn", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: signInJSON
    });

    if (response.ok) {
        const json = await response.json();
        if (json.status) {
            window.location = "admin.html";

        } else {
            new Notification().error({message: json.message});
        }

    } else {
        new Notification().error({message: "Sign In Failed! Please try again"});
    }
}

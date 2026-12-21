payhere.onCompleted = function onCompleted(orderId) {
    const popup = new Notification();
    popup.success({message: "Payment completed. Redirecting to invoice..."});

    setTimeout(() => {
        window.location.href = `invoice.html?order_id=${orderId.replace("#000", "")}`;
    }, 2000);
};

// Payment window closed
payhere.onDismissed = function onDismissed() {
    const popup = new Notification();
    popup.error({message: "Payment was cancelled. Your order is awaiting payment."});
};

// Error occurred
payhere.onError = function onError(error) {
    const popup = new Notification();
    popup.error({message: "Payment failed. Please try again."});
};

function escapeHtml(value) {
    return String(value === null || value === undefined ? "" : value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
}

function formatAmount(amount) {
    return new Intl.NumberFormat("en-US", {minimumFractionDigits: 2}).format(amount);
}

async function loadCheckoutData() {
    const popup = new Notification();
    const response = await fetch("LoadCheckOutData");

    if (!response.ok) {
        if (response.status === 401) {
            window.location = "sign-in.html";
        } else {
            popup.error({message: "Unable to load checkout. Please try again."});
        }
        return;
    }

    const json = await response.json();

    if (json.message === "empty-cart") {
        popup.error({message: "Your cart is empty. Please add a product first."});
        setTimeout(() => window.location = "index.html", 1200);
        return;
    }

    if (!json.status) {
        popup.error({message: json.message || "Unable to load checkout."});
        return;
    }

    const userAddress = json.userAddress;
    const cityList = json.cityList || [];
    const cartItems = json.cartList || [];
    const deliveryTypes = json.deliveryTypes || [];

    // Load cities
    const citySelect = document.getElementById("city-select");
    cityList.forEach(city => {
        const option = document.createElement("option");
        option.value = city.id;
        option.textContent = city.name;
        citySelect.appendChild(option);
    });

    // Load current address when available
    const currentAddressCheckbox = document.getElementById("checkbox1");
    // The city list is only disabled while the saved address is being used.
    citySelect.disabled = !currentAddressCheckbox.checked;
    if (userAddress && userAddress.user) {
        currentAddressCheckbox.addEventListener("change", function () {
            const firstName = document.getElementById("first-name");
            const lastName = document.getElementById("last-name");
            const lineOne = document.getElementById("line-one");
            const lineTwo = document.getElementById("line-two");
            const postalCode = document.getElementById("postal-code");
            const mobile = document.getElementById("mobile");

            if (currentAddressCheckbox.checked) {
                firstName.value = userAddress.user.first_name || "";
                lastName.value = userAddress.user.last_name || "";
                if (userAddress.city) {
                    citySelect.value = userAddress.city.id;
                }
                citySelect.disabled = true;
                citySelect.dispatchEvent(new Event("change"));
                lineOne.value = userAddress.lineOne || "";
                lineTwo.value = userAddress.lineTwo || "";
                postalCode.value = userAddress.postalCode || "";
                mobile.value = (userAddress.mobile || "").replace("+94", "");
            } else {
                firstName.value = "";
                lastName.value = "";
                citySelect.value = 0;
                citySelect.disabled = false;
                citySelect.dispatchEvent(new Event("change"));
                lineOne.value = "";
                lineTwo.value = "";
                postalCode.value = "";
                mobile.value = "";
            }
        });
    } else {
        currentAddressCheckbox.disabled = true;
        const label = currentAddressCheckbox.closest("label") || currentAddressCheckbox.parentElement;
        if (label) {
            label.title = "Add an address to your account first";
        }
    }

    // Cart details
    const stTbody = document.getElementById("st-tbody");
    const stItemTr = document.getElementById("st-item-tr");
    const stSubtotalTr = document.getElementById("st-subtotal-tr");
    const stOrderShippingTr = document.getElementById("st-order-shipping-tr");
    const stOrderTotalTr = document.getElementById("st-order-total-tr");

    stTbody.innerHTML = "";

    let total = 0;
    cartItems.forEach(cart => {
        const clone = stItemTr.cloneNode(true);
        clone.removeAttribute("id");
        clone.querySelector("#st-product-title").textContent = cart.product.title;
        clone.querySelector("#st-product-qty").textContent = cart.qty;

        const itemSubTotal = Number(cart.qty) * Number(cart.product.price);
        clone.querySelector("#st-product-price").textContent = formatAmount(itemSubTotal);
        clone.querySelectorAll("[id]").forEach(element => element.removeAttribute("id"));
        stTbody.appendChild(clone);

        total += itemSubTotal;
    });

    stSubtotalTr.querySelector("#st-product-total-amount").textContent = formatAmount(total);
    stTbody.appendChild(stSubtotalTr);
    stTbody.appendChild(stOrderShippingTr);
    stTbody.appendChild(stOrderTotalTr);

    function updateTotals() {
        const selectedCity = citySelect.options[citySelect.selectedIndex];
        const cityName = selectedCity ? selectedCity.textContent : "";
        // Nothing is charged until a city has been selected.
        let shipping = 0;
        if (citySelect.value && citySelect.value !== "0" && deliveryTypes.length >= 2) {
            // Delivery is charged once per order, never per item.
            shipping = cityName === "Colombo"
                    ? Number(deliveryTypes[0].price)
                    : Number(deliveryTypes[1].price);
        }

        stOrderShippingTr.querySelector("#st-product-shipping-charges").textContent = formatAmount(shipping);
        stOrderTotalTr.querySelector("#st-order-total-amount").textContent = formatAmount(shipping + total);
    }

    citySelect.addEventListener("change", updateTotals);
    updateTotals();
}

async function checkout() {
    const checkbox1 = document.getElementById("checkbox1").checked;
    const firstName = document.getElementById("first-name");
    const lastName = document.getElementById("last-name");
    const citySelect = document.getElementById("city-select");
    const lineOne = document.getElementById("line-one");
    const lineTwo = document.getElementById("line-two");
    const postalCode = document.getElementById("postal-code");
    const mobile = document.getElementById("mobile");

    if (!checkbox1) {
        if (!firstName.value.trim() || !lastName.value.trim()) {
            new Notification().error({message: "Please enter your first and last name."});
            return;
        }
        if (!citySelect.value || citySelect.value === "0") {
            new Notification().error({message: "Please select your city."});
            return;
        }
        if (!lineOne.value.trim() || !lineTwo.value.trim()) {
            new Notification().error({message: "Please enter your full address."});
            return;
        }
        if (!/^\d{5}$/.test(postalCode.value.trim())) {
            new Notification().error({message: "Please enter a valid 5-digit postal code."});
            return;
        }
        if (!/^(0\d{9}|\+94\d{9})$/.test(mobile.value.trim().replace(/[\s-]/g, ""))) {
            new Notification().error({message: "Please enter a valid mobile number."});
            return;
        }
    }

    const data = {
        isCurrentAddress: checkbox1,
        firstName: firstName.value,
        lastName: lastName.value,
        citySelect: citySelect.value,
        lineOne: lineOne.value,
        lineTwo: lineTwo.value,
        postalCode: postalCode.value,
        mobile: mobile.value
    };

    const response = await fetch("CheckOut", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(data)
    });

    const popup = new Notification();
    if (response.ok) {
        const json = await response.json();
        if (json.status) {
            payhere.startPayment(json.payhereJson);
        } else {
            popup.error({message: json.message});
        }
    } else if (response.status === 401) {
        window.location = "sign-in.html";
    } else {
        popup.error({message: "Something went wrong. Please try again!"});
    }
}

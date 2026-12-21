function escapeHtml(value) {
    return String(value === null || value === undefined ? "" : value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
}

function localMobile(value) {
    let digits = String(value === null || value === undefined ? "" : value).replace(/[^\d]/g, "");
    if (digits.startsWith("94") && digits.length === 11) {
        digits = digits.substring(2);
    } else if (digits.startsWith("0") && digits.length === 10) {
        digits = digits.substring(1);
    }
    return digits;
}

function canonicalMobile(value) {
    const digits = localMobile(value);
    return digits.length === 9 ? "+94" + digits : String(value || "").trim();
}

function loadUserData() {
    initHeaderDropdowns();
    viewCart();
    getCityData().then(getUserData);
}

async function getUserData() {
    const response = await fetch("MyAccount");
    if (response.ok) {
        const json = await response.json();
        document.getElementById("username").textContent = `Welcome back, ${json.firstName}`;
        document.getElementById("since").textContent = `Velora Member Since ${json.since}`;
        document.getElementById("firstName").value = json.firstName;
        document.getElementById("lastName").value = json.lastName;

        document.getElementById("addName").textContent = ` ${json.firstName} ${json.lastName}`;
        document.getElementById("addEmail").textContent = ` ${json.email}`;

        const fullName = `${json.firstName}+${json.lastName}`;
        const avatarUrl = `https://ui-avatars.com/api/?name=${fullName}&size=70`;
        document.getElementById("user-avatar").src = avatarUrl;

        if (json.hasOwnProperty("addressList") && json.addressList !== undefined) {
            const addressUL = document.getElementById("addressUL");
            json.addressList.forEach(address => {
                const lineOne = address.lineOne;
                const lineTwo = address.lineTwo;
                const city = address.city ? address.city.name : "";
                const postalCode = address.postalCode;
                const line = document.createElement("li");
                line.innerHTML = `${escapeHtml(lineOne)},<br/>` +
                        `${escapeHtml(lineTwo)},<br/>` +
                        `${escapeHtml(city)}<br/>` +
                        `${escapeHtml(postalCode)}`;
                addressUL.appendChild(line);
            });

            // The newest address is first (MyAccount orders by id desc).
            const primary = json.addressList[0];
            if (primary) {
                document.getElementById("contact").textContent = ` ${primary.mobile || ''}`;
                document.getElementById("mobile").value = localMobile(primary.mobile);
                document.getElementById("lineOne").value = primary.lineOne || '';
                document.getElementById("lineTwo").value = primary.lineTwo || '';
                document.getElementById("postalCode").value = primary.postalCode || '';
                document.getElementById("citySelect").value = String(primary.city ? primary.city.id : "");
            }
        }
    }

}

async function getCityData() {
    const response = await fetch("CityData");
    if (response.ok) {
        const json = await response.json();
        const citySelect = document.getElementById("citySelect");
        json.forEach(city => {
            let option = document.createElement("option");
            option.textContent = city.name;
            option.value = city.id;
            citySelect.appendChild(option);
        });

    }
}

async function saveChanges() {

    const firstName = document.getElementById("firstName").value;
    const lastName = document.getElementById("lastName").value;
    const mobile = canonicalMobile(document.getElementById("mobile").value);
    const lineOne = document.getElementById("lineOne").value;
    const lineTwo = document.getElementById("lineTwo").value;
    const postalCode = document.getElementById("postalCode").value;
    const cityId = document.getElementById("citySelect").value;
    const currentPassword = document.getElementById("currentPassword").value;
    const newPassword = document.getElementById("newPassword").value;
    const confirmPassword = document.getElementById("confirmPassword").value;

    const userDataObject = {
        firstName: firstName,
        lastName: lastName,
        mobile: mobile,
        lineOne: lineOne,
        lineTwo: lineTwo,
        postalCode: postalCode,
        cityId: cityId,
        currentPassword: currentPassword,
        newPassword: newPassword,
        confirmPassword: confirmPassword
    };

    const userDataJSON = JSON.stringify(userDataObject);

    const response = await fetch("MyAccount", {
        method: "PUT",
        headers: {
            "Content-Type": "application/json"
        },
        body: userDataJSON
    });

    const popup = new Notification();
    if (response.ok) {
        const json = await response.json();
        if (json.status) {
            document.getElementById("newPassword").value = "";
            document.getElementById("confirmPassword").value = "";
            getUserData();

            popup.success({
                message: json.message
            });

        } else {
            popup.error({
                message: json.message
            });
        }
    } else {
        popup.error({
            message: "Profile details update failed!"
        });
    }
}

function initHeaderDropdowns() {
    const userIcon = document.querySelector(".my-account > a");
    const dropdown = document.querySelector(".my-account-dropdown");

    // The theme's main.js also binds a click handler to this icon on pages with a
    // static header (like this one). Remove it so the two handlers don't cancel
    // each other out and leave the dropdown stuck closed.
    if (window.jQuery && userIcon) {
        jQuery(userIcon).off("click");
    }

    if (userIcon && dropdown) {
        userIcon.addEventListener("click", function (e) {
            e.preventDefault();
            dropdown.classList.toggle("open");
            userIcon.classList.toggle("close");
        });
        document.addEventListener("click", function (e) {
            if (!userIcon.contains(e.target) && !dropdown.contains(e.target)) {
                dropdown.classList.remove("open");
                userIcon.classList.remove("close");
            }
        });
    }
}

async function removeCartItem(productId) {
    try {
        const response = await fetch("RemoveCartItem", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded",
            },
            body: `prId=${productId}`
        });

        const json = await response.json();
        if (json.status) {
            await viewCart();
            new Notification().success({message: json.message});
        } else {
            new Notification().error({message: json.message});
        }
    } catch (error) {
        new Notification().error({message: "Failed to remove item"});

    }
}

async function loadOrderHistory() {
    const container = document.querySelector('#nav-orders tbody');
    container.innerHTML = `<tr><td colspan="6" class="text-center py-4"><div class="spinner"></div></td></tr>`;

    try {
        const response = await fetch("GetOrderHistory", {
            credentials: 'include'
        });

        if (!response.ok) {
            throw new Error(`HTTP error! Status: ${response.status}`);
        }

        const json = await response.json();
        container.innerHTML = '';

        if (json.status && json.orders?.length > 0) {
            json.orders.forEach(order => {
                const productsList = order.products.map(product =>
                        `<div>${escapeHtml(product.title)} (Qty: ${product.quantity})</div>`
                ).join('');

                const formattedOrderId = `#${String(order.id).padStart(4, '0')}`;
                const formattedTotal = new Intl.NumberFormat("en-US", {
                    style: 'currency',
                    currency: 'LKR',
                    minimumFractionDigits: 2
                }).format(order.total).replace('LKR', 'Rs');

                // Safely get status (fallback to "UNKNOWN")
                const status = (order.products[0]?.status || "UNKNOWN").toUpperCase();
                const statusClass = status.toLowerCase() === 'delivered' ?
                        'delivered' : 'pending';

                const row = `
                    <tr>
                        <td class="neon-text order-col-id" data-label="Order ID">${formattedOrderId}</td>
                        <td class="neon-text order-col-products" data-label="Products">${productsList}</td>
                        <td class="neon-text order-col-date" data-label="Date">${escapeHtml(order.createdAt)}</td>
                        <td class="order-col-status" data-label="Status">
                            <span class="cyber-status ${statusClass}">
                                ${escapeHtml(status)}
                            </span>
                        </td>
                        <td class="neon-text order-col-total" data-label="Total">${formattedTotal}</td>
                        <td class="order-col-actions" data-label="Actions">
                            <button class="cyber-table-button" onclick="viewInvoice(${order.id})">
                                <i class="fas fa-eye"></i> INVOICE
                            </button>
                        </td>
                    </tr>
                `;
                container.insertAdjacentHTML('beforeend', row);
            });
        } else {
            container.innerHTML = `
                <tr>
                    <td colspan="6" class="text-center py-4 neon-text">
                        No orders found
                    </td>
                </tr>
            `;
        }
    } catch (error) {
        console.error("Error loading order reports:", error);
        container.innerHTML = `
            <tr>
                <td colspan="6" class="text-center py-4 neon-text-error">
                    Failed to load orders. Please try again.
                </td>
            </tr>
        `;
        new Notification().error({message: "Error loading order reports"});
    }
}

function viewInvoice(orderId) {
    window.location.href = `invoice.html?order_id=${orderId}`;
}

// Call this function when the tab is shown or page loads
document.addEventListener('DOMContentLoaded', function () {
    loadOrderHistory();

    document.querySelector('#nav-orders').addEventListener('shown.bs.tab', loadOrderHistory);
});

// Block the side-panel CHECKOUT button when the cart is empty (my-account.html
// has its own static side-panel cart and doesn't load content-loader.js).
document.addEventListener("click", function (e) {
    const checkoutLink = e.target.closest(".cyber-checkout");
    if (!checkoutLink) return;
    const list = document.getElementById("side-panal-cart-item-list");
    const hasItems = list && list.querySelector(".cart-item");
    if (!hasItems) {
        e.preventDefault();
        new Notification().error({message: "Your cart is empty. Please add a product first."});
    }
});

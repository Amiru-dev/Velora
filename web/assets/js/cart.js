function escapeHtml(value) {
    return String(value === null || value === undefined ? "" : value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
}

async function loadCartItems() {
    const popup = new Notification();
    try {
        const response = await fetch("LoadCartItems");
        if (!response.ok)
            throw new Error("Network response was not ok");

        const json = await response.json();
        const cartContainer = document.getElementById("cart-item-container");

        if (json.status) {
            cartContainer.innerHTML = ""; // Clear existing items
            let total = 0;
            let totalQty = 0;

            if (json.cartItems.length === 0) {
                // Show empty cart template
                const emptyTemplate = document.getElementById("empty-cart-template");
                cartContainer.innerHTML = emptyTemplate.innerHTML;
            } else {
                // Process each cart item
                json.cartItems.forEach(cart => {
                    const productSubTotal = cart.product.price * cart.qty;
                    total += productSubTotal;
                    totalQty += cart.qty;

                    const cartItemHTML = `
                        <tr class="cyber-cart-item" data-id="${cart.id}">
                            <td class="cyber-td-remove">
                                <a href="#" class="remove-wishlist" data-id="${cart.id}">
                                    <i class="fas fa-times"></i>
                                </a>
                            </td>
                            <td class="cyber-td-thumbnail">
                                <a href="#">
                                    <img src="product-images/${cart.product.id}/image1.png" 
                                         alt="${escapeHtml(cart.product.title)}" 
                                         class="cyber-product-img"
                                         width="150" 
                                         height="150">
                                </a>
                            </td>
                            <td class="cyber-td-title">
                                <a href="single-product.html?id=${cart.product.id}" class="neon-text">${escapeHtml(cart.product.title)}</a>
                            </td>
                            <td class="cyber-td-price neon-text-cyan">
                                <span class="currency-symbol">Rs. </span>
                                <span>${formatCurrency(cart.product.price)}</span>
                            </td>
                            <td class="cyber-td-quantity">
                                <div class="cyber-quantity">
                                    <button class="cyber-quantity-btn minus" data-id="${cart.id}">-</button>
                                    <span class="cyber-quantity-value">${cart.qty}</span>
                                    <button class="cyber-quantity-btn plus" data-id="${cart.id}">+</button>
                                </div>
                            </td>
                            <td class="cyber-td-subtotal neon-text-cyan">
                                <span class="currency-symbol">Rs. </span>
                                <span>${formatCurrency(productSubTotal)}</span>
                            </td>
                        </tr>
                    `;
                    cartContainer.insertAdjacentHTML('beforeend', cartItemHTML);
                });
            }

            // Update totals
            updateCartTotals(totalQty, total);
            updateCartActionState();

            // Add event listeners
            addCartEventListeners();

        } else {
            popup.error({message: json.message});
            updateCartActionState();
        }
    } catch (error) {
        console.error("Error loading cart:", error);
        popup.error({message: "Failed to load cart items"});
        updateCartActionState();
    }
}


// Helper function for currency formatting
function formatCurrency(amount) {
    return new Intl.NumberFormat("en-US", {minimumFractionDigits: 2}).format(amount);
}

function cartItemCount() {
    const container = document.getElementById("cart-item-container");
    return container ? container.querySelectorAll(".cyber-cart-item").length : 0;
}

// Dim Empty Cart / Checkout actions when there is nothing to act on.
function updateCartActionState() {
    const empty = cartItemCount() === 0;
    document.querySelectorAll('#clear-cart, #cartCheckoutBtn, .cyber-checkout').forEach(function (btn) {
        btn.style.opacity = empty ? "0.45" : "";
        btn.setAttribute("aria-disabled", empty ? "true" : "false");
    });
}

// Update cart totals display
function updateCartTotals(quantity, total) {
    document.getElementById("order-total-quantity").textContent = quantity;
    document.getElementById("order-total-amount").textContent = formatCurrency(total);
}

// Add event listeners to cart elements
function addCartEventListeners() {
    // Remove previous quantity change handlers

    // Add new button handlers
    document.querySelectorAll('.cyber-quantity-btn.minus').forEach(btn => {
        btn.addEventListener('click', function (e) {
            e.preventDefault();
            const itemId = this.dataset.id;
            const valueElement = this.nextElementSibling;
            let currentQty = parseInt(valueElement.textContent);
            if (currentQty > 1) {
                valueElement.textContent = currentQty - 1;
                updateCartItem(itemId, currentQty - 1);
            }
        });
    });

    document.querySelectorAll('.cyber-quantity-btn.plus').forEach(btn => {
        btn.addEventListener('click', function (e) {
            e.preventDefault();
            const itemId = this.dataset.id;
            const valueElement = this.previousElementSibling;
            const currentQty = parseInt(valueElement.textContent);
            valueElement.textContent = currentQty + 1;
            updateCartItem(itemId, currentQty + 1);
        });
    });

    // Keep the remove item handlers
    document.querySelectorAll('.remove-wishlist').forEach(btn => {
        btn.addEventListener('click', async function (e) {
            e.preventDefault();
            await removeCartItemNow(this.dataset.id);
        });
    });
}

// Update cart item quantity
async function updateCartItem(itemId, newQty) {
    try {
        const response = await fetch("UpdateCartItem", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded",
            },
            body: `cartId=${itemId}&qty=${newQty}`
        });

        const json = await response.json();
        if (json.status) {
            loadCartItems(); // Refresh cart
            if (typeof viewCart === "function") {
                viewCart(); // refresh header cart count + side panel
            }
        } else {
            new Notification().error({message: json.message});
            loadCartItems();
        }
    } catch (error) {
        console.error("Error updating cart item:", error);
        new Notification().error({message: "Failed to update quantity"});
    }
}

// Remove item from cart
async function removeCartItemNow(itemId) {
    try {
        const response = await fetch("RemoveCartItemNow", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded",
            },
            body: `cartId=${itemId}`
        });

        const json = await response.json();
        if (json.status) {
            new Notification().success({message: json.message});
            loadCartItems();
            if (typeof viewCart === "function") {
                viewCart(); // refresh header cart count + side panel
            }
        } else {
            new Notification().error({message: json.message});
        }
    } catch (error) {
        console.error("Error removing cart item:", error);
        new Notification().error({message: "Failed to remove item"});
    }
}

// Update the cart badge shown on the navbar / side panel.
function setCartBadge(count) {
    document.querySelectorAll(".cart-count").forEach(function (el) {
        el.textContent = count;
    });
}

// Clear cart function
async function clearCart() {
    if (cartItemCount() === 0) {
        new Notification().error({message: "Your cart is already empty"});
        return;
    }
    try {
        const response = await fetch("ClearCart", {
            method: "POST"
        });

        const json = await response.json();
        if (json.status) {
            new Notification().success({message: json.message});
            // Reset the badge and the side panel straight away so the old
            // quantity never lingers in the navbar while the page reloads.
            setCartBadge(0);
            if (typeof viewCart === "function") {
                viewCart();
            }
            setTimeout(() => window.location.reload(), 600);
        } else {
            new Notification().error({message: json.message});
        }
    } catch (error) {
        console.error("Error clearing cart:", error);
        new Notification().error({message: "Failed to clear cart"});
    }
}

// Initialize cart on page load
document.addEventListener('DOMContentLoaded', function () {
    loadCartItems();

    // Clear cart button event
    document.getElementById('clear-cart')?.addEventListener('click', function (e) {
        e.preventDefault();
        clearCart();
    });

    // Block checkout (page button + side-panel link) when the cart is empty
    function guardCheckout(event) {
        if (cartItemCount() === 0) {
            event.preventDefault();
            new Notification().error({message: "Your cart is empty"});
        }
    }
    document.getElementById('cartCheckoutBtn')?.addEventListener('click', guardCheckout);
    document.addEventListener('click', function (e) {
        if (e.target.closest('.cyber-checkout')) {
            guardCheckout(e);
        }
    });
});
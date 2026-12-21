function escapeHtml(value) {
    return String(value === null || value === undefined ? "" : value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
}

function formatCurrency(amount) {
    return new Intl.NumberFormat("en-US", {minimumFractionDigits: 2}).format(amount);
}

async function loadWishlist() {
    const container = document.getElementById("cart-item-container");
    if (!container) {
        return;
    }

    try {
        const response = await fetch("LoadWishlist");
        if (response.status === 401) {
            container.innerHTML = '<tr><td colspan="6" class="text-center py-5 neon-text">'
                    + 'Please <a href="sign-in.html" class="neon-text-pink">sign in</a> to view your wishlist.'
                    + '</td></tr>';
            updateWishlistCount(0);
            updateWishlistActionState();
            return;
        }
        if (!response.ok) {
            throw new Error("Network response was not ok");
        }

        const json = await response.json();
        container.innerHTML = "";

        if (!json.status || !json.items || json.items.length === 0) {
            const emptyTemplate = document.getElementById("empty-cart-template");
            if (emptyTemplate) {
                container.innerHTML = emptyTemplate.innerHTML;
            } else {
                container.innerHTML = '<tr><td colspan="6" class="text-center py-5 neon-text">'
                        + '<i class="fas fa-shopping-cart fa-3x neon-text-secondary mb-3"></i>'
                        + '<h5 class="neon-text-pink">YOUR WISHLIST IS EMPTY</h5>'
                        + '</td></tr>';
            }
            updateWishlistCount(0);
            updateWishlistActionState();
            return;
        }

        let total = 0;
        json.items.forEach(item => {
            const itemTotal = Number(item.price);
            total += itemTotal;

            const row = document.createElement("tr");
            row.className = "cyber-cart-item";
            row.dataset.id = item.productId;

            row.innerHTML = `
                <td class="cyber-td-remove">
                    <a href="#" class="remove-wishlist" data-item-id="${escapeHtml(item.id)}" data-product-id="${escapeHtml(item.productId)}">
                        <i class="fas fa-times"></i>
                    </a>
                </td>
                <td class="cyber-td-thumbnail">
                    <a href="single-product.html?id=${escapeHtml(item.productId)}">
                        <img src="product-images/${escapeHtml(item.productId)}/image1.png"
                             alt="${escapeHtml(item.title)}"
                             class="cyber-product-img" width="150" height="150">
                    </a>
                </td>
                <td class="cyber-td-title">
                    <a href="single-product.html?id=${escapeHtml(item.productId)}" class="neon-text">${escapeHtml(item.title)}</a>
                </td>
                <td class="cyber-td-price neon-text-cyan">
                    <span class="currency-symbol">Rs. </span>
                    <span>${formatCurrency(item.price)}</span>
                </td>
            `;
            container.appendChild(row);
        });

        // Update wishlist count badge if present
        updateWishlistCount(json.items.length);
        updateWishlistActionState();

        // Attach remove event listeners
        document.querySelectorAll('.remove-wishlist').forEach(btn => {
            btn.addEventListener('click', async function (e) {
                e.preventDefault();
                const itemId = this.dataset.itemId;
                try {
                    const response = await fetch("RemoveFromWishlist", {
                        method: "POST",
                        headers: {
                            "Content-Type": "application/x-www-form-urlencoded"
                        },
                        body: "itemId=" + encodeURIComponent(itemId)
                    });
                    const json = await response.json();
                    if (json.status) {
                        loadWishlist();
                    } else {
                        new Notification().error({message: json.message || "Failed to remove from wishlist"});
                    }
                } catch (error) {
                    console.error("Error removing from wishlist:", error);
                    new Notification().error({message: "Failed to remove from wishlist"});
                }
            });
        });

    } catch (error) {
        console.error("Error loading wishlist:", error);
        container.innerHTML = '<tr><td colspan="6" class="text-center py-5 neon-text-error">'
                + 'Failed to load wishlist. Please try again.</td></tr>';
        updateWishlistActionState();
    }
}

function updateWishlistCount(count) {
    const badge = document.querySelector(".wishlist-count, .wishlist-badge");
    if (badge) {
        badge.textContent = count;
        badge.style.display = count > 0 ? "inline-block" : "none";
    }
}

function wishlistItemCount() {
    const container = document.getElementById("cart-item-container");
    return container ? container.querySelectorAll(".cyber-cart-item").length : 0;
}

// Dim Empty Wishlist / Move to Cart when there is nothing to act on.
function updateWishlistActionState() {
    const empty = wishlistItemCount() === 0;
    document.querySelectorAll('[onclick*="clearWishlist"], [onclick*="moveWishlistToCart"]').forEach(function (btn) {
        btn.style.opacity = empty ? "0.45" : "";
        btn.setAttribute("aria-disabled", empty ? "true" : "false");
    });
}

// Add a product to the wishlist (called from product pages)
async function addToWishlist(productId) {
    if (!productId) {
        // Fallback: try to read product ID from the current page URL
        const params = new URLSearchParams(window.location.search);
        productId = params.get("id");
    }
    if (!productId) {
        new Notification().error({message: "Unable to identify the product."});
        return;
    }

    try {
        const response = await fetch("AddToWishlist", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: "productId=" + encodeURIComponent(productId)
        });
        const json = await response.json();
        if (json.status) {
            new Notification().success({message: json.message});
        } else {
            new Notification().error({message: json.message || "Unable to add to wishlist"});
        }
    } catch (error) {
        console.error("Error adding to wishlist:", error);
        new Notification().error({message: "Unable to add to wishlist"});
    }
}

// Move all wishlist items to cart
async function moveWishlistToCart() {
    if (wishlistItemCount() === 0) {
        new Notification().error({message: "Your wishlist is empty"});
        return;
    }
    try {
        const response = await fetch("MoveWishlistToCart", {
            method: "POST"
        });
        const json = await response.json();
        if (json.status) {
            new Notification().success({message: json.message});
            loadWishlist();
            if (typeof viewCart === "function") {
                viewCart(); // refresh header cart count + side panel
            }
        } else {
            new Notification().error({message: json.message || "Unable to move items to cart"});
        }
    } catch (error) {
        console.error("Error moving wishlist to cart:", error);
        new Notification().error({message: "Unable to move items to cart"});
    }
}

// Styled confirmation dialog (replaces native confirm())
function showStyledConfirm(message, confirmText) {
    return new Promise(function (resolve) {
        if (!document.getElementById("velora-confirm-style")) {
            var style = document.createElement("style");
            style.id = "velora-confirm-style";
            style.textContent =
                ".velora-confirm-overlay{position:fixed;inset:0;z-index:9999;display:flex;align-items:center;justify-content:center;background:rgba(3,2,12,.75);padding:16px;}" +
                ".velora-confirm-card{width:100%;max-width:400px;background:rgba(15,12,41,.97);border:1px solid #ff00f7;border-radius:12px;box-shadow:0 0 30px rgba(255,0,247,.3);padding:28px 26px;text-align:center;color:#fff;font-family:'Rajdhani',sans-serif;}" +
                ".velora-confirm-title{color:#00f7ff;font-size:22px;font-weight:700;letter-spacing:1px;text-shadow:0 0 10px rgba(0,247,255,.6);margin-bottom:12px;}" +
                ".velora-confirm-message{color:#fff;font-size:16px;font-weight:500;line-height:1.6;margin:0 0 24px;}" +
                ".velora-confirm-actions{display:flex;gap:12px;justify-content:center;}" +
                ".velora-confirm-cancel,.velora-confirm-ok{padding:12px 22px;border-radius:10px;font-family:'Rajdhani',sans-serif;font-size:15px;font-weight:700;letter-spacing:1px;text-transform:uppercase;cursor:pointer;transition:transform .2s ease,filter .2s ease,box-shadow .2s ease;}" +
                ".velora-confirm-cancel{background:transparent;border:2px solid #00f7ff;color:#00f7ff;}" +
                ".velora-confirm-cancel:hover{background:rgba(0,247,255,.12);transform:translateY(-2px);}" +
                ".velora-confirm-ok{background:linear-gradient(135deg,#ff00f7,#9d00ff);border:0;color:#fff;box-shadow:0 8px 20px rgba(255,0,247,.35);}" +
                ".velora-confirm-ok:hover{filter:brightness(1.1);transform:translateY(-2px);}";
            document.head.appendChild(style);
        }

        var overlay = document.createElement("div");
        overlay.className = "velora-confirm-overlay";
        overlay.innerHTML =
            '<div class="velora-confirm-card" role="dialog" aria-modal="true" aria-label="Confirmation">' +
            '<div class="velora-confirm-title">Please Confirm</div>' +
            '<p class="velora-confirm-message"></p>' +
            '<div class="velora-confirm-actions">' +
            '<button type="button" class="velora-confirm-cancel">Cancel</button>' +
            '<button type="button" class="velora-confirm-ok"></button>' +
            "</div></div>";
        overlay.querySelector(".velora-confirm-message").textContent = message;
        overlay.querySelector(".velora-confirm-ok").textContent = confirmText || "Confirm";
        document.body.appendChild(overlay);

        function cleanup(result) {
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
    });
}

// Clear entire wishlist
async function clearWishlist() {
    if (wishlistItemCount() === 0) {
        new Notification().error({message: "Your wishlist is already empty"});
        return;
    }
    if (!(await showStyledConfirm("Are you sure you want to empty your wishlist?", "Yes, Empty It"))) {
        return;
    }
    try {
        const response = await fetch("ClearWishlist", {
            method: "POST"
        });
        const json = await response.json();
        if (json.status) {
            new Notification().success({message: json.message});
            loadWishlist();
        } else {
            new Notification().error({message: json.message || "Unable to clear wishlist"});
        }
    } catch (error) {
        console.error("Error clearing wishlist:", error);
        new Notification().error({message: "Unable to clear wishlist"});
    }
}

// Remove a single wishlist item (legacy name kept for inline handlers)
function hideWishlist() {
    loadWishlist();
}

// Initialize
document.addEventListener('DOMContentLoaded', function () {
    const body = document.body;
    if (body && body.getAttribute("data-page") !== "wishlist" && window.location.pathname.includes("wishlist.html")) {
        loadWishlist();
    }
    if (window.location.pathname.includes("wishlist.html")) {
        loadWishlist();
    }
});

function indexOnloadFunctions() {
    checkSessionCart();
    loadProductData();
}

async function checkSessionCart() {
    const popup = new Notification();
    const response = await fetch("CheckSessionCart");
    if (!response.ok) {
        popup.error({
            message: "Something went wrong! Try again shortly"
        });
    } else if (typeof viewCart === "function") {
        // Sign-in already merges the guest cart, but refresh the header/side
        // cart in case this call was the one that completed the merge.
        viewCart();
    }
}

async function loadProductData() {

    const popup = new Notification();
    const response = await fetch("LoadHomeData");
    if (response.ok) {
        const json = await response.json();
        if (json.status) {
            loadNewArrivals(json);
        } else {
            popup.error({
                message: "Something went wrong! Try again shortly"
            });
        }
    } else {
        popup.error({
            message: "Something went wrong! Try again shortly"
        });
    }
}

function escapeHtml(value) {
    return String(value === null || value === undefined ? "" : value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
}

function loadNewArrivals(json) {
    const new_arrival_product_container = document.getElementById("new-arrival-product-container");
    new_arrival_product_container.innerHTML = "";

    json.productList.forEach(item => {
        let product_card = `   <div class="col-xl-3 col-lg-4 col-sm-6 col-12 mb--30">
                                        <div class="axil-product product-style-one">
                                            <div class="thumbnail">
                                                <a href="single-product.html?id=${item.id}">
                                                    <img data-sal-delay="200" data-sal-duration="800" loading="lazy" class="main-img" src="product-images/${item.id}/image1.png" alt="Product Images" onerror="this.onerror=null;this.src='assets/images/product/product-01.png'">
                                                    <img class="hover-img" src="product-images/${item.id}/image2.png" alt="Product Images" onerror="this.onerror=null;this.src='assets/images/product/product-01.png'">
                                                </a>

                                                <div class="product-hover-action">
                                                    <ul class="cart-action">
                                                        <li class="quickview"><a href="single-product.html?id=${item.id}"><i class="far fa-eye"></i></a></li>
                                                       <li class="select-option">
                                                            <a onclick="addToCart(${item.id},1);" style="cursor: pointer;">Add To Cart</a>
                                                       <li class="wishlist">
                                                            <a onclick="addToWishlist(${item.id})" style="cursor: pointer;">
                                                                <i class="far fa-heart"></i>
                                                            </a>
                                                        </li>
                                                    </ul>
                                                </div>
                                            </div>
                                            <div class="product-content">
                                                <div class="inner">
                                                    <h5 class="title"><a href="single-product.html?id=${item.id}">${escapeHtml(item.title)}</a></h5>
                                                    <div class="product-price-variant">
                                                        <span class="price current-price">Rs. ${new Intl.NumberFormat(
                "en-US",
                {minimumFractionDigits: 2})
                .format(item.price)}</span>
                                                    </div>
                                                  <div class="color-variant-wrapper">
                                                        <ul class="color-variant">
                                                            <li class="color-extra-01 active">
                                                                <span class="color-outer" style="--border-color: #00f0ff;">
                                                                    <span class="color-inner" style="background-color:${escapeHtml(item.color.value)};"></span>
                                                                </span>
                                                            </li>
                                                        </ul>
                                                    </div>
                                                </div>
                                            </div>
                                        </div>
                                    </div>`;
        new_arrival_product_container.innerHTML += product_card;
    });
}

async function addToCart(productId, qty) {
    const popup = new Notification();
    const response = await fetch("AddToCart?prId=" + productId + "&qty=" + qty, {method: "POST"});
    if (response.ok) {
        const json = await response.json();
        if (json.status) {
            viewCart();
            popup.success({
                message: "Added to cart successfully"
            });

        } else {
            popup.error({
                message: "Something went wrong. Try again"
            });
        }
    } else {
        popup.error({
            message: "Something went wrong. Try again"
        });
    }
}

async function viewCart() {
    const popup = new Notification();
    const response = await fetch("LoadCartItems");
    if (response.ok) {
        const json = await response.json();
        if (json.status) {
            const side_panel_cart_item_list = document.getElementById("side-panal-cart-item-list");
            side_panel_cart_item_list.innerHTML = "";

            let total = 0;
            let totalQty = 0;
            json.cartItems.forEach(cart => {
                let productSubTotal = cart.product.price * cart.qty;
                total += productSubTotal;
                totalQty += cart.qty;
                let cartItem = `<li class="cart-item" data-product-id="${cart.product.id}">
                    <div class="item-img">
                        <a href="single-product.html?id=${cart.product.id}">
                            <img src="product-images/${cart.product.id}/image1.png" alt="${escapeHtml(cart.product.title)}">
                        </a>
                        <button class="close-btn" onclick="removeCartItem(${cart.product.id})" 
                                aria-label="Remove item">
                            <i class="fas fa-times"></i>
                        </button>
                    </div>
                    <div class="item-content">
                        <h3 class="item-title">
                            <a href="single-product.html?id=${cart.product.id}">${escapeHtml(cart.product.title)}</a>
                        </h3>
                        <div class="item-price">
                            <span class="currency-symbol">Rs. </span>
                            ${new Intl.NumberFormat("en-US", {minimumFractionDigits: 2}).format(cart.product.price)}
                        </div>
                        <div class="pro-qty item-quantity">
                            <input type="number" class="quantity-input" value="${cart.qty}" min="1" 
                                   onchange="updateCartItemQty(${cart.id}, this.value)">
                        </div>
                    </div>
                </li>`;
                side_panel_cart_item_list.innerHTML += cartItem;
            });

            updateCartCount(totalQty);

            document.getElementById("side-panel-cart-sub-total").innerHTML = new Intl.NumberFormat("en-US",
                    {minimumFractionDigits: 2})
                    .format(total);
            updateCartCount(totalQty);
        } else {
//            popup.error({
//                message: json.message
//            });
        }
    } else {
        popup.error({
            message: "Cart Items loading failed..."
        });
    }
}

function updateCartCount(count) {
    // Update every badge: a page can contain more than one header (static +
    // injected), and only updating the first one leaves a stale count behind.
    document.querySelectorAll(".cart-count").forEach(function (el) {
        el.textContent = count;
    });
}

async function updateCartItemQty(cartId, qty) {
    const requestedQty = parseInt(qty, 10);
    if (!Number.isInteger(requestedQty) || requestedQty < 1) {
        new Notification().error({message: "Enter a valid quantity"});
        viewCart();
        return;
    }

    try {
        const response = await fetch("UpdateCartItem", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: `cartId=${encodeURIComponent(cartId)}&qty=${encodeURIComponent(requestedQty)}`
        });
        const json = await response.json();
        if (!json.status) {
            new Notification().error({message: json.message || "Failed to update quantity"});
        }
        viewCart();
    } catch (error) {
        console.error("Error updating cart quantity:", error);
        new Notification().error({message: "Failed to update quantity"});
        viewCart();
    }
}





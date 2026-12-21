function initHeaderDropdowns() {
    const userIcon = document.querySelector(".my-account > a");
    const dropdown = document.querySelector(".my-account-dropdown");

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

function handleAccountSignOut(event) {
    if (event) {
        event.preventDefault();
    }
    fetch("SignOut")
        .then(function (response) {
            if (response.ok) {
                return response.json();
            }
            throw new Error("Logout failed");
        })
        .then(function () {
            window.location = "sign-in.html";
        })
        .catch(function () {
            window.location.reload();
        });
}

function initAccountDropdown() {
    fetch("SignIn", { credentials: "include" })
        .then(function (response) {
            return response.ok ? response.json() : null;
        })
        .then(function (json) {
            const signedIn = !!(json && json.status);
            const loginLink = document.getElementById("account-login-link");
            const regFooter = document.getElementById("account-reg-footer");

            if (!loginLink) {
                return;
            }

            if (signedIn) {
                const textSpan = loginLink.querySelector(".cyberpunk-btn-text");
                if (textSpan) {
                    textSpan.textContent = "Logout";
                }
                loginLink.setAttribute("href", "javascript:void(0)");
                loginLink.classList.add("logout-link");
                loginLink.addEventListener("click", handleAccountSignOut);
                if (regFooter) {
                    regFooter.style.display = "none";
                }
            } else {
                const textSpan = loginLink.querySelector(".cyberpunk-btn-text");
                if (textSpan) {
                    textSpan.textContent = "Login";
                }
                loginLink.setAttribute("href", "sign-in.html");
                loginLink.classList.remove("logout-link");
                loginLink.removeEventListener("click", handleAccountSignOut);
                if (regFooter) {
                    regFooter.style.display = "";
                }
            }
        })
        .catch(function () {
            // Keep the default "Login" state if the session check fails.
        });
}

function loadHeader() {
    const data = `<div class="axil-header-top">
    <div class="container">
        <div class="row align-items-center">
            <div class="col-sm-6">
                <div class="header-top-dropdown">
                    <div class="dropdown">
                        <button class="dropdown-toggle" type="button" data-bs-toggle="dropdown" aria-expanded="false">
                            English
                        </button>
                        <ul class="dropdown-menu">
                            <li><a class="dropdown-item" href="#">English</a></li>
                        </ul>
                    </div>
                    <div class="dropdown">
                        <button class="dropdown-toggle" type="button" data-bs-toggle="dropdown" aria-expanded="false">
                            LKR
                        </button>
                        <ul class="dropdown-menu">
                            <li><a class="dropdown-item" href="#">LKR</a></li>
                        </ul>
                    </div>
                </div>
            </div>
            <div class="col-sm-6">
                <div class="header-top-link">
                    <ul class="quick-link">
                        <li><a href="help.html">Help</a></li>
                        <li><a href="sign-up.html">Join Us</a></li>
                        <li><a href="sign-in.html">Sign In</a></li>
                    </ul>
                </div>
            </div>
        </div>
    </div>
</div>
<!-- Start Mainmenu Area  -->
<div id="axil-sticky-placeholder"></div>
<div class="axil-mainmenu">
    <div class="container">
        <div class="header-navbar">
            <div class="header-brand">
                <a href="index.html" class="logo logo-dark">
                    <img src="assets/images/logo/artwork.png" alt="Site Logo">
                </a>
            </div>
            <div class="header-main-nav">
                <!-- Start Mainmanu Nav -->
                <nav class="mainmenu-nav">
                    <button class="mobile-close-btn mobile-nav-toggler"><i class="fas fa-times"></i></button>
                    <div class="mobile-nav-brand">
                        <a href="index.html" class="logo">
                            <img src="assets/images/logo/artwork.png" alt="Site Logo">
                        </a>
                    </div>
                    <ul class="mainmenu">
                        <li><a href="index.html">Home</a></li>
                        <li><a href="about-us.html">About Us</a></li>
                        <li><a href="contact-us.html">Contact Us</a></li>
                    </ul>
                </nav>
    
    
<style>
/* Hero Section Styles */
.header-brand .logo img,
.mobile-nav-brand .logo img {
    max-height: 60px;   /* Prevents it from getting too large */
    min-height: 40px;   /* Ensures it's visible on small screens */
    height: auto;
    width: auto;
}
    </style>

                <!-- End Mainmanu Nav -->
            </div>
            <div class="header-action">
                <ul class="action-list">
                    <li class="axil-search">
                        <a href="javascript:void(0)" class="header-search-icon" title="Search">
                            <i class="flaticon-magnifying-glass"></i>
                        </a>
                    </li>
                    <li class="wishlist">
                        <a href="wishlist.html">
                            <i class="flaticon-heart"></i>
                        </a>
                    </li>
                   <li class="shopping-cart">
                        <a href="#" onclick="viewCart();" class="cart-dropdown-btn">
                            <span class="cart-count">0</span>
                            <i class="flaticon-shopping-cart"></i>
                        </a>
                    </li>
                    <li class="my-account">
                        <a href="javascript:void(0)">
                            <i class="flaticon-person"></i>
                        </a>
                        <div class="my-account-dropdown">
                            <span class="title">QUICKLINKS</span>
                            <ul>
                                <li>
                                    <a href="my-account.html">My Account</a>
                                </li>
                                <li>
                                    <a href="help.html">Support</a>
                                </li>
                            </ul>
                          <div class="login-btn">
    <a href="sign-in.html" class="axil-btn cyberpunk-login-btn" id="account-login-link">
        <span class="cyberpunk-btn-text">Login</span>
        <span class="cyberpunk-btn-glow"></span>
    </a>
</div>

<style>
    .cyberpunk-login-btn {
        background: linear-gradient(90deg, #00f7ff, #ff00f7);
        color: #000;
        font-weight: 700;
        letter-spacing: 1px;
        text-transform: uppercase;
        border: none;
        padding: 12px 30px;
        border-radius: 4px;
        position: relative;
        overflow: hidden;
        transition: all 0.3s ease;
        text-decoration: none;
        display: inline-block;
        box-shadow: 0 0 10px rgba(0, 247, 255, 0.3);
        position: relative;
        z-index: 1;
    }
    
    .cyberpunk-login-btn:hover {
        background: linear-gradient(90deg, #00f7ff, #ff00f7);
        transform: translateY(-2px);
        box-shadow: 0 0 20px rgba(255, 0, 247, 0.5);
    }
    
    .cyberpunk-login-btn:active {
        transform: translateY(0);
    }
    
    .cyberpunk-btn-text {
        position: relative;
        z-index: 2;
    }
    
    .cyberpunk-btn-glow {
        position: absolute;
        top: 0;
        left: 0;
        width: 100%;
        height: 100%;
        background: linear-gradient(90deg, 
            rgba(0, 247, 255, 0.3), 
            rgba(255, 0, 247, 0.3));
        opacity: 0;
        transition: opacity 0.3s ease;
        z-index: 1;
    }
    
    .cyberpunk-login-btn:hover .cyberpunk-btn-glow {
        opacity: 1;
    }
</style>
                            <div class="reg-footer text-center" id="account-reg-footer">No account yet? <a href="sign-up.html" class="btn-link">REGISTER HERE.</a></div>
                        </div>
                    </li>
                    <li class="axil-mobile-toggle">
                        <button class="menu-btn mobile-nav-toggler">
                            <i class="flaticon-menu-2"></i>
                        </button>
                    </li>
                </ul>
            </div>
        </div>
    </div>
</div>
    
<!-- End Mainmenu Area -->`;
    document.querySelector("header").innerHTML = data;
}


function loadFooter() {
    const data = `<!-- Cyberpunk Footer Top Area -->
<div class="footer-top cyber-footer-top separator-top">
    <div class="container">
        <div class="row">
            <!-- Support Widget -->
            <div class="col-lg-3 col-sm-6">
                <div class="axil-footer-widget cyber-widget">
                    <h5 class="widget-title cyber-title"><i class="fas fa-headset"></i> Support</h5>
                    <div class="inner">
                        <ul class="support-list-item cyber-list">
                            <li><a href="mailto:support@velora.lk"><i class="fas fa-envelope cyber-icon"></i> <span class="cyber-text">support@velora.lk</span></a></li>
                            <li><a href="tel:"><i class="fas fa-phone-alt cyber-icon"></i> <span class="cyber-text">011 253 3785</span></a></li>
                        </ul>
                    </div>
                </div>
            </div>

        <!-- Account Widget -->
<div class="col-lg-3 col-sm-6">
    <div class="axil-footer-widget cyber-widget">
        <h5 class="widget-title cyber-title"><i class="fas fa-user-shield"></i> Account</h5>
        <div class="inner">
            <ul class="cyber-list">
                <li><a href="my-account.html"><i class="fas fa-user-cog cyber-icon"></i> <span class="cyber-link-text">My Account</span></a></li>
                <li><a href="sign-in.html"><i class="fas fa-sign-in-alt cyber-icon"></i> <span class="cyber-link-text">Login / Register</span></a></li>
                <li><a href="cart.html"><i class="fas fa-shopping-cart cyber-icon"></i> <span class="cyber-link-text">Cart</span></a></li>
                <li><a href="wishlist.html"><i class="fas fa-heart cyber-icon"></i> <span class="cyber-link-text">Wishlist</span></a></li>
                <li><a href="search.html"><i class="fas fa-store cyber-icon"></i> <span class="cyber-link-text">Shop</span></a></li>
            </ul>
        </div>
    </div>
</div>

<!-- Quick Links Widget -->
<div class="col-lg-3 col-sm-6">
    <div class="axil-footer-widget cyber-widget">
        <h5 class="widget-title cyber-title"><i class="fas fa-external-link-alt"></i> Quick Links</h5>
        <div class="inner">
            <ul class="cyber-list">
                <li><a href="privacy-policy.html"><i class="fas fa-lock cyber-icon"></i> <span class="cyber-link-text">Privacy Policy</span></a></li>
                <li><a href="terms-of-use.html"><i class="fas fa-file-contract cyber-icon"></i> <span class="cyber-link-text">Terms Of Use</span></a></li>
                <li><a href="faq.html"><i class="fas fa-question-circle cyber-icon"></i> <span class="cyber-link-text">FAQ</span></a></li>
                <li><a href="contact-us.html"><i class="fas fa-envelope cyber-icon"></i> <span class="cyber-link-text">Contact</span></a></li>
            </ul>
        </div>
    </div>
</div>
    
            <!-- Download App Widget -->
            <div class="col-lg-3 col-sm-6">
                <div class="axil-footer-widget cyber-widget">
                    <h5 class="widget-title cyber-title"><i class="fas fa-mobile-alt"></i> Download App</h5>
                    <div class="inner">
                       <div class="download-btn-group text-center py-8">
    <p class="cyber-text mb-4 text-cyberpink text-lg font-semibold">
        Get our app now
    </p>
    <div class="flex justify-center items-center gap-4 flex-wrap">
        <!-- App Store Button -->
        <a href="#" class="cyber-app-btn">
            <img src="assets/images/others/app-store.png" alt="App Store" class="h-14 w-auto">
        </a>

        <!-- Play Store Button -->
        <a href="#" class="cyber-app-btn">
            <img src="assets/images/others/play-store.png" alt="Play Store" class="h-14 w-auto">
        </a>
    </div>
</div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- Cyberpunk Copyright Area -->
<div class="copyright-area cyber-copyright copyright-default separator-top">
    <div class="container">
        <div class="row align-items-center">
            <div class="col-xl-4">
                <div class="social-share cyber-social">
                    <a href="#" class="cyber-social-icon"><i class="fab fa-facebook-f"></i></a>
                    <a href="#" class="cyber-social-icon"><i class="fab fa-instagram"></i></a>
                    <a href="#" class="cyber-social-icon"><i class="fab fa-x-twitter"></i></a>
                    <a href="#" class="cyber-social-icon"><i class="fab fa-linkedin-in"></i></a>
                </div>
            </div>
            <div class="col-xl-4 col-lg-12">
                <div class="copyright-left d-flex flex-wrap justify-content-center">
                    <ul class="quick-link cyber-copyright-text">
                        <li>©2025. All rights reserved by <a target="_blank" href="index.html" class="cyber-brand">VELORA</a>.</li>
                    </ul>
                </div>
            </div>
            <div class="col-xl-4 col-lg-12">
                <div class="copyright-right d-flex flex-wrap justify-content-xl-end justify-content-center align-items-center">
                    <span class="card-text cyber-payment-text">Secure Payments:</span>
                    <ul class="payment-icons-bottom quick-link cyber-payments">
                        <li><img src="assets/images/icons/mastercard.png" alt="Mastercard" class="cyber-payment-icon"></li>
                        <li><img src="assets/images/icons/visa.png" alt="Visa" class="cyber-payment-icon"></li>
                    </ul>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- Cyberpunk Search Modal -->
<div class="header-search-modal cyber-search-modal" id="header-search-modal">
    <button class="card-close sidebar-close cyber-close-btn"><i class="fas fa-times"></i></button>
    <div class="header-search-wrap cyber-search-wrap">
        <div class="card-header cyber-search-header">
            <form action="#">
                <div class="input-group cyber-search-group">
                    <input type="search" 
                           class="form-control cyber-search-input me-5" 
                           name="prod-search" 
                           id="prod-search" 
                           placeholder="SEARCH..." 
                           style="color: white;::placeholder { color: white !important; }">
                    <button type="submit" class="axil-btn cyber-search-btn">
                        <i class="fas fa-search"></i>
                        <span class="cyber-btn-glow"></span>
                    </button>
                </div>
            </form>
        </div>
        <div class="card-body cyber-search-body">
            <div class="search-result-header cyber-result-header">
                <h6 class="title cyber-result-title"><i class="fas fa-bolt text-warning"></i> 0 RESULT FOUND</h6>
                <a href="#" class="view-all cyber-view-all">VIEW ALL <i class="fas fa-external-link-alt"></i></a>
            </div>
           
            <div class="psearch-results" style="color: white;">
                What are you looking for?
            </div>
        </div>
    </div>
</div>

<style>
/* Cyberpunk Search Modal Styles */
.cyber-search-modal {
    background: rgba(15, 12, 41, 0.98) !important;
    backdrop-filter: blur(10px);
    border-left: 3px solid #00f7ff;
    box-shadow: 0 0 30px rgba(0, 247, 255, 0.3);
}

.cyber-close-btn {
    color: #ff00f7 !important;
    background: transparent;
    border: none;
    font-size: 1.5rem;
    position: absolute;
    top: 20px;
    right: 20px;
    transition: all 0.3s ease;
    text-shadow: 0 0 5px rgba(255, 0, 247, 0.5);
}

.cyber-close-btn:hover {
    transform: rotate(90deg);
    color: #00f7ff !important;
    text-shadow: 0 0 5px rgba(0, 247, 255, 0.5);
}

.cyber-search-wrap {
    background: transparent;
    border: none;
}

.cyber-search-header {
    border-bottom: 1px solid rgba(255, 0, 247, 0.3);
}

.cyber-search-group {
    border: 1px solid rgba(0, 247, 255, 0.3);
    border-radius: 4px;
    overflow: hidden;
    padding: 5px; /* Added padding to container */
    background: rgba(0, 0, 0, 0.3);
    align-items: center; /* Better vertical alignment */
}

.cyber-search-input {
   background: transparent !important;
    border: none !important;
    padding: 10px 15px;
    flex-grow: 1;
    margin-right: 20px; /* Added space between input and button */
}

.cyber-search-input::placeholder {
    color: rgba(255,255,255,0.7) !important;
    text-transform: uppercase;
}

.cyber-search-input:focus {
    background: rgba(0, 0, 0, 0.5) !important;
    box-shadow: 0 0 10px rgba(0, 247, 255, 0.3);
}

.cyber-search-btn {
     background: linear-gradient(90deg, #00f7ff, #ff00f7);
    color: #000 !important;
    border: none;
    padding: 0 20px;
    height: 100%; /* Full height button */
    min-width: 50px; /* Minimum width */
    transition: all 0.3s ease;
}

.cyber-btn-glow {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background: linear-gradient(90deg, 
        rgba(0, 247, 255, 0.3), 
        rgba(255, 0, 247, 0.3));
    opacity: 0;
    transition: opacity 0.3s ease;
}

.cyber-search-btn:hover .cyber-btn-glow {
    opacity: 1;
}

.cyber-result-header {
    border-bottom: 1px solid rgba(255, 0, 247, 0.3);
    padding-bottom: 15px;
}

.cyber-result-title {
    color: #00f7ff;
    text-transform: uppercase;
    letter-spacing: 1px;
    font-size: 0.9rem;
}

.cyber-view-all {
    color: #fff;
    text-decoration: none;
    transition: all 0.3s;
    font-size: 0.9rem;
}

.cyber-view-all:hover {
    color: #ff00f7;
}

.cyber-view-all i {
    margin-left: 5px;
    transition: transform 0.3s;
}

.cyber-view-all:hover i {
    transform: translateX(3px);
}

 body {
        background-color: #121212;
        color: #e0e0e0;
    }
    
     .psearch-results {
        background-color: #1e1e1e;
        padding: 20px;
        border-radius: 8px;
        margin: 15px 0;
    }
    
    .axil-product-list {
        display: flex;
        gap: 20px;
        padding: 15px;
        border-radius: 6px;
        transition: all 0.3s ease;
    }
    
    .axil-product-list:hover {
        background-color: #2a2a2a;
    }
    
    .thumbnail {
        position: relative;
        flex-shrink: 0;
    }

.cyber-product-result {
    background: rgba(15, 12, 41, 0.5);
    border: 1px solid rgba(0, 247, 255, 0.2);
    transition: all 0.3s ease;
}

.cyber-product-result:hover {
    border-color: #ff00f7;
    transform: translateX(5px);
    box-shadow: 0 5px 15px rgba(255, 0, 247, 0.2);
}

.cyber-result-img {
    max-height: 80px;
    width: auto;
}

.cyber-img-overlay {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background: linear-gradient(135deg, 
        rgba(0, 247, 255, 0.1), 
        rgba(255, 0, 247, 0.1));
    opacity: 0;
    transition: opacity 0.3s;
}

.cyber-product-result:hover .cyber-img-overlay {
    opacity: 1;
}

.cyber-result-content {
        flex-grow: 1;
        display: flex;
        flex-direction: column;
        justify-content: space-between;
    }

.cyber-product-link {
    color: #fff;
    text-decoration: none;
    transition: all 0.3s;
    font-weight: 600;
}

.cyber-product-link:hover {
    color: #00f7ff;
}

.cyber-product-link i {
    margin-left: 5px;
    transition: transform 0.3s;
}

.cyber-product-link:hover i {
    transform: translateX(3px);
}

.cyber-result-price {
    color: #00f7ff !important;
    font-weight: 700;
}

.cyber-product-actions {
    display: flex;
    gap: 10px;
}
    
.cart-btn, .cyber-cart-btn {
        display: flex;
        align-items: center;
        justify-content: center;
        width: 36px;
        height: 36px;
        border-radius: 50%;
        background-color: #ffffff;
        color: #121212;
        text-decoration: none;
        transition: all 0.3s ease;
    }

.cyber-cart-btn:hover {
    background: #ff00f7;
    color: #000;
    transform: translateY(-3px);
}
</style>
    

<!-- Cyberpunk Cart Dropdown -->
<div class="cart-dropdown cyber-cart-dropdown" id="cart-dropdown">
    <div class="cart-content-wrap cyber-cart-wrap">
        <div class="cart-header cyber-cart-header">
            <h2 class="header-title cyber-cart-title"><i class="fas fa-shopping-bag"></i> CART REVIEW</h2>
            <button class="cart-close sidebar-close cyber-close-btn"><i class="fas fa-times"></i></button>
        </div>
        <div class="cart-body cyber-cart-body">
            <ul class="cart-item-list cyber-cart-list" id="side-panal-cart-item-list">
                <!-- Cart items will be dynamically inserted here -->
            </ul>
        </div>
        <div class="cart-footer cyber-cart-footer">
            <h3 class="cart-subtotal cyber-cart-total">
                <span class="subtotal-title">SUBTOTAL:</span>
                <span class="subtotal-amount cyber-total-amount" id="side-panel-cart-sub-total">Rs. 0.00</span>
            </h3>
            <div class="group-btn cyber-cart-btns">
                <a href="cart.html" class="axil-btn btn-bg-primary cyber-view-cart">VIEW CART</a>
                <a href="checkout.html" class="axil-btn btn-bg-secondary cyber-checkout">CHECKOUT</a>
            </div>
        </div>
    </div>
</div>

<div class="closeMask cyber-mask"></div>

<style>
/* Cyberpunk Footer Styles */
.cyber-footer-top {
    background: linear-gradient(135deg, #0f0c29, #302b63);
    padding: 60px 0 40px;
    border-top: 1px solid #ff00f7;
    position: relative;
    overflow: hidden;
}

.cyber-footer-top::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 3px;
    background: linear-gradient(90deg, #00f7ff, #ff00f7);
}
    
.cyber-widget {
    margin-bottom: 30px;
}

.cyber-title {
    color: #00f7ff;
    font-size: 18px;
    font-weight: 700;
    text-transform: uppercase;
    letter-spacing: 1px;
    margin-bottom: 25px;
    position: relative;
    display: flex;
    align-items: center;
}

.cyber-title i {
    margin-right: 10px;
}

.cyber-list {
    list-style: none;
    padding: 0;
    margin: 0;
}

.cyber-list li {
    margin-bottom: 12px;
    position: relative;
    padding-left: 25px;
}

.cyber-list li::before {
    content: '>';
    position: absolute;
    left: 0;
    color: #ff00f7;
    font-weight: bold;
}

.cyber-list a {
    color: #fff !important; /* Force white text */
    text-decoration: none;
    transition: all 0.3s;
    display: flex;
    align-items: center;
}

.cyber-list a:hover {
    color: #fff !important; /* Keep white on hover */
    transform: translateX(5px);
}

.cyber-icon {
                position: static;
                flex-shrink: 0;
    margin-right: 10px;
    color: #ff00f7;
    width: 16px;
    text-align: center;
}

.cyber-text {
    color: #fff;
    transition: all 0.3s;
}

.cyber-app-btn {
    display: inline-block;
    margin-right: 10px;
    margin-bottom: 10px;
    transition: all 0.3s;
    border-radius: 6px;
    overflow: hidden;
    border: 1px solid rgba(255,255,255,0.1);
}

.cyber-app-btn:hover {
    transform: translateY(-3px);
    box-shadow: 0 5px 15px rgba(0, 247, 255, 0.3);
}

.cyber-app-img {
    max-height: 40px;
    width: auto;
}
     
.cyber-link-text {
    color: inherit; /* Inherits the white color from parent */
    transition: inherit;
}

/* Copyright Area */
.cyber-copyright {
    background: linear-gradient(135deg, #0f0c29, #302b63, #24243e);
    padding: 20px 0;
    border-top: 1px solid rgba(255, 0, 247, 0.2);
    color: #fff;
}

.cyber-copyright-text {
    color: rgba(255, 255, 255, 0.75);
    font-size: 14px;
    list-style: none;
    padding: 0;
    margin: 0;
}

.cyber-copyright-text a {
    color: #00f7ff;
    text-decoration: none;
    font-weight: bold;
}

.cyber-copyright-text a:hover {
    color: #ff00c8;
}

.cyber-social-icon {
    color: #fff;
    width: 36px;
    height: 36px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(255, 255, 255, 0.08);
    transition: all 0.3s;
    box-shadow: 0 0 10px rgba(0, 247, 255, 0.3);
}

.cyber-social-icon:hover {
    background: #00f7ff;
    color: #000;
    transform: translateY(-3px);
}

.cyber-payment-text {
    color: rgba(255, 255, 255, 0.7);
    margin-right: 10px;
    font-size: 14px;
}

.cyber-payments {
    display: flex;
    gap: 10px;
}

.cyber-payment-icon {
    height: 24px;
    filter: grayscale(100%) brightness(2);
    transition: all 0.3s ease;
}

.cyber-payment-icon:hover {
    filter: none;
}

/* Search Modal */
.cyber-search-modal {
    background: rgba(15, 12, 41, 0.95);
    backdrop-filter: blur(10px);
    border-left: 3px solid #00f7ff;
}

.cyber-close-btn {
    color: #fff;
    background: transparent;
    border: none;
    font-size: 24px;
    transition: all 0.3s;
}

.cyber-close-btn:hover {
    color: #ff00f7;
    transform: rotate(90deg);
}

.cyber-search-wrap {
    background: transparent;
}

.cyber-search-header {
    border-bottom: 1px solid rgba(255, 0, 247, 0.2);
}

.cyber-search-group {
    border: 1px solid rgba(0, 247, 255, 0.2);
}

.cyber-search-input {
    background: rgba(0, 0, 0, 0.3);
    color: #fff;
    border: none;
    padding: 15px;
    font-family: 'Orbitron', sans-serif;
    letter-spacing: 1px;
}

.cyber-search-input::placeholder {
    color: rgba(255,255,255,0.5);
    text-transform: uppercase;
}

.cyber-search-btn {
    background: linear-gradient(90deg, #ff00f7, #00f7ff);
    color: #000;
    border: none;
    padding: 0 20px;
}

.cyber-result-header {
    border-bottom: 1px solid rgba(255, 0, 247, 0.2);
    padding-bottom: 15px;
}

.cyber-result-title {
    color: #00f7ff;
    text-transform: uppercase;
    letter-spacing: 1px;
}

.cyber-view-all {
    color: #fff;
    text-decoration: none;
    transition: all 0.3s;
}

.cyber-view-all:hover {
    color: #ff00f7;
}

.cyber-product-result {
    background: rgba(0, 0, 0, 0.3);
    border: 1px solid rgba(0, 247, 255, 0.1);
    transition: all 0.3s;
}

.cyber-product-result:hover {
    border-color: #ff00f7;
    transform: translateX(5px);
}

.cyber-result-img {
    max-height: 80px;
    width: auto;
}

.cyber-result-name a {
    color: #fff;
    text-decoration: none;
    transition: all 0.3s;
}

.cyber-result-name a:hover {
    color: #00f7ff;
}

.cyber-result-price {
    color: #00f7ff;
    font-weight: 700;
}
    
.cart-btn, .cyber-cart-btn {
        display: flex;
        align-items: center;
        justify-content: center;
        width: 36px;
        height: 36px;
        border-radius: 50%;
        background-color: #ffffff;
        color: #121212;
        text-decoration: none;
        transition: all 0.3s ease;
    }

.cyber-cart-btn:hover {
    background: #ff00f7;
    color: #000;
}

/* Cart Dropdown */
.cyber-cart-dropdown {
    background: rgba(15, 12, 41, 0.95);
    backdrop-filter: blur(10px);
    border-left: 3px solid #ff00f7;
}

.cyber-cart-header {
    border-bottom: 1px solid rgba(255, 0, 247, 0.2);
}

.cyber-cart-title {
    color: #00f7ff;
    text-transform: uppercase;
    letter-spacing: 1px;
    display: flex;
    align-items: center;
}

.cyber-cart-title i {
    margin-right: 10px;
}

.cyber-cart-list {
    max-height: 300px;
    overflow-y: auto;
}

.cyber-cart-footer {
    border-top: 1px solid rgba(255, 0, 247, 0.2);
}

.cyber-cart-total {
    color: #fff;
    font-size: 18px;
}

.cyber-total-amount {
    color: black;
    font-weight: 700;
}

.cyber-view-cart {
     background: linear-gradient(45deg, #111 0%, #222 100%);
    color: #0ff;
    text-shadow: 0 0 5px #0ff;
    outline-color: #0ff;
}

.cyber-checkout {
    background: linear-gradient(45deg, #111 0%, #222 100%);
    color: #f0f;
    text-shadow: 0 0 5px #f0f;
    outline-color: #f0f;
}

.cyber-mask {
    background: rgba(0, 0, 0, 0.7);
    backdrop-filter: blur(5px);
}

/* Responsive Adjustments */
@media (max-width: 991px) {
    .cyber-footer-top {
        padding: 40px 0 20px;
    }
    
    .cyber-widget {
        margin-bottom: 30px;
    }
    
    .cyber-title {
        font-size: 16px;
    }
}

.group-btn.cyber-cart-btns {
    display: flex;
    gap: 15px;
    margin-top: 20px;
}
    
    
.axil-btn {
    position: relative;
    padding: 12px 30px;
    font-family: 'Courier New', monospace;
    font-weight: bold;
    text-transform: uppercase;
    letter-spacing: 2px;
    border: none;
    border-radius: 0;
    outline: 2px solid transparent;
    transition: all 0.3s ease;
    cursor: pointer;
    text-decoration: none;
    text-align: center;
    overflow: hidden;
    box-shadow: 0 0 10px rgba(0, 255, 255, 0);
    background: #111;
    color: #0ff;
}
    
    
.cyber-view-cart:hover {
    background: linear-gradient(45deg, #111 0%, #0ff 100%);
    color: #000;
    text-shadow: 0 0 5px #000;
    box-shadow: 0 0 15px #0ff, 0 0 25px #0ff;
    outline-color: transparent;
    transform: translateY(-2px);
}


.cyber-checkout:hover {
    background: linear-gradient(45deg, #111 0%, #f0f 100%);
    color: #000;
    text-shadow: 0 0 5px #000;
    box-shadow: 0 0 15px #f0f, 0 0 25px #f0f;
    outline-color: transparent;
    transform: translateY(-2px);
}
    .axil-btn:hover::before {
    content: '';
    position: absolute;
    top: -2px;
    left: -2px;
    right: -2px;
    bottom: -2px;
    background: linear-gradient(45deg, #0ff, #f0f, #0ff, #f0f);
    background-size: 400%;
    opacity: 0;
    z-index: -1;
    filter: blur(5px);
    animation: cyberGlow 3s linear infinite;
    transition: opacity 0.3s ease;
}

.axil-btn:hover::before {
    opacity: 0.7;
}
@keyframes cyberGlow {
    0% { background-position: 0 0; }
    50% { background-position: 300% 0; }
    100% { background-position: 0 0; }
}

/* Optional: Add scanline effect to buttons */
.axil-btn::after {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 1px;
    background: rgba(0, 255, 255, 0.3);
    animation: scanline 2s linear infinite;
    opacity: 0.5;
}

@keyframes scanline {
    from { top: 0; }
    to { top: 100%; }
}

@media (max-width: 767px) {
    .cyber-copyright-text, 
    .cyber-payment-text {
        text-align: center;
        margin-bottom: 15px;
    }
    
    .cyber-social {
        justify-content: center;
        margin-bottom: 15px;
    }
    
    .cyber-payments {
        justify-content: center;
    }
}
</style>`;

    document.querySelector("footer").innerHTML = data;

    const script = document.createElement('script');
    script.src = "assets/js/search-handler.js";
    document.body.appendChild(script);
}


function escapeHtml(value) {
    return String(value === null || value === undefined ? "" : value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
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

loadHeader();
loadFooter();
initHeaderDropdowns();
initAccountDropdown();
viewCart();

// Block the side-panel CHECKOUT button when the cart is empty. Without this,
// clicking it navigates to checkout.html which then bounces back to index.html.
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

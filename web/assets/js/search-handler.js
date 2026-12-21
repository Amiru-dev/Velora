
function escapeHtml(value) {
    return String(value === null || value === undefined ? "" : value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
}

// Main search function
function initializeSearch() {
    // Wait for the search modal to be loaded in the DOM
    const observer = new MutationObserver((mutations, obs) => {
        const searchInput = document.getElementById('prod-search');
        const viewAllLink = document.querySelector('.cyber-view-all');

        if (searchInput && viewAllLink) {
            // Search input event listener
            searchInput.addEventListener('keyup', function (e) {
                const searchTerm = e.target.value.trim();
                if (searchTerm.length >= 2) {
                    fetchSearchResults(searchTerm, 2);
                } else {
                    clearSearchResults();
                }
            });

            // View All click handler
            viewAllLink.addEventListener('click', function (e) {
                e.preventDefault();
                const searchTerm = document.getElementById('prod-search').value.trim();
                if (searchTerm) {
                    fetchSearchResults(searchTerm);
                }
            });

            // Stop observing once we've found the elements
            obs.disconnect();
        }
    });

    // Start observing the document body for changes
    observer.observe(document.body, {
        childList: true,
        subtree: true
    });
}

function clearSearchResults() {
    const resultsContainer = document.querySelector('.psearch-results');
    const resultTitle = document.querySelector('.cyber-result-title');
    const viewAllLink = document.querySelector('.cyber-view-all');

    if (resultsContainer && resultTitle && viewAllLink) {
        // Add the CSS
        const style = document.createElement('style');
        style.textContent = `
            .cyber-no-results {
                text-align: center;
                padding: 40px;
                background: rgba(20, 15, 45, 0.8);
                border: 1px solid #ff00f7;
                border-radius: 4px;
            }
            .cyber-no-results-icon {
                font-size: 3rem;
                color: #ff00f7;
                margin-bottom: 20px;
            }
            .cyber-no-results-text {
                color: #00f7ff;
                text-transform: uppercase;
                letter-spacing: 2px;
            }
            .cyber-no-results-hint {
                color: rgba(255,255,255,0.7);
                font-size: 0.9rem;
                margin-top: 10px;
            }
        `;
        document.head.appendChild(style);

        // Fewer than 2 characters: stay idle while the user is still typing
        // instead of showing a premature "no results" message.
        resultsContainer.innerHTML = 'What are you looking for?';

        resultTitle.innerHTML = '<i class="fas fa-bolt text-warning"></i> 0 RESULTS FOUND';
        viewAllLink.style.display = 'none';
    }
}

// Fetch search results from server
function fetchSearchResults(searchTerm, limit = null) {
    let url = `Search?term=${encodeURIComponent(searchTerm)}`;
    if (limit) {
        url += `&limit=${limit}`;
    }

    fetch(url)
            .then(response => response.json())
            .then(products => {
                updateSearchResults(products, searchTerm, limit);
            })
            .catch(error => {
                console.error('Search error:', error);
            });
}

// Update the UI with search results
function updateSearchResults(products, searchTerm, limit) {
    const resultsContainer = document.querySelector('.psearch-results');
    const resultTitle = document.querySelector('.cyber-result-title');
    const viewAllLink = document.querySelector('.cyber-view-all');

    if (!resultsContainer || !resultTitle || !viewAllLink)
        return;

    // Update result count
    const resultCount = products.length;
    resultTitle.innerHTML = `<i class="fas fa-bolt text-warning"></i> ${resultCount} ${resultCount === 1 ? 'RESULT' : 'RESULTS'} FOUND`;

    // Clear previous results
    resultsContainer.innerHTML = '';

    if (resultCount === 0) {
        resultsContainer.innerHTML = `
            <div class="cyber-no-results">
                <i class="fas fa-exclamation-triangle"></i>
                NO RESULTS FOUND FOR "${escapeHtml(searchTerm.toUpperCase())}"
            </div>
        `;
        viewAllLink.style.display = 'none';
        return;
    }

    // Show "View All" only if there are more results than we're showing
    if (limit && resultCount >= limit) {
        viewAllLink.style.display = 'block';
        viewAllLink.href = `search-results.html?term=${encodeURIComponent(searchTerm)}`;
    } else {
        viewAllLink.style.display = 'none';
    }

    // Add each product to results
    products.forEach(product => {
        const productHtml = `
            <div class="axil-product-list cyber-product-result">
                <div class="thumbnail">
                    <a href="single-product.html?id=${product.id}">
                        <img src="product-images/${product.id}/image1.png" alt="${escapeHtml(product.title)}" class="cyber-result-img">
                        <div class="cyber-img-overlay"></div>
                    </a>
                </div>
                <div class="product-content cyber-result-content">
                    <h6 class="product-title cyber-result-name">
                        <a href="single-product.html?id=${product.id}" class="cyber-product-link">
                            ${escapeHtml(product.title.toUpperCase())} <i class="fas fa-arrow-right"></i>
                        </a>
                    </h6>
                    <div class="product-price-variant">
                        <span class="price current-price cyber-result-price">Rs. ${product.price.toFixed(2)}</span>
                    </div>
                    <div class="product-cart cyber-product-actions">
                        <a href="#" class="cart-btn cyber-cart-btn" title="Add to Cart" onclick="addToCart(${product.id},1); return false;">
                            <i class="fas fa-shopping-cart"></i>
                        </a>
                        <a href="#" class="cart-btn cyber-cart-btn" title="Add to Wishlist" onclick="addToWishlist(${product.id}); return false;">
                            <i class="fas fa-heart"></i>
                        </a>
                    </div>
                </div>
            </div>
        `;
        resultsContainer.innerHTML += productHtml;
    });
}

// The header search form uses action="#"; without this, clicking the search
// button (or pressing Enter) submits the form and reloads the page. Prevent the
// default and run the instant search instead.
document.addEventListener('submit', function (e) {
    var form = e.target;
    if (!form || !form.querySelector) return;
    var input = form.querySelector('.cyber-search-input, #prod-search');
    if (!input) return; // not the header search form
    e.preventDefault();
    var term = (input.value || '').trim();
    if (term.length >= 2) {
        fetchSearchResults(term);
    }
});

// Initialize when DOM is ready
document.addEventListener('DOMContentLoaded', initializeSearch);
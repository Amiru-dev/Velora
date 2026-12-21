// Keep the hidden template <li> of each filter: loadOptions() clears the list,
// which would otherwise remove the template and break a second loadData() (Reset All).
const filterTemplates = {};
["brand", "condition", "color", "storage"].forEach(prefix => {
    const template = document.getElementById(prefix + "-li");
    if (template) {
        filterTemplates[prefix] = template;
    }
});

// Every search/filter request gets a sequence number; older responses are ignored
// so fast clicks cannot be overwritten by a slower earlier request.
let searchRequestId = 0;

async function loadData() {
    const requestId = ++searchRequestId;
    const popup = new Notification();
    const response = await fetch("LoadData");
    if (requestId !== searchRequestId) {
        return;
    }
    if (response.ok) {
        const json = await response.json();
        if (requestId !== searchRequestId) {
            return;
        }
        if (json.status) {
            loadOptions("brand", json.brandList, "name");
            loadOptions("condition", json.qualityList, "value");
            loadOptions("color", json.colorList, "value");
            loadOptions("storage", json.storageList, "value");

            // Arriving from a brand tile (index.html): preselect that brand.
            const brandParam = new URLSearchParams(window.location.search).get("brand");
            let brandApplied = false;
            if (brandParam) {
                const wantedBrand = brandParam.trim().toLowerCase();
                document.querySelectorAll("#brand-options li").forEach(li => {
                    const link = li.querySelector("a");
                    if (link && link.textContent.trim().toLowerCase() === wantedBrand) {
                        li.classList.add("chosen");
                        brandApplied = true;
                    }
                });
                // Strip the param so "Reset All" does not re-apply the filter.
                history.replaceState({}, "", window.location.pathname);
            }

            if (brandApplied) {
                current_page = 0;
                searchProduct(0);
            } else {
                updateProductView(json);
            }
        } else {
            popup.error({
                message: "Somthing went wrong"
            });
        }
    } else {
        popup.error({
            message: "Somthing went wrong"
        });
    }
}

function loadOptions(prefix, dataList, property) {
    let options = document.getElementById(prefix + "-options");
    let li = filterTemplates[prefix] || document.getElementById(prefix + "-li");
    if (!li) {
        return;
    }
    options.innerHTML = "";

    dataList.forEach(item => {
        let li_clone = li.cloneNode(true);
        if (prefix == "color") {
            // Let CSS control the swatch ring; template's inline border color was overriding .chosen.
            li_clone.removeAttribute("style");
            li_clone.querySelector("#" + prefix + "-a").style.backgroundColor = item[property];
        } else {
            li_clone.querySelector("#" + prefix + "-a").textContent = item[property];
        }
        // Cloned template IDs must not repeat — otherwise ID rules apply to every option
        // (e.g. #color-li's !important border made every swatch look selected).
        li_clone.removeAttribute("id");
        li_clone.querySelectorAll("[id]").forEach(el => el.removeAttribute("id"));
        options.appendChild(li_clone);
    });

    const all_li = document.querySelectorAll("#" + prefix + "-options li");
    all_li.forEach(list => {
        list.addEventListener("click", function () {
            all_li.forEach(y => {
                y.classList.remove("chosen"); // <li class=".."><a>...</a></l>
            });
            this.classList.add("chosen");// <li class="choosen .."><a>...</a></l>
            applyFilters();
        });
    });
}

// Filters apply immediately — there is no Apply button.
function applyFilters() {
    current_page = 0;
    searchProduct(0);
}

// Restore the sidebar and product grid to their defaults.
function resetFilters() {
    const sortSelect = document.getElementById("st-sort");
    if (sortSelect) {
        sortSelect.selectedIndex = 0;
    }

    const slider = $("#slider-range");
    if (slider.hasClass("ui-slider")) {
        slider.slider("values", 0, 0);
        slider.slider("values", 1, 1000000);
        $("#amount-min").text("Rs. 0").attr("title", "Rs. 0");
        $("#amount-max").text("Rs. 1M").attr("title", "Rs. 1,000,000");
    }

    current_page = 0;
    loadData();
}

// Sort changes apply immediately too.
const sortSelect = document.getElementById("st-sort");
if (sortSelect) {
    sortSelect.addEventListener("change", applyFilters);
}

// Price range applies when the user releases a slider handle.
$(function () {
    const slider = $("#slider-range");
    if (slider.length && slider.hasClass("ui-slider")) {
        slider.on("slidestop", applyFilters);
    }
});


async function searchProduct(firstResult) {
    const requestId = ++searchRequestId;
    const popup = new Notification();
    const brand_name = document.getElementById("brand-options")
            .querySelector(".chosen")?.querySelector("a").innerHTML; // ? - optional chanining > access if exists

    const condition_name = document.getElementById("condition-options")
            .querySelector(".chosen")?.querySelector("a").innerHTML;

    const color_name = document.getElementById("color-options")
            .querySelector(".chosen")?.querySelector("a").style.backgroundColor;

    const storage_value = document.getElementById("storage-options")
            .querySelector(".chosen")?.querySelector("a").innerHTML;

    const price_range_start = $("#slider-range").slider("values", 0); //left
    const price_range_end = $("#slider-range").slider("values", 1);//right

    const sort_value = document.getElementById("st-sort").value;

    const data = {
        firstResult: firstResult,
        brandName: brand_name,
        conditionName: condition_name,
        colorName: color_name,
        storageValue: storage_value,
        priceStart: price_range_start,
        priceEnd: price_range_end,
        sortValue: sort_value
    };

    const dataJSON = JSON.stringify(data);

    const response = await fetch("SearchProducts",
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: dataJSON
            });

    if (requestId !== searchRequestId) {
        return; // a newer filter/search request superseded this one
    }

    if (response.ok) {
        const json = await response.json();
        if (requestId !== searchRequestId) {
            return;
        }
        if (json.status) {
            console.log(json);
            updateProductView(json);

        } else {
            popup.error({
                message: "Somthing went wrong. Please try again later"
            });
        }
    } else {
        popup.error({
            message: "Somthing went wrong. Please try again later"
        });
    }
}

const st_product = document.getElementById("st-product"); // product card parent node
let st_pagination_button = document.getElementById("st-pagination-button");
let current_page = 0;

function updateProductView(json) {
    const product_container = document.getElementById("st-product-container");
    product_container.innerHTML = "";

    // Show no results message if product list is empty
    if (json.productList.length === 0) {
        showNoResults();
        document.getElementById("all-item-count").innerHTML = "0";
        document.getElementById("st-pagination-container").innerHTML = "";
        return; // Exit the function early
    } else {
        hideNoResults(); // Make sure it's hidden if there are results
    }

    json.productList.forEach(product => {
        let st_product_clone = st_product.cloneNode(true);// enable child nodes cloning / allow child nodes
        st_product_clone.querySelector("#st-product-a-1").href = "single-product.html?id=" + product.id;
        st_product_clone.querySelector("#st-product-img-1").src = "product-images//" + product.id + "//image1.png";
        st_product_clone.querySelector("#st-product-add-to-cart").addEventListener(
                "click", (e) => {
            addToCart(product.id, 1);
            e.preventDefault();
        });
        // Wire up wishlist button for this product
        const wishlistBtn = st_product_clone.querySelector(".wishlist a");
        if (wishlistBtn) {
            wishlistBtn.onclick = (e) => {
                e.preventDefault();
                addToWishlist(product.id);
            };
        }
        st_product_clone.querySelector("#st-product-a-2").href = "single-product.html?id=" + product.id;
        st_product_clone.querySelector("#st-product-title-1").textContent = product.title;
        st_product_clone.querySelector("#st-product-price-1").textContent = new Intl.NumberFormat(
                "en-US",
                {minimumFractionDigits: 2})
                .format(product.price);
        ;
        //append child
        product_container.appendChild(st_product_clone);
    });

    let st_pagination_container = document.getElementById("st-pagination-container");
    st_pagination_container.innerHTML = "";
    let all_product_count = json.allProductCount;
    document.getElementById("all-item-count").innerHTML = all_product_count;
    let product_per_page = 6;
    let pages = Math.ceil(all_product_count / product_per_page); // round upper integer 

    //previous-button
    if (current_page !== 0) {
        let st_pagination_button_prev_clone = st_pagination_button.cloneNode(true);
        st_pagination_button_prev_clone.innerHTML = "Prev";
        st_pagination_button_prev_clone.addEventListener(
                "click", (e) => {
            current_page--;
            searchProduct(current_page * product_per_page);
            e.preventDefault();
        });
        st_pagination_container.appendChild(st_pagination_button_prev_clone);
    }


    // pagination-buttons
    for (let i = 0; i < pages; i++) {
        let st_pagination_button_clone = st_pagination_button.cloneNode(true);
        st_pagination_button_clone.innerHTML = i + 1;
        st_pagination_button_clone.addEventListener(
                "click", (e) => {
            current_page = i;
            searchProduct(i * product_per_page);
            e.preventDefault();
        });

        if (i === Number(current_page)) {
            st_pagination_button_clone.className = "axil-btn btn btn-primary btn-lg fw-bold ml--10";
        } else {
            st_pagination_button_clone.className = "axil-btn btn btn-outline-secondary btn-lg ml--10";
        }
        st_pagination_container.appendChild(st_pagination_button_clone);
    }

    // next-button
    if (current_page !== (pages - 1)) {
        let st_pagination_button_next_clone = st_pagination_button.cloneNode(true);
        st_pagination_button_next_clone.innerHTML = "Next";
        st_pagination_button_next_clone.addEventListener(
                "click", (e) => {
            current_page++;
            searchProduct(current_page * product_per_page);
            e.preventDefault();
        });
        st_pagination_container.appendChild(st_pagination_button_next_clone);
    }
}

async function addToCart(productId, qty) {
    const popup = new Notification();// link notification js in single-product.html
    const response = await fetch("AddToCart?prId=" + productId + "&qty=" + qty, {method: "POST"});
    if (response.ok) {
        const json = await response.json(); // await response.text();
        if (json.status) {
            popup.success({
                message: json.message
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
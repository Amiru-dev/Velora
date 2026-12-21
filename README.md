# Velora

Velora is a Java web e-commerce application for a laptop and mobile store. It includes a customer storefront, cart and PayHere checkout, customer accounts, and an admin panel for managing products, orders, and reports.

![Velora storefront home page](docs/screenshots/home.jpg)

## Screenshots

| Storefront | Product Details |
|:---:|:---:|
| [![Storefront home page](docs/screenshots/home.jpg)](docs/screenshots/home.jpg) | [![Product details page](docs/screenshots/product-details.jpg)](docs/screenshots/product-details.jpg) |
| **Search Results** | **Shopping Cart** |
| [![Search results page](docs/screenshots/search.jpg)](docs/screenshots/search.jpg) | [![Shopping cart page](docs/screenshots/cart.jpg)](docs/screenshots/cart.jpg) |
| **Admin Dashboard** | **404 Page** |
| [![Admin dashboard](docs/screenshots/admin-dashboard.jpg)](docs/screenshots/admin-dashboard.jpg) | [![Animated 404 page](docs/screenshots/404.jpg)](docs/screenshots/404.jpg) |

## Features

### Storefront
- Hero slider, brand categories, and new arrivals on the home page
- Live product search with a dedicated search results page
- Product details with image gallery, color/storage selection, stock count, wishlist, and add to cart
- Help, FAQ, about, contact, and policy pages
- Animated 404 page for unknown URLs

### Cart and Checkout
- Cart with quantity controls and live order summary
- PayHere payment integration (sandbox and live modes)
- Order history and downloadable PDF invoice
- Contact form

### Customer Accounts
- Registration with email verification, sign in, sign out, and forgot password reset by email
- Account details and password change
- Saved addresses and purchase history
- Database-backed wishlist

### Admin Panel
- Dashboard with live totals and sales/brand charts
- Pending product review (approve/reject)
- Product listing with admin-only product creation
- Orders, user report, product report, and order report
- Separate admin sign-in at `admin-sign-in.html`

## Tech stack

- Java 8, Servlet 3.0, GlassFish 5.1
- Hibernate 4.3.1.Final (c3p0 connection pool, Ehcache)
- MySQL 8 with Connector/J 8.4
- Gson 2.11, iText 5.5.13 (PDF invoices and reports)
- Static HTML/CSS/JS front end
- Ant / NetBeans project

## Required environment variables

Settings are resolved from environment variables first, then JVM system properties (`-DKEY=value`), then a `.env` file (checked in the working directory, one directory up, and `~/.velora/.env`; override the path with `-Dvelora.env.file=...` or `VELORA_ENV_FILE`). Copy `.env.example` to `.env` and fill in your values. `.env` is gitignored and must not be committed.

| Variable | Purpose |
|----------|---------|
| `VELORA_DB_URL` | JDBC URL for MySQL (defaults to `jdbc:mysql://localhost:3306/velora?useSSL=false&allowPublicKeyRetrieval=true`) |
| `VELORA_DB_USER` | Database username |
| `VELORA_DB_PASSWORD` | Database password |
| `VELORA_PAYHERE_MERCHANT_ID` | PayHere merchant ID |
| `VELORA_PAYHERE_SECRET` | PayHere merchant secret |
| `VELORA_PAYHERE_SANDBOX` | `true` for sandbox, `false` for live |
| `VELORA_BASE_URL` | Public base URL of the app (defaults to `http://localhost:8080/Velora`) |
| `VELORA_MAIL_USER` | Gmail SMTP username |
| `VELORA_MAIL_PASSWORD` | Gmail SMTP app password |
| `VELORA_ADMIN_EMAIL` | Admin sign-in email (defaults to `admin@velora.local`) |
| `VELORA_ADMIN_PASSWORD` | Admin password; if unset, a password is generated and saved to `~/.velora/admin-password.txt` |
| `VELORA_SUPPORT_EMAIL` | Recipient address for contact form messages |

## Database setup

`velora.sql` contains the full schema, catalog data, and sanitized demo data. It has no real customer information. Import it with:

```bash
mysql -u root -p < velora.sql
```

The dump creates the `velora` database with 17 tables, 18 demo products, and 6 demo users. All demo passwords are stored as PBKDF2 hashes.

| Demo accounts | Password |
|---------------|----------|
| `demo1@velora.local` – `demo16@velora.local` | `Demo1234!` |

## Build and run

### NetBeans + GlassFish

1. Open the project in NetBeans.
2. Add GlassFish 5.1 as the target server.
3. Run the project. The context root is `/Velora` (see `web/WEB-INF/glassfish-web.xml`), so the storefront is served at `http://localhost:8080/Velora`.

### Command line

```bash
ant clean dist
```

This builds `dist/Velora.war`, which can be deployed to GlassFish.

### Admin panel

After the app is running, open `http://localhost:8080/Velora/admin-sign-in.html` and sign in with `VELORA_ADMIN_EMAIL` / `VELORA_ADMIN_PASSWORD` (or the generated password in `~/.velora/admin-password.txt`).

## Project structure

```
src/java/
  controller/   Servlets for storefront, cart, checkout, account, and admin APIs
  hibernate/    Hibernate entities and HibernateUtil
  model/        Configuration, auth, password, mail, PayHere, and filter helpers
web/            Static HTML pages, CSS/JS assets, product images, and WEB-INF
lib/            Application JAR dependencies
velora.sql      Sanitized MySQL schema and demo data
velora.mwb      MySQL Workbench data model
docs/screenshots/  Screenshots used in this README
```

## Known limitations

- Velora is a Java 8 educational project; it is functional but not production-hardened.
- PayHere defaults to sandbox mode (`VELORA_PAYHERE_SANDBOX=true`).
- Verification emails, password reset emails, and the contact form require the `VELORA_MAIL_*` settings; without mail configured, sign-up verification codes and password reset links are written to the server log and contact messages cannot be sent.

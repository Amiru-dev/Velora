package hibernate;

import model.AppConfig;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;

public class HibernateUtil {

    private static final SessionFactory sessionFactory;

    static {
        try {
            Configuration configure = new Configuration();
            configure.configure("hibernate.cfg.xml");

            // Allow credentials to be supplied by the environment without
            // editing hibernate.cfg.xml (and without committing secrets).
            configure.setProperty("hibernate.connection.url", jdbcUrl());
            configure.setProperty("hibernate.connection.username", AppConfig.dbUser());
            configure.setProperty("hibernate.connection.password", AppConfig.dbPassword());
            configure.setProperty("show_sql", "false");

            sessionFactory = configure.buildSessionFactory();
        } catch (Throwable ex) {
            System.err.println("Initial SessionFactory creation failed." + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    /**
     * Builds the JDBC URL used for every pooled connection.
     *
     * The connection is forced to READ COMMITTED. Under MySQL's default
     * REPEATABLE READ isolation a connection keeps the snapshot that was taken
     * when its current transaction started, and Hibernate's built-in connection
     * pool hands connections back without resetting their state. If a
     * transaction is ever left open, that connection would keep serving the
     * same stale rows forever - for example reporting an already emptied cart
     * as still full. READ COMMITTED takes a fresh snapshot for every statement,
     * so a leftover transaction can never serve outdated data.
     */
    private static String jdbcUrl() {
        String url = AppConfig.dbUrl();
        if (url.contains("sessionVariables=") || url.contains("transaction_isolation")) {
            return url;
        }
        return url + (url.contains("?") ? "&" : "?")
                + "sessionVariables=transaction_isolation='READ-COMMITTED'";
    }

    public static void shutdown() {
        getSessionFactory().close();
    }

    /**
     * Ends a Hibernate transaction that is still open.
     *
     * Hibernate's built-in connection pool hands connections back without
     * resetting their state. If a transaction is still active when the session
     * is closed, the connection keeps an open MySQL transaction, which holds
     * locks and freezes that connection's read snapshot - later reads on that
     * connection would then return stale rows. Every servlet that opens a
     * transaction calls this before closing its session.
     */
    public static void endTransaction(Transaction tx) {
        if (tx == null || !tx.isActive()) {
            return;
        }
        try {
            tx.rollback();
        } catch (RuntimeException ignored) {
            // The transaction was already completed or the session was closed.
        }
    }
}

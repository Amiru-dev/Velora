package model;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.security.KeyStore;
import java.util.Properties;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

public class Mail {

    private Mail() {
    }

    /**
     * Sends an HTML mail through Gmail SMTP.
     *
     * Credentials come from VELORA_MAIL_USER / VELORA_MAIL_PASSWORD.  When they
     * are not configured the method returns false and the caller is expected to
     * log the verification code locally.
     */
    public static boolean sendMail(String email, String subject, String htmlContent) {
        return sendMail(email, subject, htmlContent, null);
    }

    public static boolean sendMail(String email, String subject, String htmlContent, String replyTo) {
        if (!AppConfig.isMailConfigured()) {
            return false;
        }

        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth", "true");
            // Implicit TLS (465) rather than STARTTLS (587): JavaMail's STARTTLS
            // upgrade ignores mail.smtp.socketFactory and uses the default
            // SSLSocketFactory, which under GlassFish trusts only its bundled
            // cacerts.jks and cannot validate Gmail's chain. With implicit TLS
            // our JDK-truststore factory is used for the initial connection.
            // TLS 1.2 also avoids Temurin 8's broken TLS 1.3 ClientHello path.
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.starttls.enable", "false");
            props.put("mail.smtp.host", "smtp.gmail.com");
            props.put("mail.smtp.port", "465");
            props.put("mail.smtp.ssl.protocols", "TLSv1.2");
            props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
            props.put("mail.smtp.socketFactory", JdkCacertsSocketFactory.class.getName());
            props.put("mail.smtp.socketFactory.port", "465");
            props.put("mail.smtp.connectiontimeout", "10000");
            props.put("mail.smtp.timeout", "10000");
            props.put("mail.smtp.writetimeout", "10000");

            final String username = AppConfig.mailUser();
            final String password = AppConfig.mailPassword();

            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });

            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(username));
            if (replyTo != null && !replyTo.trim().isEmpty()) {
                message.setReplyTo(InternetAddress.parse(replyTo.trim()));
            }
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(email));
            message.setSubject(subject);
            message.setContent(htmlContent, "text/html; charset=UTF-8");

            Transport.send(message);
            return true;
        } catch (MessagingException e) {
            System.err.println("Failed to send email: " + e.getMessage());
            e.printStackTrace();
            return false;
        } catch (Throwable e) {
            // e.g. NoClassDefFoundError when the server mail jar is built for a
            // newer JDK than the runtime - degrade to "not sent" instead of a 500.
            System.err.println("Failed to send email: " + e);
            return false;
        }
    }

    /**
     * SSLSocketFactory backed by the JDK's own cacerts truststore, used because
     * GlassFish points javax.net.ssl.trustStore at its bundled cacerts.jks,
     * which cannot build a certification path for smtp.gmail.com.
     */
    public static class JdkCacertsSocketFactory extends SSLSocketFactory {

        private static volatile SSLSocketFactory delegate;

        private static SSLSocketFactory delegate() throws IOException {
            SSLSocketFactory local = delegate;
            if (local == null) {
                synchronized (JdkCacertsSocketFactory.class) {
                    local = delegate;
                    if (local == null) {
                        try {
                            String javaHome = System.getProperty("java.home");
                            File cacerts = new File(javaHome, "lib/security/cacerts");
                            if (!cacerts.exists()) {
                                cacerts = new File(javaHome, "jre/lib/security/cacerts");
                            }
                            KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
                            InputStream in = new FileInputStream(cacerts);
                            try {
                                ks.load(in, "changeit".toCharArray());
                            } finally {
                                in.close();
                            }
                            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
                            tmf.init(ks);
                            SSLContext ctx = SSLContext.getInstance("TLSv1.2");
                            ctx.init(null, tmf.getTrustManagers(), null);
                            local = ctx.getSocketFactory();
                            delegate = local;
                        } catch (Exception e) {
                            throw new IOException("Failed to create JDK-truststore SSLSocketFactory", e);
                        }
                    }
                }
            }
            return local;
        }

        @Override
        public String[] getDefaultCipherSuites() {
            try {
                return delegate().getDefaultCipherSuites();
            } catch (IOException e) {
                return new String[0];
            }
        }

        @Override
        public String[] getSupportedCipherSuites() {
            try {
                return delegate().getSupportedCipherSuites();
            } catch (IOException e) {
                return new String[0];
            }
        }

        @Override
        public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
            return delegate().createSocket(s, host, port, autoClose);
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return delegate().createSocket(host, port);
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            return delegate().createSocket(host, port, localHost, localPort);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return delegate().createSocket(host, port);
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localHost, int localPort) throws IOException {
            return delegate().createSocket(address, port, localHost, localPort);
        }
    }
}

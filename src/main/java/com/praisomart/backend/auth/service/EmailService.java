package com.praisomart.backend.auth.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:praisomart.w@gmail.com}")
    private String fromAddress;

    @Value("${app.mail.order-copy:praisomart.w@gmail.com}")
    private String orderCopyAddress;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void sendOtpEmail(String toEmail, String otp, String purpose) {
        String subject = "Praisomart - OTP Verification";
        String html = buildTemplate(otp, purpose);
        sendHtml(toEmail, subject, html);
    }

    /**
     * Sends order details after the order transaction commits. The DTO lines are
     * immutable snapshots so the async mail task never touches lazy JPA entities.
     */
    @Async
    public void sendOrderConfirmation(
            String toEmail,
            String customerName,
            Long orderId,
            String paymentMode,
            String orderStatus,
            BigDecimal totalAmount,
            BigDecimal discountAmount,
            List<OrderEmailLine> items
    ) {
        if (toEmail == null || toEmail.isBlank()) {
            log.warn("Order #{} was saved but no customer email is available.", orderId);
            return;
        }

        try {
            StringBuilder rows = new StringBuilder();
            for (OrderEmailLine item : items) {
                String variant = String.join(" · ",
                        List.of(
                                safe(item.attribute()),
                                safe(item.color())
                        ).stream().filter(value -> !value.isBlank()).toList()
                );
                BigDecimal lineTotal = item.unitPrice().multiply(BigDecimal.valueOf(item.quantity()));
                rows.append("""
                    <tr>
                      <td style="padding:12px;border-bottom:1px solid #e8e8e8">
                        <b>%s</b><br><span style="color:#68736d;font-size:12px">%s</span>
                      </td>
                      <td style="padding:12px;text-align:center;border-bottom:1px solid #e8e8e8">%d</td>
                      <td style="padding:12px;text-align:right;border-bottom:1px solid #e8e8e8">%s</td>
                    </tr>
                    """.formatted(
                        escape(item.productName()),
                        escape(variant.isBlank() ? "Standard" : variant),
                        item.quantity(),
                        formatMoney(lineTotal)
                ));
            }

            String paymentText = "COD".equalsIgnoreCase(paymentMode)
                    ? "Cash on Delivery"
                    : "Online payment";
            String statusText = "PAID".equalsIgnoreCase(orderStatus)
                    ? "Payment received"
                    : "Order placed";

            String html = """
                <!doctype html>
                <html>
                <body style="margin:0;background:#f5f6f4;font-family:Arial,sans-serif;color:#1c2f27">
                  <div style="max-width:640px;margin:24px auto;background:#fff;border:1px solid #e5e8e4;border-radius:16px;overflow:hidden">
                    <div style="background:#174b38;padding:24px;text-align:center;color:#fff">
                      <h1 style="margin:0;font-size:25px">Praiso Mart</h1>
                      <p style="margin:8px 0 0;color:#d6e6dc">Elegance · Tradition</p>
                    </div>
                    <div style="padding:28px">
                      <h2 style="margin-top:0">Your order is confirmed</h2>
                      <p>Hello %s,</p>
                      <p>%s. Thank you for shopping with Praisomart.</p>
                      <div style="background:#f5f7f5;border-radius:10px;padding:14px;margin:20px 0">
                        <b>Order #:</b> %d<br>
                        <b>Payment method:</b> %s<br>
                        <b>Payment status:</b> %s
                      </div>
                      <h3>Order details</h3>
                      <table style="border-collapse:collapse;width:100%%">
                        <thead><tr style="background:#f5f7f5;text-align:left">
                          <th style="padding:12px">Product / Variant</th>
                          <th style="padding:12px;text-align:center">Qty</th>
                          <th style="padding:12px;text-align:right">Amount</th>
                        </tr></thead>
                        <tbody>%s</tbody>
                      </table>
                      <div style="margin-top:18px;text-align:right">
                        <p>Discount: <b>%s</b></p>
                        <p style="font-size:20px">Total paid / payable: <b>%s</b></p>
                      </div>
                      <p style="margin-top:28px;color:#65736b;font-size:13px">
                        You can view your order status from My Account → Order History.
                      </p>
                    </div>
                    <div style="background:#f5f7f5;padding:16px;text-align:center;color:#718078;font-size:12px">
                      Praisomart · Customer Support · praisomart.w@gmail.com
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(
                    escape(customerName == null || customerName.isBlank() ? "Customer" : customerName),
                    escape(statusText),
                    orderId,
                    escape(paymentText),
                    escape(orderStatus),
                    rows,
                    formatMoney(discountAmount == null ? BigDecimal.ZERO : discountAmount),
                    formatMoney(totalAmount)
                );

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress, "Praiso Mart");
            helper.setTo(toEmail);
            if (orderCopyAddress != null
                    && !orderCopyAddress.isBlank()
                    && !orderCopyAddress.equalsIgnoreCase(toEmail)) {
                helper.setBcc(orderCopyAddress);
            }
            helper.setSubject("Praisomart order confirmed - #" + orderId);
            helper.setText("Your Praisomart order #" + orderId + " has been placed.", html);
            mailSender.send(message);
            log.info("Order confirmation email queued/sent for order #{} to {}", orderId, toEmail);
        } catch (Exception ex) {
            // A mail provider outage must never undo a confirmed order.
            log.error("Order #{} was saved, but its confirmation email could not be sent: {}", orderId, ex.getMessage(), ex);
        }
    }

    private String buildTemplate(String otp, String purpose) {
        return """
            <html>
            <body style="font-family:Arial;background:#f4f4f4;padding:20px;">
                <div style="max-width:500px;margin:auto;background:#fff;padding:20px;border-radius:10px;">
                    <h2 style="color:#174b38;text-align:center;">Praisomart</h2>
                    <p>Hello 👋</p>
                    <p>You requested OTP for: <b>%s</b></p>
                    <div style="text-align:center;margin:20px 0;">
                        <h1 style="letter-spacing:5px;">%s</h1>
                    </div>
                    <p><b>Valid for 5 minutes</b></p>
                    <p style="color:red;"><b>Do not share this OTP</b></p>
                    <hr/>
                    <p style="font-size:12px;color:gray;">Automated message from Praisomart</p>
                </div>
            </body>
            </html>
            """.formatted(escape(purpose), escape(otp));
    }

    private void sendHtml(String to, String subject, String body) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress, "Praiso Mart");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Email sending failed for {}: {}", to, e.getMessage(), e);
            throw new RuntimeException("Email sending failed");
        }
    }

    private String formatMoney(BigDecimal amount) {
        return NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(amount);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String escape(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public record OrderEmailLine(
            String productName,
            Integer quantity,
            String attribute,
            String color,
            BigDecimal unitPrice
    ) {}
}

package com.univida.localizador.services;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.widget.Toast;

import java.util.Properties;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EmailService {

    private static final String PREFS_NAME = "EmailPrefs";
    private static final String KEY_EMAIL = "sender_email";
    private static final String KEY_PASSWORD = "sender_password";

    public static void sendEmail(Context context, String recipientEmail, String subject, String messageBody) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String senderEmail = prefs.getString(KEY_EMAIL, "");
        String senderPassword = prefs.getString(KEY_PASSWORD, "");

        if (senderEmail.isEmpty() || senderPassword.isEmpty()) {
            Toast.makeText(context, "Configure el correo del remitente primero", Toast.LENGTH_LONG).show();
            return;
        }

        new SendEmailTask(context, senderEmail, senderPassword, recipientEmail, subject, messageBody).execute();
    }

    private static class SendEmailTask extends AsyncTask<Void, Void, Boolean> {
        private Context context;
        private String senderEmail;
        private String senderPassword;
        private String recipientEmail;
        private String subject;
        private String messageBody;

        public SendEmailTask(Context context, String senderEmail, String senderPassword,
                String recipientEmail, String subject, String messageBody) {
            this.context = context;
            this.senderEmail = senderEmail;
            this.senderPassword = senderPassword;
            this.recipientEmail = recipientEmail;
            this.subject = subject;
            this.messageBody = messageBody;
        }

        @Override
        protected Boolean doInBackground(Void... params) {
            try {
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(senderEmail, senderPassword);
                    }
                });

                Message message = new MimeMessage(session);
                message.setFrom(new InternetAddress(senderEmail));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
                message.setSubject(subject);
                message.setText(messageBody);

                Transport.send(message);
                return true;
            } catch (MessagingException e) {
                e.printStackTrace();
                return false;
            }
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                Toast.makeText(context, "Correo enviado exitosamente a " + recipientEmail, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(context, "Error al enviar correo. Verifique la configuración.", Toast.LENGTH_LONG)
                        .show();
            }
        }
    }
}

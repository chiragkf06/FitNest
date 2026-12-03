package com.example.fitnest.network

import com.example.fitnest.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.Properties
import javax.mail.AuthenticationFailedException
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.MessagingException
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

enum class OtpVerificationStatus {
    VALID,
    INVALID,
    EXPIRED
}

/**
 * Sends 6-digit verification OTP emails using JavaMail SMTP (smtp.gmail.com)
 * for the Forgot Password flow.
 */
object SmtpOtpMailer {

    const val OTP_VALIDITY_MS: Long = 10 * 60 * 1000L // 10 minutes
    private val secureRandom = SecureRandom()

    fun generateOtp(): String {
        val code = 100000 + secureRandom.nextInt(900000)
        return code.toString()
    }

    fun verifyOtp(
        enteredOtp: String,
        expectedOtp: String,
        expiresAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): OtpVerificationStatus {
        if (nowMillis > expiresAtMillis) return OtpVerificationStatus.EXPIRED
        return if (enteredOtp.trim() == expectedOtp.trim() && expectedOtp.isNotBlank()) {
            OtpVerificationStatus.VALID
        } else {
            OtpVerificationStatus.INVALID
        }
    }

    suspend fun sendPasswordResetOtp(
        recipientEmail: String,
        otpCode: String,
        senderEmail: String = BuildConfig.SMTP_EMAIL,
        appPassword: String = BuildConfig.SMTP_APP_PASSWORD
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanSender = senderEmail.trim()
        val cleanPassword = appPassword.replace(" ", "").trim()
        val cleanRecipient = recipientEmail.trim()

        if (cleanSender.isEmpty() || cleanPassword.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("SMTP email credentials are not configured in local.properties.")
            )
        }

        // Try STARTTLS (port 587) first, then SSL (port 465) if port 587 cannot connect
        val startTlsAttempt = sendViaPort(
            senderEmail = cleanSender,
            appPassword = cleanPassword,
            recipientEmail = cleanRecipient,
            otpCode = otpCode,
            useSsl = false
        )
        if (startTlsAttempt.isSuccess) return@withContext startTlsAttempt

        val err = startTlsAttempt.exceptionOrNull()
        if (err is AuthenticationFailedException) {
            return@withContext Result.failure(
                IllegalStateException("Gmail SMTP authentication failed. Check SMTP_EMAIL and SMTP_APP_PASSWORD.")
            )
        }

        sendViaPort(
            senderEmail = cleanSender,
            appPassword = cleanPassword,
            recipientEmail = cleanRecipient,
            otpCode = otpCode,
            useSsl = true
        )
    }

    private fun sendViaPort(
        senderEmail: String,
        appPassword: String,
        recipientEmail: String,
        otpCode: String,
        useSsl: Boolean
    ): Result<Unit> {
        return try {
            val props = Properties().apply {
                put("mail.smtp.auth", "true")
                put("mail.smtp.host", "smtp.gmail.com")
                put("mail.smtp.connectiontimeout", "15000")
                put("mail.smtp.timeout", "15000")
                put("mail.smtp.writetimeout", "15000")
                put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3")
                if (useSsl) {
                    put("mail.smtp.port", "465")
                    put("mail.smtp.socketFactory.port", "465")
                    put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory")
                    put("mail.smtp.socketFactory.fallback", "false")
                } else {
                    put("mail.smtp.port", "587")
                    put("mail.smtp.starttls.enable", "true")
                    put("mail.smtp.starttls.required", "true")
                }
            }

            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(senderEmail, appPassword)
                }
            })

            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(senderEmail, "FitNest"))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail, false))
                subject = "FitNest Password Reset Verification Code"
                setContent(buildOtpEmailHtml(otpCode), "text/html; charset=UTF-8")
            }

            Transport.send(message)
            Result.success(Unit)
        } catch (e: AuthenticationFailedException) {
            Result.failure(e)
        } catch (e: MessagingException) {
            Result.failure(
                IllegalStateException(
                    "Unable to send OTP email. Check your internet connection and try again.",
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Failed to send OTP email.", e)
            )
        }
    }

    private fun buildOtpEmailHtml(otpCode: String): String {
        return """
            <div style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 24px; background-color: #F8FAF8; border-radius: 16px;">
              <div style="background-color: #FFFFFF; padding: 28px; border-radius: 14px; border: 1px solid #E2E8F0;">
                <h2 style="color: #0E633C; margin: 0 0 12px 0; font-size: 22px;">FitNest Password Reset</h2>
                <p style="color: #334155; font-size: 15px; line-height: 1.5; margin: 0 0 20px 0;">
                  Use the verification OTP below to verify your email and reset your FitNest password:
                </p>
                <div style="background-color: #EAF6EE; border: 1px solid #86EFAC; border-radius: 12px; padding: 18px; text-align: center; margin-bottom: 20px;">
                  <span style="font-size: 32px; font-weight: 700; letter-spacing: 8px; color: #0E633C;">$otpCode</span>
                </div>
                <p style="color: #64748B; font-size: 13px; line-height: 1.5; margin: 0;">
                  This code expires in <strong>10 minutes</strong>. If you did not request a password reset, you can safely ignore this email.
                </p>
              </div>
            </div>
        """.trimIndent()
    }
}

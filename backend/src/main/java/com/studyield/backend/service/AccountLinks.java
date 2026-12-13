package com.studyield.backend.service;

import com.studyield.backend.entity.User;
import com.studyield.backend.repository.UserRepository;
import jakarta.persistence.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Transactional
public class AccountLinks {
    @PersistenceContext private EntityManager em;
    @Value("${app.url:http://localhost:5189}") private String base;
    @Value("${app.from:}") private String from;
    private final ObjectProvider<JavaMailSender> sender;
    private final UserRepository users;
    private final PasswordEncoder passwords;

    public AccountLinks(ObjectProvider<JavaMailSender> sender,UserRepository users,PasswordEncoder passwords) {
        this.sender=sender;
        this.users=users;
        this.passwords=passwords;
    }

    private String hash(String token) {
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch(java.security.NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
    }

    public void send(String email, boolean reset) {
        var mail = sender.getIfAvailable();
        if (mail == null || from.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Email delivery has not been configured");
        var user = users.findByEmail(email).orElse(null);
        if (user == null || (!reset && user.isEmailVerified())) return;
        em.lock(user, LockModeType.PESSIMISTIC_WRITE);
        var now = LocalDateTime.now();
        var last = reset ? user.resetExpires : user.verifyExpires;
        if (last != null && last.isAfter(now.plusMinutes(29))) return;
        String token = UUID.randomUUID().toString()+UUID.randomUUID();
        if (reset) {
            user.resetHash = hash(token);
            user.resetExpires = now.plusMinutes(30);
        } else {
            user.verifyHash = hash(token);
            user.verifyExpires = now.plusMinutes(30);
        }
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject(reset ? "Reset your Study Assistant password" : "Verify your Study Assistant email");
        message.setText("Open this link within 30 minutes. If you did not request it, ignore this email.\n\n"
                + base + (reset ? "/reset-password" : "/verify-email") + "?token=" + token);
        mail.send(message);
    }

    public void redeem(String token, boolean reset, String password) {
        if (token == null || token.length()!=72) throw new IllegalArgumentException("Invalid link");
        String field = reset ? "reset" : "verify";
        var user = em.createQuery("from User where "+field+"Hash=:hash and "+field+"Expires>:now",User.class)
                .setParameter("hash",hash(token)).setParameter("now",LocalDateTime.now())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultStream().findFirst()
                .orElseThrow(()->new IllegalArgumentException("Invalid or expired link"));
        if (reset) {
            if (password == null || password.length()<8 || password.length()>72) throw new IllegalArgumentException("Use 8 to 72 characters");
            user.setPassword(passwords.encode(password));
            user.tokenVersion = UUID.randomUUID().toString();
            user.resetHash = null;
        }
        user.verifyHash = null;
        user.setEmailVerified(true);
    }

    public void delete(UUID id) {
        for (String child : new String[]{"ChatMessage where conversation.user.id","ExamBookmark where user.id",
                "ExamQuestion where examClone.user.id","QuizQuestion where quiz.user.id","Flashcard where studySet.user.id"}) {
            em.createQuery("delete from "+child+"=:id").setParameter("id",id).executeUpdate();
        }
        for (String table : new String[]{"CardReview","QuizAttempt","ExamAttempt","ProblemBookmark","BlogComment",
                "BlogRating","UserExamBadge","Subscription","Notification","Note","DocumentEntity","Quiz","TeachBackSession",
                "ChatConversation","ProblemSolvingSession","ResearchSession","LearningPath","ExamClone","StudySet"}) {
            em.createQuery("delete from "+table+" where user.id=:id").setParameter("id",id).executeUpdate();
        }
        users.deleteById(id);
    }
}

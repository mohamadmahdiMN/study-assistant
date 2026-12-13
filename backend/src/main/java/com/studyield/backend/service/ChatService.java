package com.studyield.backend.service;

import com.studyield.backend.security.ResourceAccess;

import com.studyield.backend.entity.ChatConversation;
import com.studyield.backend.entity.ChatMessage;
import com.studyield.backend.entity.User;
import com.studyield.backend.repository.ChatConversationRepository;
import com.studyield.backend.repository.ChatMessageRepository;
import com.studyield.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final OpenRouterAiService openRouterAiService;

    public ChatService(ChatConversationRepository conversationRepository, ChatMessageRepository messageRepository, UserRepository userRepository, OpenRouterAiService openRouterAiService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.openRouterAiService = openRouterAiService;
    }

    @Transactional(readOnly = true)
    public List<ChatConversation> listConversations(@NonNull UUID userId) {
        return conversationRepository.findByUser_IdOrderByUpdatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public ChatConversation getConversation(@NonNull UUID id) {
        ChatConversation resource = conversationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found with ID: " + id));
        ResourceAccess.requireOwner(resource.getUser().getId());
        return resource;
    }

    @Transactional
    public ChatConversation createConversation(@NonNull UUID userId, String title, List<String> knowledgeBaseIds) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));
        ChatConversation conversation = ChatConversation.builder()
                .user(user)
                .title(title)
                .knowledgeBaseIds(knowledgeBaseIds)
                .build();
        return Objects.requireNonNull(conversationRepository.save(conversation));
    }

    @Transactional
    public ChatConversation updateConversation(@NonNull UUID id, String title) {
        ChatConversation conversation = getConversation(id);
        if (title != null && !title.isBlank()) {
            conversation.setTitle(title);
        }
        return Objects.requireNonNull(conversationRepository.save(conversation));
    }

    @Transactional
    public void deleteConversation(@NonNull UUID id) {
        getConversation(id);
        if (!conversationRepository.existsById(id)) {
            throw new IllegalArgumentException("Conversation not found with ID: " + id);
        }
        messageRepository.deleteByConversation_Id(id);
        conversationRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> getMessages(@NonNull UUID conversationId) {
        getConversation(conversationId);
        return messageRepository.findByConversation_IdOrderByCreatedAtAsc(conversationId);
    }

    @Transactional
    public ChatMessage saveUserMessage(@NonNull UUID conversationId, @NonNull String content) {
        ChatConversation conversation = getConversation(conversationId);
        ChatMessage message = ChatMessage.builder()
                .conversation(conversation)
                .role("user")
                .content(content)
                .build();
        ChatMessage saved = Objects.requireNonNull(messageRepository.save(message));
        maybeTitleConversation(conversation, content);
        return saved;
    }

    @Transactional
    public ChatMessage send(@NonNull UUID conversationId, @NonNull String content) {
        saveUserMessage(conversationId, content);
        return generateReply(conversationId);
    }

    /** Generates (and persists) the assistant reply for the latest user message. */
    @Transactional
    public ChatMessage generateReply(@NonNull UUID conversationId) {
        ChatConversation conversation = getConversation(conversationId);
        List<ChatMessage> history = messageRepository.findByConversation_IdOrderByCreatedAtAsc(conversationId);

        StringBuilder context = new StringBuilder();
        int start = Math.max(0, history.size() - 12);
        for (int i = start; i < history.size(); i++) {
            ChatMessage m = history.get(i);
            context.append(m.getRole().equals("assistant") ? "Assistant: " : "Student: ")
                    .append(OpenRouterAiService.truncate(m.getContent(), 1500)).append("\n");
        }

        String reply = openRouterAiService.chat(
                "You are Learnyx's friendly AI study buddy. Answer clearly with Markdown formatting. "
                        + "Keep answers focused and study-oriented; use short sections and examples where helpful. "
                        + "STYLE RULES: Reply in the SAME language as the student. Be concise and friendly with short "
                        + "sentences and bullet lists. NEVER use Markdown tables. No filler headings like 'Detailed "
                        + "Explanation'. Code examples go in one fenced block.",
                "Conversation so far:\n" + context
                        + "\nRespond to the last student message above.",
                0.7, 2000);
        if (reply == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "AI is unavailable");
        }

        ChatMessage assistant = ChatMessage.builder()
                .conversation(conversation)
                .role("assistant")
                .content(reply)
                .build();
        ChatMessage saved = Objects.requireNonNull(messageRepository.save(assistant));
        conversationRepository.save(conversation);
        return saved;
    }

    private void maybeTitleConversation(ChatConversation conversation, String firstContent) {
        try {
            String title = conversation.getTitle();
            if ((title == null || title.isBlank() || title.equals("New conversation") || title.equals("New Conversation"))
                    && firstContent != null && !firstContent.isBlank()) {
                String t = firstContent.trim().replaceAll("\\s+", " ");
                conversation.setTitle(t.length() > 48 ? t.substring(0, 48) + "..." : t);
                conversationRepository.save(conversation);
            }
        } catch (Exception ex) {
            log.warn("Could not auto-title conversation: {}", ex.toString());
        }
    }
}

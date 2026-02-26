package com.transport.india.service;

import com.transport.india.dto.SubscriptionRequest;
import com.transport.india.dto.UserRequest;
import com.transport.india.model.Subscription;
import com.transport.india.model.User;
import com.transport.india.repository.SubscriptionRepository;
import com.transport.india.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;

    @Transactional
    public User createUser(UserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists: " + request.getUsername());
        }

        User user = User.builder()
                .username(request.getUsername())
                .telegramChatId(request.getTelegramChatId())
                .discordWebhookUrl(request.getDiscordWebhookUrl())
                .build();

        if (request.getQuietStart() != null) {
            user.setQuietStart(request.getQuietStart());
        }
        if (request.getQuietEnd() != null) {
            user.setQuietEnd(request.getQuietEnd());
        }

        return userRepository.save(user);
    }

    @Transactional
    public Subscription createSubscription(SubscriptionRequest request) {
        userRepository.findById(request.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + request.getUserId()));

        Subscription sub = Subscription.builder()
                .userId(request.getUserId())
                .stopId(request.getStopId())
                .routeId(request.getRouteId())
                .build();

        if (request.getNotifyMinutesBefore() != null) {
            sub.setNotifyMinutesBefore(request.getNotifyMinutesBefore());
        }

        return subscriptionRepository.save(sub);
    }

    @Transactional(readOnly = true)
    public List<Subscription> getSubscriptions(Long userId) {
        return subscriptionRepository.findByUserIdAndActiveTrue(userId);
    }

    @Transactional
    public void deleteSubscription(Long id) {
        Subscription sub = subscriptionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subscription not found: " + id));
        sub.setActive(false);
        subscriptionRepository.save(sub);
    }
}
